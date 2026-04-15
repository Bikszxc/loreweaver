package com.loreweaver.core;

import com.loreweaver.entity.EntityView;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Immutable, read-only view of the world state passed to entity tick() and strategy decide() calls.
 *
 * <p><strong>CRITICAL CONTRACT</strong>: This interface MUST expose zero mutation methods.
 * All returned objects must be immutable copies or immutable wrappers. Any attempt to
 * cast an implementation of this interface to {@code WorldContext} MUST throw
 * {@link UnsupportedOperationException}.</p>
 *
 * <p>This separation ensures that entities processing in parallel during the read phase
 * cannot accidentally mutate the world state, preventing race conditions.</p>
 *
 * @see WorldContext
 */
public interface WorldStateView {

    /**
     * Returns an immutable view of a specific entity.
     *
     * @param id the entity ID
     * @return the entity view, or empty if not found
     */
    Optional<EntityView> getEntity(String id);

    /**
     * Returns immutable views of all entities in a specific region.
     *
     * @param regionId the region to query
     * @return an unmodifiable list of entity views
     */
    List<EntityView> getEntitiesInRegion(String regionId);

    /**
     * Returns immutable views of all entities in the world.
     *
     * @return an unmodifiable list of all entity views
     */
    List<EntityView> getAllEntities();

    /**
     * Returns the current value of a global metric.
     *
     * @param key the metric name
     * @return the metric value
     */
    double getMetric(String key);

    /**
     * Returns the name/ID of the current world state.
     *
     * @return the world state name
     */
    String getCurrentWorldStateName();

    /**
     * Returns views of regions adjacent to the specified region.
     *
     * @param regionId the region to query adjacency for
     * @return an unmodifiable list of adjacent region views
     */
    List<RegionView> getAdjacentRegions(String regionId);

    /**
     * Returns an immutable snapshot of the economy.
     *
     * @return the economy snapshot
     */
    EconomySnapshot getEconomySnapshot();

    /**
     * Returns relationship data for a specific entity.
     *
     * @param entityId the entity ID
     * @return the relationship view
     */
    RelationshipView getRelationships(String entityId);

    /**
     * Returns the current simulation tick.
     *
     * @return the tick number
     */
    long getCurrentTick();

    /**
     * Returns a view of the calendar system.
     *
     * @return the calendar view
     */
    CalendarView getCalendar();

    /**
     * Returns all global metrics as an unmodifiable map.
     *
     * @return map of metric name → value
     */
    Map<String, Double> getGlobalMetrics();

    /**
     * Returns the region view for a specific region.
     *
     * @param regionId the region ID
     * @return the region view, or null if not found
     */
    RegionView getRegionView(String regionId);

    /**
     * Returns the current world state's global modifiers (e.g., combatMod, tradeMod).
     * Strategies should use this to adjust behavior based on world state.
     *
     * @return an unmodifiable map of modifier name → multiplier
     */
    Map<String, Double> getWorldStateModifiers();

    // --- Immutable snapshot records ---

    /**
     * Immutable view of a region.
     */
    record RegionView(
            String regionId,
            String name,
            String terrain,
            double fertility,
            double magicDensity,
            double diseasePressure,
            double defenseRating,
            int entityCount,
            int movementCost
    ) {}

    /**
     * Immutable snapshot of the economy.
     */
    record EconomySnapshot(
            Map<String, Double> resourcePrices,
            Map<String, Double> globalSupply,
            Map<String, Double> globalDemand,
            double globalTradeVolume,
            double inflationIndex
    ) {}

    /**
     * Immutable view of an entity's relationships.
     */
    record RelationshipView(
            String entityId,
            Map<String, Double> trustLevels,
            List<String> allyIds,
            List<String> enemyIds
    ) {}

    /**
     * Immutable view of the calendar.
     */
    record CalendarView(
            long currentTick,
            int currentDay,
            int currentYear,
            String currentSeason,
            Map<String, Double> seasonModifiers
    ) {}
}
