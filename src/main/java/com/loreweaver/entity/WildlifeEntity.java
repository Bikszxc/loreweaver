package com.loreweaver.entity;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;
import com.loreweaver.event.EventPriority;
import com.loreweaver.strategy.DecisionStrategy;
import com.loreweaver.strategy.StrategyAction;

import java.util.List;
import java.util.Map;

/**
 * A wildlife entity capable of predator/prey behavior and ecosystem events.
 *
 * <p>Wildlife uses Predator or Prey strategies and contributes to the ecosystem
 * simulation. Predators hunt prey, prey flees and grazes, and both generate
 * ecosystem balance events.</p>
 */
public class WildlifeEntity extends Entity {

    private final String species;
    private final boolean isPredator;
    private int packSize;

    /**
     * Constructs a new Wildlife entity.
     *
     * @param name       the species instance name (e.g., "Shadow Wolf Pack Alpha")
     * @param species    the species type (e.g., "wolf", "deer", "dragon")
     * @param regionId   the habitat region
     * @param isPredator true for predators, false for prey
     * @param packSize   the size of this creature's pack
     */
    public WildlifeEntity(String name, String species, String regionId,
                           boolean isPredator, int packSize) {
        super(name, "wildlife", regionId,
                new EntityAttributes(
                        isPredator ? 60 : 20,  // strength
                        isPredator ? 50 : 70,  // speed
                        isPredator ? 60 : 80,  // perception
                        10, 5, // intelligence, charisma
                        isPredator ? 50 : 40,  // endurance
                        0  // magic
                ),
                new BeliefSystem());
        this.species = species;
        this.isPredator = isPredator;
        this.packSize = packSize;
        setPersonalMetric("health", 80.0);
    }

    @Override
    public String getEntityClass() {
        return "Wildlife";
    }

    @Override
    protected void onTick(WorldStateView world) {
        DecisionStrategy strategy = getStrategy();
        if (strategy == null || !isAlive()) return;

        List<StrategyAction> actions = strategy.decide(this, world);
        if (actions.isEmpty()) return;

        StrategyAction primary = actions.get(0);

        // Generate appropriate wildlife event
        switch (primary.getType()) {
            case ATTACK -> {
                addPendingEvent(WorldEvent.builder(WorldEventType.COMBAT_INITIATED, world.getCurrentTick())
                        .regionId(getRegionId())
                        .sourceEntityId(getId())
                        .targetEntityId(primary.getTargetEntityId())
                        .priority(EventPriority.NORMAL)
                        .chronicleAnnotation(getName() + " hunts " +
                                (primary.getTargetEntityId() != null ? primary.getTargetEntityId() : "prey"))
                        .payload(Map.of("type", "predator_hunt", "pack_size", packSize))
                        .build());
            }
            case FLEE -> {
                if (primary.getTargetRegionId() != null) {
                    setRegionId(primary.getTargetRegionId());
                }
                addPendingEvent(WorldEvent.builder(WorldEventType.MIGRATION, world.getCurrentTick())
                        .regionId(getRegionId())
                        .sourceEntityId(getId())
                        .priority(EventPriority.BACKGROUND)
                        .chronicleAnnotation(getName() + " flees to safety")
                        .build());
            }
            case HARVEST -> {
                // Grazing
                modifyPersonalMetric("hunger", -10);
            }
            case MIGRATE -> {
                if (primary.getTargetRegionId() != null) {
                    setRegionId(primary.getTargetRegionId());
                }
            }
            default -> { /* Wildlife has limited action repertoire */ }
        }

        // Pack attrition
        if (getPersonalMetric("health") < 20 && packSize > 1) {
            packSize--;
            addPendingEvent(WorldEvent.builder(WorldEventType.ECOSYSTEM_COLLAPSE, world.getCurrentTick())
                    .regionId(getRegionId())
                    .sourceEntityId(getId())
                    .priority(EventPriority.BACKGROUND)
                    .chronicleAnnotation(getName() + " pack weakening — members lost")
                    .build());
        }
    }

    // --- Getters ---
    public String getSpecies() { return species; }
    public boolean isPredator() { return isPredator; }
    public int getPackSize() { return packSize; }
    public void setPackSize(int packSize) { this.packSize = packSize; }
}
