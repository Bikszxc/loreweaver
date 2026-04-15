package com.loreweaver.world;

import java.util.Map;

/**
 * Represents a building within a settlement, providing resource production.
 *
 * @param buildingId       unique identifier
 * @param name             display name
 * @param buildingType     type (farm, mine, market, temple, barracks, etc.)
 * @param productionPerTick resources produced per tick
 * @param maintenanceCost  resources consumed per tick for upkeep
 * @param defenseBonus     defense rating added to the settlement
 */
public record Building(
        String buildingId,
        String name,
        String buildingType,
        Map<String, Double> productionPerTick,
        Map<String, Double> maintenanceCost,
        double defenseBonus
) {
    public static Building farm(String id) {
        return new Building(id, "Farm", "farm",
                Map.of("food", 5.0), Map.of("gold", 0.5), 0);
    }

    public static Building mine(String id) {
        return new Building(id, "Mine", "mine",
                Map.of("stone", 3.0, "iron", 1.0), Map.of("gold", 1.0), 0);
    }

    public static Building market(String id) {
        return new Building(id, "Market", "market",
                Map.of("gold", 3.0), Map.of("food", 1.0), 0);
    }

    public static Building temple(String id) {
        return new Building(id, "Temple", "temple",
                Map.of(), Map.of("gold", 0.5), 0);
    }

    public static Building barracks(String id) {
        return new Building(id, "Barracks", "barracks",
                Map.of(), Map.of("gold", 2.0, "food", 1.0), 15.0);
    }

    public static Building lumberMill(String id) {
        return new Building(id, "Lumber Mill", "lumber_mill",
                Map.of("wood", 4.0), Map.of("gold", 0.5), 0);
    }
}
