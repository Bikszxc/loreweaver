package com.loreweaver.core;

import com.loreweaver.entity.Entity;
import com.loreweaver.entity.EntityView;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.social.SocialGraph;
import com.loreweaver.state.WorldStateContext;
import com.loreweaver.world.CalendarSystem;
import com.loreweaver.world.EconomyModel;
import com.loreweaver.world.Region;
import com.loreweaver.world.RegionMap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mutable world state container that also serves as the immutable {@link WorldStateView}
 * via the read-only interface contract.
 *
 * <p>During the write phase, the engine accesses mutation methods directly.
 * During the read phase, entities see only the {@code WorldStateView} interface.</p>
 */
public class WorldContext implements WorldStateView {

    private final Map<String, Entity> entities;
    private final RegionMap regionMap;
    private final CalendarSystem calendar;
    private final EconomyModel economy;
    private final SocialGraph socialGraph;
    private final Map<String, Double> globalMetrics;
    private String currentWorldStateName;
    private long currentTick;
    private WorldStateContext worldStateFSM;  // set after construction for modifier queries
    private final List<WorldEvent> pendingEvents;

    /** Constructs a new WorldContext. */
    public WorldContext(RegionMap regionMap, CalendarSystem calendar,
                         EconomyModel economy, SocialGraph socialGraph) {
        this.entities = new ConcurrentHashMap<>();
        this.regionMap = regionMap;
        this.calendar = calendar;
        this.economy = economy;
        this.socialGraph = socialGraph;
        this.globalMetrics = new ConcurrentHashMap<>();
        this.currentWorldStateName = "NORMAL";
        this.currentTick = 0;
        this.pendingEvents = Collections.synchronizedList(new ArrayList<>());

        // Initialize default metrics
        globalMetrics.put("conflictIndex", 10.0);
        globalMetrics.put("hungerIndex", 10.0);
        globalMetrics.put("diseaseIndex", 5.0);
        globalMetrics.put("prosperity", 50.0);
        globalMetrics.put("magicIndex", 20.0);
        globalMetrics.put("destructionIndex", 0.0);
    }

    // === Mutation Methods (Engine-only) ===

    /** Registers an entity in the world. */
    public void registerEntity(Entity entity) {
        entities.put(entity.getId(), entity);
        regionMap.getRegion(entity.getRegionId())
                .ifPresent(r -> r.addEntity(entity.getId()));
    }

    /** Removes an entity from the world. */
    public void removeEntity(String entityId) {
        Entity entity = entities.remove(entityId);
        if (entity != null) {
            regionMap.getRegion(entity.getRegionId())
                    .ifPresent(r -> r.removeEntity(entityId));
        }
    }

    /** Gets the mutable entity directly (engine use only). */
    public Entity getMutableEntity(String id) { return entities.get(id); }

    /** Gets all mutable entities (engine use only). */
    public List<Entity> getMutableEntities() { return new ArrayList<>(entities.values()); }

    /** Sets the current tick. */
    public void setCurrentTick(long tick) { this.currentTick = tick; }

    /** Sets a global metric. */
    public void setGlobalMetric(String key, double value) { globalMetrics.put(key, value); }

    /** Modifies a global metric. */
    public void modifyGlobalMetric(String key, double delta) {
        globalMetrics.merge(key, delta, Double::sum);
    }

    /** Sets the world state name. */
    public void setCurrentWorldStateName(String name) { this.currentWorldStateName = name; }

    /** Returns pending events and clears the list. */
    public List<WorldEvent> drainPendingEvents() {
        List<WorldEvent> events = new ArrayList<>(pendingEvents);
        pendingEvents.clear();
        return events;
    }

    /** Adds a pending event. */
    public void addPendingEvent(WorldEvent event) { pendingEvents.add(event); }

    /** Returns the region map (engine-only). */
    public RegionMap getRegionMap() { return regionMap; }

    /** Returns the economy model (engine-only). */
    public EconomyModel getEconomyModel() { return economy; }

    /** Returns the calendar system (engine-only). */
    public CalendarSystem getCalendarSystem() { return calendar; }

    /** Returns the social graph (engine-only). */
    public SocialGraph getSocialGraph() { return socialGraph; }

    /** Sets the world state FSM reference (called by engine after construction). */
    public void setWorldStateFSM(WorldStateContext fsm) { this.worldStateFSM = fsm; }

    // === WorldStateView Interface Implementation (Read-Only) ===

    @Override
    public Optional<EntityView> getEntity(String id) {
        Entity entity = entities.get(id);
        return entity != null ? Optional.of(entity.toView()) : Optional.empty();
    }

    @Override
    public List<EntityView> getEntitiesInRegion(String regionId) {
        return entities.values().stream()
                .filter(e -> regionId.equals(e.getRegionId()))
                .map(Entity::toView)
                .toList();
    }

    @Override
    public List<EntityView> getAllEntities() {
        return entities.values().stream()
                .map(Entity::toView)
                .toList();
    }

    @Override
    public double getMetric(String key) {
        return globalMetrics.getOrDefault(key, 0.0);
    }

    @Override
    public Map<String, Double> getGlobalMetrics() {
        return Map.copyOf(globalMetrics);
    }

    @Override
    public String getCurrentWorldStateName() { return currentWorldStateName; }

    @Override
    public long getCurrentTick() { return currentTick; }

    @Override
    public List<RegionView> getAdjacentRegions(String regionId) {
        return regionMap.getAdjacentRegions(regionId).stream()
                .map(this::toRegionView)
                .toList();
    }

    @Override
    public RegionView getRegionView(String regionId) {
        return regionMap.getRegion(regionId)
                .map(this::toRegionView)
                .orElse(null);
    }

    @Override
    public EconomySnapshot getEconomySnapshot() {
        return economy.toSnapshot();
    }

    @Override
    public RelationshipView getRelationships(String entityId) {
        var allies = socialGraph.getAllies(entityId);
        var enemies = socialGraph.getEnemies(entityId);
        Map<String, Double> trustLevels = new HashMap<>();
        for (String allyId : allies) {
            socialGraph.get(entityId, allyId)
                    .ifPresent(r -> trustLevels.put(allyId, r.getTrust()));
        }
        return new RelationshipView(entityId, Map.copyOf(trustLevels), allies, enemies);
    }

    @Override
    public CalendarView getCalendar() {
        return calendar.toView(currentTick);
    }

    @Override
    public Map<String, Double> getWorldStateModifiers() {
        if (worldStateFSM != null) {
            return worldStateFSM.getCurrentModifiers();
        }
        return Map.of("fertility", 1.0, "tradeMod", 1.0, "combatMod", 1.0,
                "diseaseMod", 1.0, "growthMod", 1.0);
    }

    private RegionView toRegionView(Region r) {
        return new RegionView(
                r.getRegionId(), r.getName(), r.getTerrain().name(),
                r.getFertility(), r.getMagicDensity(), r.getDiseasePressure(),
                r.getDefenseRating(), r.getEntityCount(),
                r.getTerrain().getMovementCost()
        );
    }
}
