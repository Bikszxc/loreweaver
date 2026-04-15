package com.loreweaver.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents a geographic region in the world.
 *
 * <p>Regions are the fundamental spatial unit — entities reside in regions,
 * trade routes connect regions, and events occur within regions.</p>
 */
public class Region {

    /**
     * A historical record of a significant event that occurred in this region.
     */
    public record HistoricalRecord(long tick, String description, String eventType) {}

    private final String regionId;
    private final String name;
    private final TerrainType terrain;
    private double fertility;
    private double magicDensity;
    private double diseasePressure;
    private double defenseRating;
    private final List<String> adjacentRegionIds;
    private final List<String> entityIds;
    private final List<HistoricalRecord> history;
    private final Map<String, Double> resourceYields;
    private String controllingFactionId;

    /**
     * Constructs a new Region.
     *
     * @param regionId the unique region identifier
     * @param name     the display name
     * @param terrain  the terrain type
     */
    public Region(String regionId, String name, TerrainType terrain) {
        this.regionId = regionId;
        this.name = name;
        this.terrain = terrain;
        this.fertility = terrain.getBaseFertility();
        this.magicDensity = terrain.getBaseMagicDensity();
        this.diseasePressure = 0.0;
        this.defenseRating = terrain.getBaseDefense() * 50.0;
        this.adjacentRegionIds = new ArrayList<>();
        this.entityIds = new ArrayList<>();
        this.history = new ArrayList<>();
        this.resourceYields = new HashMap<>();
    }

    /** Adds an adjacent region connection. */
    public void addAdjacentRegion(String regionId) {
        if (!adjacentRegionIds.contains(regionId)) {
            adjacentRegionIds.add(regionId);
        }
    }

    /** Registers an entity as present in this region. */
    public void addEntity(String entityId) {
        if (!entityIds.contains(entityId)) {
            entityIds.add(entityId);
        }
    }

    /** Removes an entity from this region. */
    public void removeEntity(String entityId) {
        entityIds.remove(entityId);
    }

    /** Records a historical event. */
    public void addHistoricalRecord(long tick, String description, String eventType) {
        history.add(new HistoricalRecord(tick, description, eventType));
    }

    /** Sets a resource yield for this region. */
    public void setResourceYield(String resourceType, double yield) {
        resourceYields.put(resourceType, yield);
    }

    /** Applies seasonal modifiers to fertility and disease. */
    public void applySeason(String season) {
        switch (season) {
            case "SPRING" -> {
                fertility = Math.min(1.0, terrain.getBaseFertility() * 1.3);
                diseasePressure = Math.max(0, diseasePressure - 0.05);
            }
            case "SUMMER" -> {
                fertility = terrain.getBaseFertility();
                diseasePressure += 0.02;
            }
            case "AUTUMN" -> {
                fertility = terrain.getBaseFertility() * 0.8;
            }
            case "WINTER" -> {
                fertility = terrain.getBaseFertility() * 0.3;
                diseasePressure = Math.max(0, diseasePressure - 0.1);
            }
        }
    }

    // --- Getters ---
    public String getRegionId() { return regionId; }
    public String getName() { return name; }
    public TerrainType getTerrain() { return terrain; }
    public double getFertility() { return fertility; }
    public double getMagicDensity() { return magicDensity; }
    public double getDiseasePressure() { return diseasePressure; }
    public double getDefenseRating() { return defenseRating; }
    public List<String> getAdjacentRegionIds() { return Collections.unmodifiableList(adjacentRegionIds); }
    public List<String> getEntityIds() { return Collections.unmodifiableList(entityIds); }
    public int getEntityCount() { return entityIds.size(); }
    public List<HistoricalRecord> getHistory() { return Collections.unmodifiableList(history); }
    public Map<String, Double> getResourceYields() { return Map.copyOf(resourceYields); }
    public String getControllingFactionId() { return controllingFactionId; }
    public void setControllingFactionId(String id) { this.controllingFactionId = id; }
    public void setFertility(double f) { this.fertility = f; }
    public void setMagicDensity(double m) { this.magicDensity = m; }
    public void setDiseasePressure(double d) { this.diseasePressure = d; }
    public void setDefenseRating(double d) { this.defenseRating = d; }

    @Override
    public String toString() {
        return "%s[%s] (%s, entities=%d)".formatted(name, regionId, terrain.getDisplayName(), entityIds.size());
    }
}
