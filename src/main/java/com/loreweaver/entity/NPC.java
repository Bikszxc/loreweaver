package com.loreweaver.entity;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;
import com.loreweaver.event.EventPriority;
import com.loreweaver.strategy.ActionType;
import com.loreweaver.strategy.DecisionStrategy;
import com.loreweaver.strategy.StrategyAction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A Non-Player Character entity with full decision-making, relationships, and lineage.
 *
 * <p>NPC extends the abstract Entity, implementing the concrete onTick() method which:
 * runs the assigned strategy → resolves actions → generates events → updates planning.</p>
 */
public class NPC extends Entity {

    private static final Logger LOG = LoggerFactory.getLogger("SIMULATION");

    private final String role;
    private String lineageId;
    private String spouseId;
    private final List<String> childrenIds;
    private final Map<String, Double> relationships; // entityId → trust (-1.0 to 1.0)
    private int age;

    /**
     * Constructs a new NPC.
     *
     * @param name       the NPC's name
     * @param role       the NPC's role (e.g., "warrior", "merchant", "ruler")
     * @param regionId   the starting region
     * @param attributes the NPC's attributes
     * @param beliefs    the NPC's belief system
     */
    public NPC(String name, String role, String regionId,
               EntityAttributes attributes, BeliefSystem beliefs) {
        super(name, "npc", regionId, attributes, beliefs);
        this.role = role;
        this.childrenIds = new ArrayList<>();
        this.relationships = new HashMap<>();
        this.age = 0;
    }

    @Override
    public String getEntityClass() {
        return "NPC";
    }

    @Override
    protected void onTick(WorldStateView world) {
        DecisionStrategy strategy = getStrategy();
        if (strategy == null || !isAlive()) return;

        // --- Dampening: Decision Throttle ---
        // 30% chance for an NPC to simply 'exist' this tick without acting. 
        // This creates narrative room and stabilizes metabolism.
        if (java.util.concurrent.ThreadLocalRandom.current().nextDouble() < 0.3) {
            return;
        }

        // Run strategy decision (AbstractStrategy handles survival overrides)
        List<StrategyAction> actions = strategy.decide(this, world);
        if (actions.isEmpty()) return;

        // --- Dampening: Hard Action Limit ---
        // NPCs are now limited to ONE action per tick. We pick the highest weight one.
        StrategyAction bestAction = actions.stream()
                .max(java.util.Comparator.comparingDouble(StrategyAction::getUrgency))
                .orElse(actions.get(0));

        getPlanner().setImmediateGoal(bestAction);

        // Record the action for cooldown tracking
        recordAction(bestAction.getType());

        // Detect internal conflicts (high-value Chronicle metadata)
        getPlanner().detectInternalConflict().ifPresent(conflict -> {
            addPendingEvent(WorldEvent.builder(WorldEventType.INTERNAL_CONFLICT_DETECTED, world.getCurrentTick())
                    .regionId(getRegionId())
                    .sourceEntityId(getId())
                    .chronicleAnnotation(conflict.description())
                    .payload(Map.of(
                            "action", conflict.immediateAction().name(),
                            "ambition", conflict.ambition().name(),
                            "severity", conflict.conflictSeverity()
                    ))
                    .build());
        });

        // Generate events based on the primary action
        resolveAction(bestAction, world);

        // Evaluate long-term ambition progress
        getPlanner().evaluateAmbition(world, this);

        // Age the NPC
        age++;
    }

    /**
     * Resolves a strategy action into world events AND applies side effects to this entity.
     * Side effects ensure entity state changes between ticks, causing strategies to produce
     * varied decisions as conditions evolve.
     *
     * <p><strong>Fix: Actions now also emit social metadata so the SimulationEngine
     * can wire them into the global SocialGraph and deliver events to targets.</strong></p>
     */
    private void resolveAction(StrategyAction action, WorldStateView world) {
        var rng = java.util.concurrent.ThreadLocalRandom.current();

        WorldEventType eventType = switch (action.getType()) {
            case ATTACK -> WorldEventType.COMBAT_INITIATED;
            case TRADE -> WorldEventType.TRADE_COMPLETED;
            case MIGRATE -> WorldEventType.MIGRATION;
            case ALLY -> WorldEventType.ALLIANCE_FORMED;
            case BETRAY -> WorldEventType.BETRAYAL;
            case HARVEST -> WorldEventType.RESOURCE_DEPLETED;
            case BUILD -> WorldEventType.CONSTRUCTION_COMPLETED;
            case COMMUNICATE -> WorldEventType.RUMOR_SPREAD;
            case STEAL -> WorldEventType.CRIME_COMMITTED;
            case PRAY -> WorldEventType.RITUAL_PERFORMED;
            case RESEARCH -> WorldEventType.KNOWLEDGE_DISCOVERED;
            case RECRUIT -> WorldEventType.FACTION_MEMBER_JOINED;
            case FLEE -> WorldEventType.MIGRATION;
            case BROADCAST_RUMOR -> WorldEventType.RUMOR_SPREAD;
            case CRAFT_ARTIFACT -> WorldEventType.ARTIFACT_ACTIVATED;
            case DECLARE_WAR -> WorldEventType.WAR_DECLARED;
            case SUE_FOR_PEACE -> WorldEventType.PEACE_SIGNED;
            case REST -> WorldEventType.ENTITY_HEALED;
            case EAT -> WorldEventType.ENTITY_HEALED;
            case REPRODUCE -> WorldEventType.ENTITY_BORN;
        };

        // === APPLY SIDE EFFECTS based on action type ===
        String annotation = action.getMotivationMetadata();
        // Social delta to be wired into the global SocialGraph
        double socialDelta = 0.0;
        String socialAxis = "trust";
        Map<String, Object> payload = new HashMap<>();

        switch (action.getType()) {
            case HARVEST -> {
                double yield = 5.0 + rng.nextDouble(10.0);
                modifyPersonalMetric("hunger", -yield);
                modifyPersonalMetric("wealth", yield * 0.3);
                modifyPersonalMetric("fatigue", 3.0);
                annotation = getName() + " harvested resources (yield: %.1f)".formatted(yield);
            }
            case TRADE -> {
                double profit = rng.nextDouble(-2.0, 8.0); // can lose money too
                modifyPersonalMetric("wealth", profit);
                modifyPersonalMetric("hunger", 1.0); // trading takes energy

                // Store trade metadata in event payload for EconomyModel to process
                payload.put("resource", "food");
                payload.put("quantity", 2.0);
                payload.put("price", 5.0 + profit);

                if (action.getTargetEntityId() != null) {
                    modifyRelationship(action.getTargetEntityId(), 0.1);
                    socialDelta = 0.1;
                }
                annotation = getName() + (profit >= 0
                        ? " profited %.1f from trade".formatted(profit)
                        : " lost %.1f in a bad deal".formatted(-profit));
            }
            case ATTACK -> {
                double strength = getAttributes().getStrength();
                boolean won = rng.nextDouble() < (strength / 100.0) * 0.7 + 0.15;
                String targetName = action.getTargetEntityId() != null
                        ? world.getEntity(action.getTargetEntityId())
                            .map(e -> e.name()).orElse("unknown")
                        : "unknown";
                if (won) {
                    modifyPersonalMetric("wealth", rng.nextDouble(3.0, 10.0));
                    modifyPersonalMetric("health", -rng.nextDouble(2.0, 8.0));
                    annotation = getName() + " defeated " + targetName + " in combat and seized resources";
                } else {
                    modifyPersonalMetric("health", -rng.nextDouble(10.0, 25.0));
                    annotation = getName() + " attacked " + targetName + " but was wounded and driven back";
                }
                modifyPersonalMetric("fatigue", 5.0);
                if (action.getTargetEntityId() != null) {
                    modifyRelationship(action.getTargetEntityId(), -0.3);
                    socialDelta = -0.3;
                    socialAxis = "rivalry";
                }
            }
            case BUILD -> {
                modifyPersonalMetric("wealth", -2.0);
                modifyPersonalMetric("fatigue", 4.0);
                modifyPersonalMetric("hunger", 2.0);
                annotation = getName() + " invested in construction";
            }
            case MIGRATE, FLEE -> {
                // Actually move to the target region
                String targetRegion = action.getTargetRegionId();
                if (targetRegion != null && !targetRegion.equals(getRegionId())) {
                    String oldRegion = getRegionId();
                    setRegionId(targetRegion);
                    modifyPersonalMetric("fatigue", 5.0);
                    modifyPersonalMetric("hunger", 3.0);
                    annotation = getName() + " traveled from " + oldRegion + " to " + targetRegion;
                } else {
                    annotation = getName() + " wandered locally, finding nothing new";
                }
            }
            case RESEARCH -> {
                double discovery = rng.nextDouble(0.0, 1.0);
                modifyPersonalMetric("fatigue", 2.0);
                if (discovery > 0.7) {
                    modifyPersonalMetric("wealth", 3.0);
                    annotation = getName() + " made a breakthrough discovery!";
                } else {
                    annotation = getName() + " studied but found nothing new today";
                }
            }
            case RECRUIT -> {
                modifyPersonalMetric("fatigue", 2.0);
                String recruitName = action.getTargetEntityId() != null
                        ? world.getEntity(action.getTargetEntityId())
                            .map(e -> e.name()).orElse("a stranger")
                        : "a stranger";
                // Skip if already recruited this entity
                if (action.getTargetEntityId() != null && hasRecruited(action.getTargetEntityId())) {
                    annotation = getName() + " maintained relations with " + recruitName;
                    break;
                }
                if (action.getTargetEntityId() != null) {
                    modifyRelationship(action.getTargetEntityId(), 0.15);
                    socialDelta = 0.15;
                }
                boolean success = rng.nextDouble() < 0.4;
                if (success && action.getTargetEntityId() != null) {
                    markRecruited(action.getTargetEntityId());
                }
                annotation = success
                        ? getName() + " successfully recruited " + recruitName + " to the cause"
                        : getName() + " failed to convince " + recruitName + " — they remain skeptical";
            }
            case ALLY -> {
                String allyName = action.getTargetEntityId() != null
                        ? world.getEntity(action.getTargetEntityId())
                            .map(e -> e.name()).orElse("an unknown party")
                        : "an unknown party";
                // Skip if already allied with this entity
                if (action.getTargetEntityId() != null && isAlliedWith(action.getTargetEntityId())) {
                    annotation = getName() + " strengthened existing alliance with " + allyName;
                    break;
                }
                if (action.getTargetEntityId() != null) {
                    modifyRelationship(action.getTargetEntityId(), 0.2);
                    socialDelta = 0.2;
                    markAlliedWith(action.getTargetEntityId());
                }
                annotation = getName() + " forged an alliance with " + allyName;
            }
            case BETRAY -> {
                modifyPersonalMetric("wealth", rng.nextDouble(5.0, 15.0));
                if (action.getTargetEntityId() != null) {
                    modifyRelationship(action.getTargetEntityId(), -0.5);
                    socialDelta = -0.5;
                    socialAxis = "trust";
                }
                annotation = getName() + " betrayed an ally for personal gain";
            }
            case STEAL -> {
                boolean caught = rng.nextDouble() < 0.3;
                if (caught) {
                    modifyPersonalMetric("health", -5.0);
                    annotation = getName() + " was caught stealing and punished";
                } else {
                    modifyPersonalMetric("wealth", rng.nextDouble(3.0, 8.0));
                    annotation = getName() + " stole intelligence undetected";
                }
            }
            case BROADCAST_RUMOR -> {
                modifyPersonalMetric("fatigue", 1.0);
                // Carry actual world information in the rumor payload
                String rumorContent = generateRumorContent(world);
                payload.put("rumorType", "broadcast");
                payload.put("rumorContent", rumorContent);
                payload.put("rumorRegion", getRegionId());
                payload.put("rumorReliability", 0.85);
                annotation = getName() + " spread whispers about " + getRegionId() + ": " + rumorContent;
            }
            case PRAY -> {
                modifyPersonalMetric("fatigue", -5.0); // prayer restores energy
                modifyPersonalMetric("hunger", 1.0);
                boolean answered = rng.nextDouble() < 0.1;
                annotation = answered
                        ? getName() + " received a divine vision!"
                        : getName() + " prayed but the gods remain silent";
            }
            case COMMUNICATE -> {
                if (action.getTargetEntityId() != null) {
                    modifyRelationship(action.getTargetEntityId(), 0.05);
                    socialDelta = 0.05;
                }
                String sharedInfo = generateRumorContent(world);
                payload.put("rumorType", "direct");
                payload.put("rumorContent", sharedInfo);
                payload.put("rumorReliability", 1.0);
                String targetComm = action.getTargetEntityId() != null
                        ? world.getEntity(action.getTargetEntityId()).map(e -> e.name()).orElse("an ally")
                        : "an ally";
                annotation = getName() + " shared intelligence with " + targetComm + ": " + sharedInfo;
            }
            case CRAFT_ARTIFACT -> {
                modifyPersonalMetric("wealth", -5.0);
                modifyPersonalMetric("fatigue", 8.0);
                annotation = getName() + " crafted a mysterious artifact";
            }
            case DECLARE_WAR -> {
                modifyPersonalMetric("fatigue", 2.0);
                if (action.getTargetEntityId() != null) {
                    modifyRelationship(action.getTargetEntityId(), -0.4);
                    socialDelta = -0.4;
                    socialAxis = "rivalry";
                }
                annotation = getName() + " declared war on a rival faction";
            }
            case SUE_FOR_PEACE -> {
                modifyPersonalMetric("wealth", -3.0); // peace costs tribute
                if (action.getTargetEntityId() != null) {
                    modifyRelationship(action.getTargetEntityId(), 0.15);
                    socialDelta = 0.15;
                }
                annotation = getName() + " sued for peace, offering tribute";
            }
            case REST -> {
                double recovery = 15.0 + rng.nextDouble(10.0);
                modifyPersonalMetric("fatigue", -recovery);
                modifyPersonalMetric("health", 2.0);
                annotation = getName() + " rested and recovered (fatigue -%.0f)".formatted(recovery);
            }
            case EAT -> {
                double nourishment = 40.0 + rng.nextDouble(20.0);
                modifyPersonalMetric("hunger", -nourishment);
                modifyPersonalMetric("fatigue", 1.0);
                annotation = getName() + " ate and recovered strength (hunger -%.0f)".formatted(nourishment);
            }
            case REPRODUCE -> {
                modifyPersonalMetric("fatigue", 8.0);
                modifyPersonalMetric("hunger", 5.0);
                // Birth details stored in payload for SimulationEngine to handle
                payload.put("parentId", getId());
                payload.put("parentName", getName());
                payload.put("parentRegion", getRegionId());
                payload.put("parentRole", role);
                annotation = getName() + " has brought new life into the world";
            }
        }

        // Build and emit the event with enriched annotation + social metadata
        if (socialDelta != 0.0 && action.getTargetEntityId() != null) {
            payload.put("socialDelta", socialDelta);
            payload.put("socialAxis", socialAxis);
        }

        WorldEvent.Builder builder = WorldEvent.builder(eventType, world.getCurrentTick())
                .regionId(getRegionId())
                .sourceEntityId(getId())
                .priority(EventPriority.NORMAL)
                .chronicleAnnotation(annotation);

        if (!payload.isEmpty()) {
            builder.payload(payload);
        }

        if (action.getTargetEntityId() != null) {
            builder.targetEntityId(action.getTargetEntityId());
        }

        addPendingEvent(builder.build());
    }

    // --- Relationship Management ---

    public void setRelationship(String entityId, double trust) {
        relationships.put(entityId, Math.max(-1.0, Math.min(1.0, trust)));
    }

    public double getRelationship(String entityId) {
        return relationships.getOrDefault(entityId, 0.0);
    }

    public void modifyRelationship(String entityId, double delta) {
        double current = relationships.getOrDefault(entityId, 0.0);
        relationships.put(entityId, Math.max(-1.0, Math.min(1.0, current + delta)));
    }

    // --- Lineage ---

    public void setLineageId(String lineageId) { this.lineageId = lineageId; }
    public void setSpouseId(String spouseId) { this.spouseId = spouseId; }
    public void addChild(String childId) { childrenIds.add(childId); }

    /**
     * Generates information-carrying rumor content based on current world state.
     * Rumors carry real data that can influence other entities' strategy decisions.
     */
    private String generateRumorContent(WorldStateView world) {
        var rng = java.util.concurrent.ThreadLocalRandom.current();
        Map<String, Double> metrics = world.getGlobalMetrics();
        int pick = rng.nextInt(5);
        return switch (pick) {
            case 0 -> {
                double hunger = metrics.getOrDefault("hungerIndex", 0.0);
                yield hunger > 50 ? "famine grips the land (hunger: %.0f)".formatted(hunger)
                        : "food remains plentiful for now";
            }
            case 1 -> {
                double conflict = metrics.getOrDefault("conflictIndex", 0.0);
                yield conflict > 40 ? "war drums echo across the regions (conflict: %.0f)".formatted(conflict)
                        : "peace holds, but tensions simmer";
            }
            case 2 -> {
                String state = world.getCurrentWorldStateName();
                yield "the world stands in " + state + " — wise souls prepare accordingly";
            }
            case 3 -> {
                double wealth = getPersonalMetric("wealth");
                yield wealth > 20 ? "riches flow in " + getRegionId() + " (wealth: %.0f)".formatted(wealth)
                        : "poverty stalks " + getRegionId();
            }
            default -> {
                double disease = metrics.getOrDefault("diseaseIndex", 0.0);
                yield disease > 30 ? "plague whispers spread from " + getRegionId()
                        : "the people of " + getRegionId() + " remain healthy";
            }
        };
    }

    // --- Getters ---
    public String getRole() { return role; }
    public String getLineageId() { return lineageId; }
    public String getSpouseId() { return spouseId; }
    public List<String> getChildrenIds() { return List.copyOf(childrenIds); }
    public Map<String, Double> getRelationships() { return Map.copyOf(relationships); }
    public int getAge() { return age; }
}
