package com.loreweaver.world;

/**
 * Enumeration of terrain types that determine region characteristics.
 *
 * <p>Each terrain type carries base modifiers for movement cost, fertility,
 * defense rating, and magic density.</p>
 */
public enum TerrainType {
    PLAINS("Plains", 1, 0.7, 0.2, 0.1),
    FOREST("Forest", 2, 0.5, 0.5, 0.3),
    MOUNTAINS("Mountains", 3, 0.2, 0.8, 0.4),
    DESERT("Desert", 2, 0.1, 0.1, 0.2),
    SWAMP("Swamp", 3, 0.4, 0.3, 0.5),
    COASTAL("Coastal", 1, 0.6, 0.3, 0.2),
    URBAN("Urban", 1, 0.0, 0.6, 0.1),
    RUINS("Ruins", 2, 0.1, 0.4, 0.8),
    TUNDRA("Tundra", 3, 0.1, 0.2, 0.3),
    VOLCANIC("Volcanic", 4, 0.0, 0.1, 0.9);

    private final String displayName;
    private final int movementCost;
    private final double baseFertility;
    private final double baseDefense;
    private final double baseMagicDensity;

    TerrainType(String displayName, int movementCost, double baseFertility,
                double baseDefense, double baseMagicDensity) {
        this.displayName = displayName;
        this.movementCost = movementCost;
        this.baseFertility = baseFertility;
        this.baseDefense = baseDefense;
        this.baseMagicDensity = baseMagicDensity;
    }

    public String getDisplayName() { return displayName; }
    public int getMovementCost() { return movementCost; }
    public double getBaseFertility() { return baseFertility; }
    public double getBaseDefense() { return baseDefense; }
    public double getBaseMagicDensity() { return baseMagicDensity; }
}
