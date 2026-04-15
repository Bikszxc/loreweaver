package com.loreweaver.core;

import com.loreweaver.entity.Entity;
import com.loreweaver.entity.EntityAttributes;
import com.loreweaver.entity.NPC;
import com.loreweaver.entity.BeliefSystem;
import com.loreweaver.event.EventBus;
import com.loreweaver.event.EventPriority;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;
import com.loreweaver.factory.NameGenerator;
import com.loreweaver.social.Relationship;
import com.loreweaver.state.WorldStateContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;

/**
 * The core simulation engine implementing the 8-phase tick loop.
 *
 * <p>Each tick proceeds through these phases in strict order:</p>
 * <ol>
 *   <li><strong>Calendar</strong>: Advance time, apply seasonal modifiers</li>
 *   <li><strong>State Tick</strong>: Execute current world state's tick behavior</li>
 *   <li><strong>Entity Tick (Parallel)</strong>: Process all entity ticks via ForkJoinPool</li>
 *   <li><strong>Event Dispatch</strong>: Collect and dispatch all events through EventBus</li>
 *   <li><strong>Social Graph Wiring</strong>: Apply social deltas from events to global graph</li>
 *   <li><strong>Cross-Entity Event Delivery</strong>: Deliver events to target entities</li>
 *   <li><strong>World State Transition</strong>: Evaluate FSM transitions</li>
 *   <li><strong>Cleanup</strong>: Remove dead entities, update metrics, economy tick</li>
 * </ol>
 */
public class SimulationEngine {

    private static final Logger LOG = LoggerFactory.getLogger("SIMULATION");
    private static final Logger PERF_LOG = LoggerFactory.getLogger("PERFORMANCE");

    private final WorldContext worldContext;
    private final EventBus eventBus;
    private final WorldStateContext worldStateFSM;
    private final ForkJoinPool forkJoinPool;
    private final SimulationConfig config;
    private boolean running;

    /**
     * Constructs a new SimulationEngine.
     *
     * @param worldContext  the mutable world state container
     * @param eventBus      the event dispatch system
     * @param worldStateFSM the world state FSM
     * @param config        the simulation configuration
     */
    public SimulationEngine(WorldContext worldContext, EventBus eventBus,
                             WorldStateContext worldStateFSM, SimulationConfig config) {
        this.worldContext = worldContext;
        this.eventBus = eventBus;
        this.worldStateFSM = worldStateFSM;
        this.config = config;
        this.forkJoinPool = new ForkJoinPool(config.getParallelism());
        this.running = false;

        // Wire the FSM into WorldContext so strategies can read world state modifiers
        worldContext.setWorldStateFSM(worldStateFSM);
    }

    /**
     * Runs the simulation for the specified number of ticks.
     *
     * @param totalTicks the number of ticks to simulate
     * @return the list of all events generated during the simulation
     */
    public List<WorldEvent> run(int totalTicks) {
        LOG.info("=== LoreWeaver Simulation Starting ===");
        LOG.info("Config: {} ticks, {} entities, parallelism={}, seed={}",
                totalTicks, worldContext.getMutableEntities().size(),
                config.getParallelism(), config.getSeed());

        List<WorldEvent> allEvents = new ArrayList<>();
        running = true;

        for (int tick = 0; tick < totalTicks && running; tick++) {
            long tickStart = System.nanoTime();
            worldContext.setCurrentTick(tick);

            List<WorldEvent> tickEvents = executeTick(tick);
            allEvents.addAll(tickEvents);

            long tickDuration = (System.nanoTime() - tickStart) / 1_000_000;
            PERF_LOG.debug("Tick {} completed in {}ms ({} events, {} entities alive)",
                    tick, tickDuration, tickEvents.size(),
                    worldContext.getMutableEntities().stream().filter(Entity::isAlive).count());

            // Advance EventBus queued events
            eventBus.drainNextTickQueue();
        }

        LOG.info("=== Simulation Complete: {} ticks, {} total events ===",
                totalTicks, allEvents.size());

        // Deduplicate (cross-entity delivery can re-introduce events) and sort chronologically
        java.util.LinkedHashMap<String, WorldEvent> deduped = new java.util.LinkedHashMap<>();
        for (WorldEvent e : allEvents) {
            deduped.putIfAbsent(e.getEventId(), e);
        }
        List<WorldEvent> uniqueEvents = new ArrayList<>(deduped.values());
        uniqueEvents.sort(java.util.Comparator.comparingLong(WorldEvent::getTick));

        LOG.info("Unique events after dedup: {}", uniqueEvents.size());
        return uniqueEvents;
    }

    /**
     * Advances the simulation by the specified number of ticks from the current position.
     * Unlike {@link #run(int)}, this continues from the current tick rather than starting at 0.
     *
     * @param ticksToAdvance the number of additional ticks to simulate
     * @return the list of events generated during these ticks
     */
    public synchronized List<WorldEvent> advanceTicks(int ticksToAdvance) {
        long startTick = worldContext.getCurrentTick() + 1;
        long endTick = startTick + ticksToAdvance;

        LOG.info("Advancing simulation: ticks {} to {} ({} ticks)",
                startTick, endTick - 1, ticksToAdvance);

        List<WorldEvent> events = new ArrayList<>();
        running = true;

        for (long tick = startTick; tick < endTick && running; tick++) {
            worldContext.setCurrentTick(tick);
            List<WorldEvent> tickEvents = executeTick((int) tick);
            events.addAll(tickEvents);
            eventBus.drainNextTickQueue();
        }

        // Deduplicate
        java.util.LinkedHashMap<String, WorldEvent> deduped = new java.util.LinkedHashMap<>();
        for (WorldEvent e : events) {
            deduped.putIfAbsent(e.getEventId(), e);
        }
        List<WorldEvent> uniqueEvents = new ArrayList<>(deduped.values());
        uniqueEvents.sort(java.util.Comparator.comparingLong(WorldEvent::getTick));

        LOG.info("Advanced {} ticks: {} events generated", ticksToAdvance, uniqueEvents.size());
        return uniqueEvents;
    }

    /**
     * Executes a single tick across all 8 phases.
     */
    private List<WorldEvent> executeTick(int tick) {
        List<WorldEvent> tickEvents = Collections.synchronizedList(new ArrayList<>());

        // --- Phase 1: Calendar Update ---
        worldContext.getCalendarSystem().getEventsForTick(tick).forEach(scheduled -> {
            LOG.debug("Calendar event: {} at tick {}", scheduled.name(), tick);
        });

        // Apply season to all regions
        String season = worldContext.getCalendarSystem().getSeason(tick).name();
        worldContext.getRegionMap().getAllRegions()
                .forEach(r -> r.applySeason(season));

        // --- Phase 2: World State Tick ---
        List<WorldEvent> stateEvents = worldStateFSM.tickCurrentState(worldContext);
        tickEvents.addAll(stateEvents);

        // --- Phase 3: Entity Tick (Parallel Read Phase) ---
        List<Entity> aliveEntities = worldContext.getMutableEntities().stream()
                .filter(Entity::isAlive)
                .toList();

        if (config.getParallelism() > 1 && aliveEntities.size() > config.getParallelThreshold()) {
            // Parallel processing via ForkJoinPool
            forkJoinPool.invoke(new EntityTickTask(aliveEntities, worldContext, 0, aliveEntities.size()));
        } else {
            // Sequential processing for small entity counts
            for (Entity entity : aliveEntities) {
                entity.tick(worldContext);
            }
        }

        // --- Phase 4: Event Collection & Dispatch ---
        // Collect events from entities
        for (Entity entity : aliveEntities) {
            List<WorldEvent> entityEvents = entity.drainPendingEvents();
            tickEvents.addAll(entityEvents);
        }
        // Collect events from world context
        tickEvents.addAll(worldContext.drainPendingEvents());

        // Dispatch all events through EventBus to handlers
        for (WorldEvent event : tickEvents) {
            eventBus.publish(event);
        }
        List<WorldEvent> batchToDispatch = eventBus.drainCurrentBatch();
        eventBus.dispatchBatch(batchToDispatch);

        // --- Phase 5: Social Graph Wiring ---
        wireSocialGraph(tickEvents);

        // --- Phase 6: Cross-Entity Event Delivery ---
        deliverCrossEntityEvents(tickEvents);

        // --- Phase 7: World State Transition ---
        WorldEvent transition = worldStateFSM.evaluateAndTransition(worldContext, tick);
        if (transition != null) {
            tickEvents.add(transition);
            worldContext.setCurrentWorldStateName(worldStateFSM.getCurrentStateId());
            eventBus.publish(transition);
        }

        // --- Phase 8: Cleanup ---
        // Remove dead entities and emit death events
        List<Entity> deadEntities = worldContext.getMutableEntities().stream()
                .filter(e -> !e.isAlive())
                .toList();
        for (Entity dead : deadEntities) {
            WorldEvent deathEvent = WorldEvent.builder(WorldEventType.ENTITY_DEATH, tick)
                    .regionId(dead.getRegionId())
                    .sourceEntityId(dead.getId())
                    .priority(EventPriority.HIGH)
                    .chronicleAnnotation(dead.getName() + " has perished")
                    .build();
            tickEvents.add(deathEvent);
            eventBus.publish(deathEvent);
            LOG.info("[Tick {}] DEATH: {} has died in region {}",
                    tick, dead.getName(), dead.getRegionId());
            worldContext.removeEntity(dead.getId());
        }

        // Update global metrics
        updateGlobalMetrics(tickEvents);

        // Economy tick + trade route processing
        processTradeRoutes();
        worldContext.getEconomyModel().tickEconomy();

        // Relationship decay
        worldContext.getSocialGraph().decayAll(config.getRelationshipDecayRate());

        // Process births from ENTITY_BORN events
        processBirths(tickEvents);

        return tickEvents;
    }

    /**
     * Phase 5: Wires social metadata from events into the global SocialGraph.
     * Events carrying "socialDelta" and "socialAxis" in their payload are applied.
     */
    private void wireSocialGraph(List<WorldEvent> tickEvents) {
        for (WorldEvent event : tickEvents) {
            if (event.getSourceEntityId() == null || event.getTargetEntityId() == null) continue;
            Map<String, Object> payload = event.getPayload();
            if (payload == null || !payload.containsKey("socialDelta")) continue;

            double delta = ((Number) payload.get("socialDelta")).doubleValue();
            String axis = (String) payload.getOrDefault("socialAxis", "trust");

            Relationship rel = worldContext.getSocialGraph()
                    .getOrCreate(event.getSourceEntityId(), event.getTargetEntityId());
            rel.modify(axis, delta);

            // Also apply the event type to relationship for richer modeling
            rel.applyEvent(event.getType().name(), Math.abs(delta));
        }
    }

    /**
     * Phase 6: Delivers events to target entities so they can react.
     * Combat events also apply damage to defenders (bidirectional combat).
     */
    private void deliverCrossEntityEvents(List<WorldEvent> tickEvents) {
        var rng = config.getSharedRandom();

        for (WorldEvent event : tickEvents) {
            String targetId = event.getTargetEntityId();
            if (targetId == null) continue;

            Entity target = worldContext.getMutableEntity(targetId);
            if (target == null || !target.isAlive()) continue;

            // Deliver the event to the target's memory so they can react next tick
            target.receiveEvent(event);

            // Bidirectional combat: defenders take damage too
            if (event.getType() == WorldEventType.COMBAT_INITIATED) {
                double targetStrength = target.getAttributes().getStrength();
                boolean defended = rng.nextDouble() < (targetStrength / 100.0) * 0.5;

                if (defended) {
                    target.modifyPersonalMetric("health", -rng.nextDouble(3.0, 10.0));
                    target.modifyPersonalMetric("fatigue", 4.0);
                } else {
                    target.modifyPersonalMetric("health", -rng.nextDouble(8.0, 20.0));
                    target.modifyPersonalMetric("fatigue", 6.0);
                    target.modifyPersonalMetric("wealth", -rng.nextDouble(1.0, 5.0));
                }
            }
        }
    }

    /**
     * Updates global metrics based on current world state AND recent events.
     * These metrics drive the WorldStateFSM transitions.
     */
    private void updateGlobalMetrics(List<WorldEvent> tickEvents) {
        List<Entity> alive = worldContext.getMutableEntities().stream()
                .filter(Entity::isAlive).toList();

        if (alive.isEmpty()) return;

        double avgHealth = alive.stream()
                .mapToDouble(e -> e.getPersonalMetric("health")).average().orElse(50);
        double avgWealth = alive.stream()
                .mapToDouble(e -> e.getPersonalMetric("wealth")).average().orElse(0);
        double avgHunger = alive.stream()
                .mapToDouble(e -> e.getPersonalMetric("hunger")).average().orElse(0);

        // Count combat and famine events this tick
        long combatEvents = tickEvents.stream()
                .filter(e -> e.getType() == WorldEventType.COMBAT_INITIATED
                        || e.getType() == WorldEventType.WAR_DECLARED).count();
        long famineEvents = tickEvents.stream()
                .filter(e -> e.getType() == WorldEventType.FAMINE_STARTED).count();
        long deathEvents = tickEvents.stream()
                .filter(e -> e.getType() == WorldEventType.ENTITY_DEATH).count();

        // Compute conflict index: ramps up with combat, decays naturally
        double currentConflict = worldContext.getMetric("conflictIndex");
        double conflictDelta = (combatEvents * 5.0) + (deathEvents * 12.0) - 15.0; // aggressive decay
        double newConflict = Math.max(0, Math.min(100, currentConflict + conflictDelta));

        // Destruction: rises with combat and crime, decays very slowly
        double currentDestruction = worldContext.getMetric("destructionIndex");
        long crimeEvents = tickEvents.stream().filter(e -> e.getType() == WorldEventType.CRIME_COMMITTED).count();
        double destructionDelta = (combatEvents * 0.5) + (crimeEvents * 0.2) - 0.1;
        double newDestruction = Math.max(0, Math.min(100, currentDestruction + destructionDelta));

        // Hunger index: based on average entity hunger across the world
        double hungerIndex = avgHunger; // already 0-100 range

        // Disease index: rises with overcrowding and famine
        double currentDisease = worldContext.getMetric("diseaseIndex");
        double diseaseDelta = (famineEvents * 2.0) + (avgHunger > 75 ? 2.5 : 0) - 3.0; // stronger decay, higher hunger threshold
        double newDisease = Math.max(0, Math.min(100, currentDisease + diseaseDelta));

        worldContext.setGlobalMetric("prosperity", avgHealth * 0.5 + avgWealth * 0.5);
        worldContext.setGlobalMetric("entityCount", alive.size());
        worldContext.setGlobalMetric("conflictIndex", newConflict);
        worldContext.setGlobalMetric("hungerIndex", hungerIndex);
        worldContext.setGlobalMetric("diseaseIndex", newDisease);
        worldContext.setGlobalMetric("destructionIndex", newDestruction);
    }

    /** Stops the simulation. */
    public void stop() { running = false; }

    /** Returns whether the simulation is running. */
    public boolean isRunning() { return running; }

    /** Injects an external event mid-simulation. */
    public void injectEvent(WorldEvent event) {
        worldContext.addPendingEvent(event);
    }

    /** Returns the world context (for queries). */
    public WorldContext getWorldContext() { return worldContext; }

    /**
     * Phase 2: Processes ENTITY_BORN events by creating child NPC entities.
     * Children inherit attributes from the parent with some randomization.
     */
    private void processBirths(List<WorldEvent> tickEvents) {
        var rng = config.getSharedRandom();

        for (WorldEvent event : tickEvents) {
            if (event.getType() != WorldEventType.ENTITY_BORN) continue;
            if (event.getPayload() == null || !event.getPayload().containsKey("parentId")) continue;

            String parentId = (String) event.getPayload().get("parentId");
            String parentName = (String) event.getPayload().get("parentName");
            String parentRegion = (String) event.getPayload().get("parentRegion");
            String parentRole = (String) event.getPayload().getOrDefault("parentRole", "commoner");

            Entity parent = worldContext.getMutableEntity(parentId);
            if (parent == null) continue;

            // Generate child with inherited + randomized attributes
            EntityAttributes parentAttrs = parent.getAttributes();
            EntityAttributes childAttrs = new EntityAttributes(
                    (int) (parentAttrs.getStrength() * 0.4 + 50 * 0.4 + rng.nextInt(20)),
                    (int) (parentAttrs.getSpeed() * 0.4 + 50 * 0.4 + rng.nextInt(20)),
                    (int) (parentAttrs.getPerception() * 0.4 + 50 * 0.4 + rng.nextInt(20)),
                    (int) (parentAttrs.getIntelligence() * 0.4 + 50 * 0.4 + rng.nextInt(20)),
                    (int) (parentAttrs.getCharisma() * 0.4 + 50 * 0.4 + rng.nextInt(20)),
                    (int) (parentAttrs.getEndurance() * 0.4 + 50 * 0.4 + rng.nextInt(20)),
                    (int) (parentAttrs.getMagicAffinityOrTechAptitude() * 0.4 + rng.nextInt(10))
            );

            String childName = NameGenerator.generateName(NameGenerator.Culture.COMMON) + " " + parentName.split(" ")[parentName.split(" ").length - 1];
            NPC child = new NPC(childName, parentRole, parentRegion, childAttrs, new BeliefSystem());
            child.getPsychProfile().initializeRandom(rng);
            child.setLineageId(parentId);

            // Register the child into the world
            worldContext.registerEntity(child);

            // Link parent to child
            if (parent instanceof NPC parentNpc) {
                parentNpc.addChild(child.getId());
            }

            LOG.info("[Birth] {} born to {} in {}", childName, parentName, parentRegion);
        }
    }

    /**
     * Phase 4: Processes trade routes, flowing resources between settlements.
     * Updates supply/demand in the EconomyModel based on settlement stockpiles.
     */
    private void processTradeRoutes() {
        var economy = worldContext.getEconomyModel();
        var entities = worldContext.getMutableEntities();

        // Aggregate supply from resource nodes and demand from settlements
        for (Entity entity : entities) {
            if (!entity.isAlive()) continue;
            if (entity.getEntityClass().equals("ResourceNode")) {
                // Resource nodes contribute to supply
                double yield = entity.getPersonalMetric("health"); // health acts as yield proxy
                economy.updateSupply(entity.getName().toLowerCase(), yield * 0.01);
            } else if (entity.getEntityClass().equals("Settlement")) {
                // Settlements contribute to demand based on population
                economy.updateDemand("food", entity.getPersonalMetric("health") * 0.02);
            }
        }
    }

    /**
     * ForkJoinPool RecursiveAction for parallel entity processing.
     */
    private static class EntityTickTask extends RecursiveAction {
        private static final int THRESHOLD = 20;
        private final List<Entity> entities;
        private final WorldStateView world;
        private final int start;
        private final int end;

        EntityTickTask(List<Entity> entities, WorldStateView world, int start, int end) {
            this.entities = entities;
            this.world = world;
            this.start = start;
            this.end = end;
        }

        @Override
        protected void compute() {
            if (end - start <= THRESHOLD) {
                for (int i = start; i < end; i++) {
                    entities.get(i).tick(world);
                }
            } else {
                int mid = (start + end) / 2;
                EntityTickTask left = new EntityTickTask(entities, world, start, mid);
                EntityTickTask right = new EntityTickTask(entities, world, mid, end);
                invokeAll(left, right);
            }
        }
    }
}
