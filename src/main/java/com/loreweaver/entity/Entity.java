package com.loreweaver.entity;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.Trait;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.strategy.ActionType;
import com.loreweaver.strategy.DecisionStrategy;
import com.loreweaver.strategy.PlanningModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Abstract base class for all simulation entities.
 *
 * <p><strong>Design Pattern</strong>: Template Method — the {@link #tick(WorldStateView)}
 * method defines a fixed 7-step processing pipeline that concrete implementations
 * customize via the abstract {@link #onTick(WorldStateView)} method. This was chosen
 * to ensure consistent entity lifecycle processing (metric degradation, emotional updates,
 * trait application) regardless of entity type, while allowing type-specific behavior.</p>
 *
 * <p>The tick pipeline:</p>
 * <ol>
 *   <li>Degrade personal metrics (hunger++, fatigue++, age++)</li>
 *   <li>Update emotional state based on recent memory events</li>
 *   <li>Run all preTickModify() on active traits</li>
 *   <li>Call onTick(world) — concrete implementation</li>
 *   <li>Run all postTickModify() on active traits</li>
 *   <li>Update reputation based on actions taken</li>
 *   <li>Attempt memory consolidation (compress old memories)</li>
 * </ol>
 *
 * @see com.loreweaver.core.SimulationEngine
 */
public abstract class Entity {

    private static final Logger LOG = LoggerFactory.getLogger("SIMULATION");

    // --- Core Identity ---
    private final String id;
    private final String name;
    private final String entityType;
    private String regionId;

    // --- Entity Systems ---
    private final EntityAttributes attributes;
    private final EmotionalState emotionalState;
    private final PsychologicalProfile psychProfile;
    private final MemoryMap memory;
    private final IdentityRecord identity;
    private final ReputationVector reputation;
    private final KnowledgeBase knowledgeBase;
    private final PlanningModule planner;

    // --- Strategy & Traits ---
    private DecisionStrategy strategy;
    private final List<Trait> activeTraits;

    // --- Metrics & Events ---
    private final Map<String, Double> personalMetrics;
    private final List<WorldEvent> pendingEvents;

    // --- Faction reference ---
    private String factionId;

    // --- Action Cooldown System ---
    private final Map<ActionType, Integer> actionCooldowns;
    private ActionType lastAction;
    private int consecutiveRepeats;

    // --- Relationship tracking ---
    private final java.util.Set<String> alliedEntities;
    private final java.util.Set<String> recruitedEntities;

    /**
     * Constructs a new Entity with the specified parameters.
     *
     * @param name       the entity name
     * @param entityType the entity type identifier
     * @param regionId   the starting region
     * @param attributes the entity's base attributes
     * @param beliefs    the entity's belief system
     */
    protected Entity(String name, String entityType, String regionId,
                     EntityAttributes attributes, BeliefSystem beliefs) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.entityType = entityType;
        this.regionId = regionId;
        this.attributes = attributes;
        this.emotionalState = new EmotionalState();
        this.psychProfile = new PsychologicalProfile(0, 0, 0, 0, 0);
        this.memory = new MemoryMap();
        this.identity = new IdentityRecord(name, regionId, beliefs);
        this.reputation = new ReputationVector();
        this.knowledgeBase = new KnowledgeBase();
        this.planner = new PlanningModule();
        this.activeTraits = new CopyOnWriteArrayList<>();
        this.personalMetrics = new HashMap<>();
        this.pendingEvents = new CopyOnWriteArrayList<>();
        this.actionCooldowns = new EnumMap<>(ActionType.class);
        this.lastAction = null;
        this.consecutiveRepeats = 0;
        this.alliedEntities = new java.util.HashSet<>();
        this.recruitedEntities = new java.util.HashSet<>();

        // Initialize default personal metrics
        personalMetrics.put("health", 100.0);
        personalMetrics.put("hunger", 0.0);
        personalMetrics.put("fatigue", 0.0);
        personalMetrics.put("sanity", 100.0);
        personalMetrics.put("age", 0.0);
        personalMetrics.put("wealth", 0.0);
    }

    /**
     * The abstract method that concrete entity types implement for their specific tick behavior.
     *
     * @param world the read-only world state view
     */
    protected abstract void onTick(WorldStateView world);

    /**
     * Returns the class name of this entity type (e.g., "NPC", "Settlement", "Artifact").
     *
     * @return the entity class identifier
     */
    public abstract String getEntityClass();

    /**
     * The template method tick pipeline. This is final — concrete entities customize via onTick().
     *
     * <p><strong>7-step pipeline</strong>:</p>
     * <ol>
     *   <li>Degrade personal metrics</li>
     *   <li>Update emotional state from recent memories</li>
     *   <li>Run trait preTickModify()</li>
     *   <li>Call onTick() — concrete implementation</li>
     *   <li>Run trait postTickModify()</li>
     *   <li>Update reputation</li>
     *   <li>Consolidate old memories</li>
     * </ol>
     *
     * @param world the read-only world state view
     */
    public final void tick(WorldStateView world) {
        // STEP 1: Degrade personal metrics
        degradeMetrics();

        // STEP 2: Update emotional state from recent memories
        updateEmotionalState(world);

        // STEP 3: Run all preTickModify() on active traits
        for (Trait trait : activeTraits) {
            try {
                trait.preTickModify(this, world);
            } catch (Exception e) {
                LOG.error("Trait {} preTickModify failed for entity {}: {}",
                        trait.getTraitId(), id, e.getMessage());
            }
        }

        // STEP 4: onTick — concrete implementation
        onTick(world);

        // STEP 5: Run all postTickModify() on active traits
        List<WorldEvent> currentEvents = new ArrayList<>(pendingEvents);
        for (Trait trait : activeTraits) {
            try {
                trait.postTickModify(this, currentEvents);
            } catch (Exception e) {
                LOG.error("Trait {} postTickModify failed for entity {}: {}",
                        trait.getTraitId(), id, e.getMessage());
            }
        }

        // STEP 6: Update reputation based on actions taken
        updateReputation();

        // STEP 7: Memory consolidation
        long currentTick = world.getCurrentTick();
        memory.consolidate(currentTick);
        memory.forget(currentTick);
    }

    /**
     * Degrades personal metrics each tick (hunger, fatigue increase; age increments).
     */
    private void degradeMetrics() {
        personalMetrics.merge("hunger", 0.15, Double::sum);
        personalMetrics.merge("fatigue", 0.1, Double::sum);
        personalMetrics.merge("age", 0.01, Double::sum);

        // Health degrades if hunger or fatigue are very high
        double hunger = personalMetrics.getOrDefault("hunger", 0.0);
        double fatigue = personalMetrics.getOrDefault("fatigue", 0.0);
        if (hunger > 80.0) {
            personalMetrics.merge("health", -0.5, Double::sum);
        }
        if (fatigue > 90.0) {
            personalMetrics.merge("health", -0.3, Double::sum);
        }

        // Clamp values
        personalMetrics.replaceAll((k, v) -> {
            if (k.equals("age")) return v; // age doesn't clamp
            return Math.max(0.0, Math.min(100.0, v));
        });

        // Tick all action cooldowns
        for (ActionType type : ActionType.values()) {
            actionCooldowns.merge(type, 1, Integer::sum);
        }
    }

    /**
     * Updates emotional state based on recent memory events.
     */
    private void updateEmotionalState(WorldStateView world) {
        // Process recent pending events through emotional system
        for (WorldEvent event : pendingEvents) {
            emotionalState.processEvent(event);
        }
        emotionalState.decay();
    }

    /**
     * Updates reputation based on actions taken this tick.
     */
    private void updateReputation() {
        for (WorldEvent event : pendingEvents) {
            switch (event.getType()) {
                case COMBAT_INITIATED, COMBAT_RESOLVED -> reputation.modify("feared", 2.0);
                case TRADE_COMPLETED -> reputation.modify("trusted", 1.0);
                case ALLIANCE_FORMED -> reputation.modify("respected", 2.0);
                case BETRAYAL -> {
                    reputation.modify("notorious", 5.0);
                    reputation.modify("trusted", -5.0);
                    reputation.modify("despised", 3.0);
                }
                case CRIME_COMMITTED -> reputation.modify("notorious", 3.0);
                case PEACE_SIGNED -> reputation.modify("loved", 2.0);
                default -> { /* no reputation effect */ }
            }
        }
    }

    // --- Trait Management ---

    /**
     * Adds a trait to this entity's active trait chain.
     *
     * @param trait the trait to add
     */
    public void addTrait(Trait trait) {
        if (!trait.isStackable()) {
            activeTraits.removeIf(t -> t.getTraitId().equals(trait.getTraitId()));
        }
        activeTraits.add(trait);
        LOG.debug("Entity {} gained trait: {}", name, trait.getTraitId());
    }

    /**
     * Removes a trait by ID.
     *
     * @param traitId the trait ID to remove
     */
    public void removeTrait(String traitId) {
        activeTraits.removeIf(t -> t.getTraitId().equals(traitId));
        LOG.debug("Entity {} lost trait: {}", name, traitId);
    }

    /**
     * Checks if the entity has a specific trait.
     *
     * @param traitId the trait ID to check
     * @return true if the entity has this trait
     */
    public boolean hasTrait(String traitId) {
        return activeTraits.stream().anyMatch(t -> t.getTraitId().equals(traitId));
    }

    // --- Strategy Management ---

    /**
     * Sets the entity's decision strategy.
     *
     * @param newStrategy the new strategy to adopt
     */
    public void setStrategy(DecisionStrategy newStrategy) {
        if (this.strategy != null) {
            this.strategy.onStrategyAbandoned(this);
        }
        this.strategy = newStrategy;
        if (newStrategy != null) {
            newStrategy.onStrategyAdopted(this);
        }
        LOG.debug("Entity {} adopted strategy: {}",
                name, newStrategy != null ? newStrategy.getStrategyId() : "none");
    }

    // --- Event Management ---

    /**
     * Receives a world event, adding it to memory and pending events.
     *
     * @param event the event to receive
     */
    public void receiveEvent(WorldEvent event) {
        memory.rememberWitnessed(event);
        pendingEvents.add(event);

        // Check for trauma
        psychProfile.processTrauma(event, event.getSourceEntityId());
    }

    /**
     * Drains and returns all pending events, clearing the list.
     *
     * @return the list of pending events
     */
    public List<WorldEvent> drainPendingEvents() {
        List<WorldEvent> drained = new ArrayList<>(pendingEvents);
        pendingEvents.clear();
        return drained;
    }

    /**
     * Adds a pending event generated by this entity.
     *
     * @param event the event to add
     */
    public void addPendingEvent(WorldEvent event) {
        pendingEvents.add(event);
    }

    // --- EntityView ---

    /**
     * Creates an immutable snapshot of this entity for the WorldStateView.
     *
     * @return an EntityView record
     */
    public EntityView toView() {
        return new EntityView(
                id,
                identity.getDisplayName(),
                entityType,
                getEntityClass(),
                regionId,
                attributes.toMap(),
                emotionalState.getCurrentState().name(),
                Map.copyOf(personalMetrics),
                reputation.getOverallLegendScore(),
                factionId,
                activeTraits.stream().map(Trait::getTraitId).toList(),
                strategy != null ? strategy.getStrategyId() : "none"
        );
    }

    // --- Personal Metric Access ---

    /**
     * Gets a personal metric value.
     *
     * @param key the metric name
     * @return the metric value, or 0.0 if not found
     */
    public double getPersonalMetric(String key) {
        return personalMetrics.getOrDefault(key, 0.0);
    }

    /**
     * Sets a personal metric value.
     *
     * @param key   the metric name
     * @param value the new value
     */
    public void setPersonalMetric(String key, double value) {
        personalMetrics.put(key, value);
    }

    /**
     * Modifies a personal metric by delta.
     *
     * @param key   the metric name
     * @param delta the amount to add
     */
    public void modifyPersonalMetric(String key, double delta) {
        personalMetrics.merge(key, delta, Double::sum);
    }

    /**
     * Returns whether this entity is alive (health > 0).
     *
     * @return true if entity is alive
     */
    public boolean isAlive() {
        return personalMetrics.getOrDefault("health", 0.0) > 0.0;
    }

    // --- Region ---

    /**
     * Moves this entity to a different region.
     *
     * @param newRegionId the new region ID
     */
    public void setRegionId(String newRegionId) {
        this.regionId = newRegionId;
    }

    // --- Faction ---

    /**
     * Returns the faction ID, or null if unaffiliated.
     *
     * @return the faction ID
     */
    public String getFactionId() { return factionId; }

    /**
     * Sets the faction affiliation.
     *
     * @param factionId the new faction ID
     */
    public void setFactionId(String factionId) { this.factionId = factionId; }

    // --- Getters (all return private state, getters only) ---

    public String getId() { return id; }
    public String getName() { return name; }
    public String getEntityType() { return entityType; }
    public String getRegionId() { return regionId; }
    public EntityAttributes getAttributes() { return attributes; }
    public EmotionalState getEmotionalState() { return emotionalState; }
    public PsychologicalProfile getPsychProfile() { return psychProfile; }
    public MemoryMap getMemory() { return memory; }
    public IdentityRecord getIdentity() { return identity; }
    public ReputationVector getReputation() { return reputation; }
    public KnowledgeBase getKnowledgeBase() { return knowledgeBase; }
    public PlanningModule getPlanner() { return planner; }
    public DecisionStrategy getStrategy() { return strategy; }
    public List<Trait> getActiveTraits() { return Collections.unmodifiableList(activeTraits); }
    public Map<String, Double> getPersonalMetrics() { return Collections.unmodifiableMap(personalMetrics); }
    public List<WorldEvent> getPendingEvents() { return Collections.unmodifiableList(pendingEvents); }

    // --- Action Cooldown System ---

    /**
     * Returns a cooldown penalty multiplier for the given action type.
     * Actions performed recently are penalized with a lower weight.
     * Returns 0.0 → 1.0 (0.0 = just did it, 1.0 = long cooldown expired).
     *
     * @param type the action type to check
     * @return the cooldown multiplier (0.0 to 1.0)
     */
    public double getCooldownPenalty(ActionType type) {
        int ticksSince = actionCooldowns.getOrDefault(type, 999);
        return Math.min(1.0, ticksSince / 20.0);
    }

    /**
     * Records that an action was taken this tick, resetting its cooldown
     * and tracking consecutive repeats.
     *
     * @param type the action type just performed
     */
    public void recordAction(ActionType type) {
        if (type == lastAction) {
            consecutiveRepeats++;
        } else {
            consecutiveRepeats = 0;
        }
        lastAction = type;
        actionCooldowns.put(type, 0);
    }

    /**
     * Returns a diminishing returns multiplier based on consecutive repeats.
     * First time = 1.0, second = 0.6, third = 0.3, fourth+ ≈ 0.1
     *
     * @return the diminishing returns multiplier
     */
    public double getConsecutiveRepeatPenalty() {
        return switch (consecutiveRepeats) {
            case 0 -> 1.0;
            case 1 -> 0.6;
            case 2 -> 0.3;
            case 3 -> 0.15;
            default -> 0.05;
        };
    }

    /**
     * Returns the last action type performed, or null if none.
     */
    public ActionType getLastAction() { return lastAction; }

    /**
     * Returns the number of consecutive times the current action was repeated.
     */
    public int getConsecutiveRepeats() { return consecutiveRepeats; }

    /**
     * Checks if this entity urgently needs to rest or eat.
     * Returns REST if fatigue > 80, EAT if hunger > 80, else null.
     *
     * @return the survival action needed, or null
     */
    public ActionType needsSurvivalAction() {
        double fatigue = personalMetrics.getOrDefault("fatigue", 0.0);
        double hunger = personalMetrics.getOrDefault("hunger", 0.0);
        if (fatigue > 80) return ActionType.REST;
        if (hunger > 80) return ActionType.EAT;
        return null;
    }

    /** Returns true if this entity has already allied with the given entity. */
    public boolean isAlliedWith(String entityId) { return alliedEntities.contains(entityId); }

    /** Marks an entity as allied. */
    public void markAlliedWith(String entityId) { alliedEntities.add(entityId); }

    /** Returns true if this entity has already recruited the given entity. */
    public boolean hasRecruited(String entityId) { return recruitedEntities.contains(entityId); }

    /** Marks an entity as recruited. */
    public void markRecruited(String entityId) { recruitedEntities.add(entityId); }

    @Override
    public String toString() {
        return "%s[%s]{region=%s, class=%s, strategy=%s}"
                .formatted(name, id.substring(0, 8), regionId, getEntityClass(),
                        strategy != null ? strategy.getStrategyId() : "none");
    }
}
