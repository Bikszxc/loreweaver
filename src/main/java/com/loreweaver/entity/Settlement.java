package com.loreweaver.entity;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;
import com.loreweaver.event.EventPriority;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A settlement entity representing a city, town, or village in the world.
 *
 * <p>Settlements have population, resource stockpiles, buildings, trade routes,
 * and produce events like growth, famine, construction, and commerce.</p>
 */
public class Settlement extends Entity {

    private int population;
    private int maxPopulation;
    private final Map<String, Double> resourceStockpile; // resourceType → amount
    private final List<String> buildings;
    private final List<String> tradeRouteIds;
    private double defenseRating;
    private double prosperityIndex;
    private String governingFactionId;

    /**
     * Constructs a new Settlement.
     *
     * @param name           the settlement name
     * @param regionId       the region this settlement is in
     * @param population     initial population
     * @param maxPopulation  maximum population capacity
     */
    public Settlement(String name, String regionId, int population, int maxPopulation) {
        super(name, "settlement", regionId,
                new EntityAttributes(30, 0, 20, 40, 50, 60, 10),
                new BeliefSystem());
        this.population = population;
        this.maxPopulation = maxPopulation;
        this.resourceStockpile = new HashMap<>();
        this.buildings = new ArrayList<>();
        this.tradeRouteIds = new ArrayList<>();
        this.defenseRating = 10.0;
        this.prosperityIndex = 50.0;

        // Initialize default resources
        resourceStockpile.put("food", 100.0);
        resourceStockpile.put("wood", 50.0);
        resourceStockpile.put("stone", 30.0);
        resourceStockpile.put("gold", 20.0);
    }

    private int ticksSinceLastFamine = 0;

    @Override
    public String getEntityClass() {
        return "Settlement";
    }

    @Override
    protected void onTick(WorldStateView world) {
        ticksSinceLastFamine++;

        // Step 0: Natural food regeneration (farms, foraging, etc.)
        double fertility = 3.0 + (prosperityIndex * 0.05); // more prosperous = more food production
        resourceStockpile.merge("food", fertility, Double::sum);

        // Step 1: Population consumes food
        double foodConsumed = population * 0.1;
        double currentFood = resourceStockpile.getOrDefault("food", 0.0);
        resourceStockpile.put("food", Math.max(0, currentFood - foodConsumed));

        // Step 2: Check for famine (only fire event every 10 ticks to avoid spam)
        if (resourceStockpile.getOrDefault("food", 0.0) <= 0) {
            population = Math.max(0, population - (int)(population * 0.05));
            if (ticksSinceLastFamine >= 10) {
                ticksSinceLastFamine = 0;
                addPendingEvent(WorldEvent.builder(WorldEventType.FAMINE_STARTED, world.getCurrentTick())
                        .regionId(getRegionId())
                        .sourceEntityId(getId())
                        .priority(EventPriority.HIGH)
                        .chronicleAnnotation(getName() + " enters famine — population starving (" + population + " remain)")
                        .build());
            }
        }

        // Step 3: Natural population growth if food available
        if (resourceStockpile.getOrDefault("food", 0.0) > population * 0.5
                && population < maxPopulation) {
            int growth = Math.max(1, (int)(population * 0.02));
            population = Math.min(maxPopulation, population + growth);
        }

        // Step 4: Building production yields resources
        for (String building : buildings) {
            switch (building) {
                case "farm" -> resourceStockpile.merge("food", 5.0, Double::sum);
                case "mine" -> resourceStockpile.merge("stone", 3.0, Double::sum);
                case "lumber_mill" -> resourceStockpile.merge("wood", 4.0, Double::sum);
                case "market" -> resourceStockpile.merge("gold", 2.0, Double::sum);
                case "temple" -> {
                    // Temples boost prosperity
                    prosperityIndex = Math.min(100, prosperityIndex + 0.1);
                }
                case "barracks" -> defenseRating = Math.min(100, defenseRating + 0.5);
            }
        }

        // Step 5: Update prosperity based on resources and population
        double avgResources = resourceStockpile.values().stream()
                .mapToDouble(Double::doubleValue).average().orElse(0);
        if (avgResources > 50) {
            prosperityIndex = Math.min(100, prosperityIndex + 0.2);
        } else if (avgResources < 10) {
            prosperityIndex = Math.max(0, prosperityIndex - 0.3);
        }

        // Step 6: Generate settlement health event
        setPersonalMetric("health", prosperityIndex);
        setPersonalMetric("wealth", resourceStockpile.getOrDefault("gold", 0.0));

        // Step 7: Trade route production
        for (String tradeRouteId : tradeRouteIds) {
            resourceStockpile.merge("gold", 1.5, Double::sum);
        }
    }

    // --- Settlement Management ---

    public void addBuilding(String building) {
        buildings.add(building);
        addPendingEvent(WorldEvent.builder(WorldEventType.CONSTRUCTION_COMPLETED, 0)
                .regionId(getRegionId())
                .sourceEntityId(getId())
                .priority(EventPriority.NORMAL)
                .chronicleAnnotation("New " + building + " built in " + getName())
                .build());
    }

    public void addTradeRoute(String tradeRouteId) { tradeRouteIds.add(tradeRouteId); }

    public void modifyResource(String resourceType, double delta) {
        resourceStockpile.merge(resourceType, delta, Double::sum);
        if (resourceStockpile.getOrDefault(resourceType, 0.0) < 0) {
            resourceStockpile.put(resourceType, 0.0);
        }
    }

    // --- Getters ---
    public int getPopulation() { return population; }
    public int getMaxPopulation() { return maxPopulation; }
    public Map<String, Double> getResourceStockpile() { return Map.copyOf(resourceStockpile); }
    public List<String> getBuildings() { return List.copyOf(buildings); }
    public List<String> getTradeRouteIds() { return List.copyOf(tradeRouteIds); }
    public double getDefenseRating() { return defenseRating; }
    public double getProsperityIndex() { return prosperityIndex; }
    public String getGoverningFactionId() { return governingFactionId; }
    public void setGoverningFactionId(String id) { this.governingFactionId = id; }
}
