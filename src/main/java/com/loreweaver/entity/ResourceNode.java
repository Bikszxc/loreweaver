package com.loreweaver.entity;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;
import com.loreweaver.event.EventPriority;

/**
 * A resource node entity representing a harvestable resource in a region.
 *
 * <p>Resource nodes yield resources when harvested, deplete over time, and
 * regenerate based on terrain. When depleted, they emit RESOURCE_DEPLETED events.</p>
 */
public class ResourceNode extends Entity {

    private final String resourceType;
    private double currentYield;
    private double maxYield;
    private double regenerationRate;
    private double depletionPerHarvest;
    private boolean depleted;

    /**
     * Constructs a new ResourceNode.
     *
     * @param name              the node name (e.g., "Iron Vein of Karst")
     * @param regionId          the containing region
     * @param resourceType      the type of resource (e.g., "iron", "gold", "herbs")
     * @param maxYield          the maximum yield capacity
     * @param regenerationRate  the yield recovered per tick
     * @param depletionPerHarvest the yield consumed per harvest event
     */
    public ResourceNode(String name, String regionId, String resourceType,
                         double maxYield, double regenerationRate, double depletionPerHarvest) {
        super(name, "resource_node", regionId,
                new EntityAttributes(0, 0, 0, 0, 0, 100, 0),
                new BeliefSystem());
        this.resourceType = resourceType;
        this.maxYield = maxYield;
        this.currentYield = maxYield;
        this.regenerationRate = regenerationRate;
        this.depletionPerHarvest = depletionPerHarvest;
        this.depleted = false;
        setPersonalMetric("health", 100.0);
    }

    @Override
    public String getEntityClass() {
        return "ResourceNode";
    }

    @Override
    protected void onTick(WorldStateView world) {
        if (depleted) {
            // Try to regenerate
            currentYield = Math.min(maxYield, currentYield + regenerationRate * 2);
            if (currentYield > maxYield * 0.25) {
                depleted = false;
                addPendingEvent(WorldEvent.builder(WorldEventType.RESOURCE_DISCOVERED, world.getCurrentTick())
                        .regionId(getRegionId())
                        .sourceEntityId(getId())
                        .priority(EventPriority.NORMAL)
                        .chronicleAnnotation(getName() + " regenerated — " + resourceType + " available again")
                        .build());
            }
        } else {
            // Natural regeneration
            currentYield = Math.min(maxYield, currentYield + regenerationRate);
        }

        // Update health metric to reflect yield percentage
        setPersonalMetric("health", (currentYield / maxYield) * 100.0);
    }

    /**
     * Harvests resources from this node.
     *
     * @return the amount of resource harvested
     */
    public double harvest() {
        if (depleted) return 0;

        double harvested = Math.min(currentYield, depletionPerHarvest);
        currentYield -= harvested;

        if (currentYield <= 0) {
            depleted = true;
            currentYield = 0;
        }

        return harvested;
    }

    // --- Getters ---
    public String getResourceType() { return resourceType; }
    public double getCurrentYield() { return currentYield; }
    public double getMaxYield() { return maxYield; }
    public boolean isDepleted() { return depleted; }
    public double getRegenerationRate() { return regenerationRate; }
}
