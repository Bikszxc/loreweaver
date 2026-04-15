package com.loreweaver.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Represents the core attribute scores for an entity.
 *
 * <p>All attributes range from {@code 0.0} to {@code 100.0} and are generated at entity
 * creation from blueprint ranges defined in the JSON world configuration.</p>
 *
 * <p>Attributes affect strategy outcomes via {@code AttributeModifier} calculations —
 * for example, a high {@code charisma} boosts diplomatic actions, while high {@code strength}
 * favors combat strategies.</p>
 *
 * @see com.loreweaver.strategy.DecisionStrategy
 */
public class EntityAttributes {

    private double strength;
    private double speed;
    private double perception;
    private double intelligence;
    private double charisma;
    private double endurance;
    /**
     * Genre-swappable attribute: {@code magic_affinity} in fantasy, {@code tech_aptitude} in cyberpunk.
     */
    private double magicAffinityOrTechAptitude;

    /**
     * Constructs attributes with all values specified.
     */
    public EntityAttributes(double strength, double speed, double perception,
                            double intelligence, double charisma, double endurance,
                            double magicAffinityOrTechAptitude) {
        this.strength = clamp(strength);
        this.speed = clamp(speed);
        this.perception = clamp(perception);
        this.intelligence = clamp(intelligence);
        this.charisma = clamp(charisma);
        this.endurance = clamp(endurance);
        this.magicAffinityOrTechAptitude = clamp(magicAffinityOrTechAptitude);
    }

    /**
     * Generates random attributes from the given range maps.
     *
     * @param ranges a map of attribute name to [min, max] arrays
     * @param random the random number generator
     * @return a new EntityAttributes with values in the specified ranges
     */
    public static EntityAttributes fromRanges(Map<String, double[]> ranges, Random random) {
        return new EntityAttributes(
                randomInRange(ranges.getOrDefault("strength", new double[]{20, 80}), random),
                randomInRange(ranges.getOrDefault("speed", new double[]{20, 80}), random),
                randomInRange(ranges.getOrDefault("perception", new double[]{20, 80}), random),
                randomInRange(ranges.getOrDefault("intelligence", new double[]{20, 80}), random),
                randomInRange(ranges.getOrDefault("charisma", new double[]{20, 80}), random),
                randomInRange(ranges.getOrDefault("endurance", new double[]{20, 80}), random),
                randomInRange(ranges.getOrDefault("magic_affinity", new double[]{0, 50}), random)
        );
    }

    /**
     * Creates a blended copy from two parent attributes for inheritance.
     *
     * @param parentA   the first parent's attributes
     * @param parentB   the second parent's attributes
     * @param weightA   weight for parent A (e.g., 0.4)
     * @param weightB   weight for parent B (e.g., 0.4)
     * @param randomPct random variation percentage (e.g., 0.2)
     * @param random    the random number generator
     * @return blended child attributes
     */
    public static EntityAttributes blend(EntityAttributes parentA, EntityAttributes parentB,
                                          double weightA, double weightB, double randomPct,
                                          Random random) {
        return new EntityAttributes(
                blendValue(parentA.strength, parentB.strength, weightA, weightB, randomPct, random),
                blendValue(parentA.speed, parentB.speed, weightA, weightB, randomPct, random),
                blendValue(parentA.perception, parentB.perception, weightA, weightB, randomPct, random),
                blendValue(parentA.intelligence, parentB.intelligence, weightA, weightB, randomPct, random),
                blendValue(parentA.charisma, parentB.charisma, weightA, weightB, randomPct, random),
                blendValue(parentA.endurance, parentB.endurance, weightA, weightB, randomPct, random),
                blendValue(parentA.magicAffinityOrTechAptitude, parentB.magicAffinityOrTechAptitude,
                        weightA, weightB, randomPct, random)
        );
    }

    private static double blendValue(double a, double b, double wA, double wB,
                                      double randomPct, Random random) {
        double blended = a * wA + b * wB + random.nextDouble() * 100.0 * randomPct;
        return clamp(blended);
    }

    private static double randomInRange(double[] range, Random random) {
        return range[0] + random.nextDouble() * (range[1] - range[0]);
    }

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(100.0, value));
    }

    /**
     * Returns a map of all attribute name-value pairs.
     *
     * @return unmodifiable map of attribute names to values
     */
    public Map<String, Double> toMap() {
        Map<String, Double> map = new HashMap<>();
        map.put("strength", strength);
        map.put("speed", speed);
        map.put("perception", perception);
        map.put("intelligence", intelligence);
        map.put("charisma", charisma);
        map.put("endurance", endurance);
        map.put("magic_affinity", magicAffinityOrTechAptitude);
        return Map.copyOf(map);
    }

    /**
     * Applies a modifier to a specific attribute.
     *
     * @param attributeName the attribute to modify
     * @param delta         the amount to add (can be negative)
     */
    public void modify(String attributeName, double delta) {
        switch (attributeName) {
            case "strength" -> strength = clamp(strength + delta);
            case "speed" -> speed = clamp(speed + delta);
            case "perception" -> perception = clamp(perception + delta);
            case "intelligence" -> intelligence = clamp(intelligence + delta);
            case "charisma" -> charisma = clamp(charisma + delta);
            case "endurance" -> endurance = clamp(endurance + delta);
            case "magic_affinity", "tech_aptitude" ->
                    magicAffinityOrTechAptitude = clamp(magicAffinityOrTechAptitude + delta);
        }
    }

    /**
     * Returns the value of a specific attribute by name.
     *
     * @param attributeName the attribute name
     * @return the attribute value, or 0.0 if not found
     */
    public double get(String attributeName) {
        return switch (attributeName) {
            case "strength" -> strength;
            case "speed" -> speed;
            case "perception" -> perception;
            case "intelligence" -> intelligence;
            case "charisma" -> charisma;
            case "endurance" -> endurance;
            case "magic_affinity", "tech_aptitude" -> magicAffinityOrTechAptitude;
            default -> 0.0;
        };
    }

    /**
     * Creates a deep copy of these attributes.
     *
     * @return a new EntityAttributes with identical values
     */
    public EntityAttributes copy() {
        return new EntityAttributes(strength, speed, perception, intelligence,
                charisma, endurance, magicAffinityOrTechAptitude);
    }

    // --- Getters ---

    public double getStrength() { return strength; }
    public double getSpeed() { return speed; }
    public double getPerception() { return perception; }
    public double getIntelligence() { return intelligence; }
    public double getCharisma() { return charisma; }
    public double getEndurance() { return endurance; }
    public double getMagicAffinityOrTechAptitude() { return magicAffinityOrTechAptitude; }

    @Override
    public String toString() {
        return "EntityAttributes{str=%.1f, spd=%.1f, per=%.1f, int=%.1f, cha=%.1f, end=%.1f, mag=%.1f}"
                .formatted(strength, speed, perception, intelligence, charisma, endurance,
                        magicAffinityOrTechAptitude);
    }
}
