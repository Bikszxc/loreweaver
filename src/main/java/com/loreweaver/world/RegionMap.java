package com.loreweaver.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Graph-based region map with adjacency, A* pathfinding, and radius search.
 *
 * <p>Regions are nodes, adjacency edges are bidirectional connections.
 * The A* pathfinding uses terrain movement cost as the edge weight.</p>
 */
public class RegionMap {

    private final Map<String, Region> regions;

    /** Constructs an empty RegionMap. */
    public RegionMap() {
        this.regions = new HashMap<>();
    }

    /** Adds a region to the map. */
    public void addRegion(Region region) {
        regions.put(region.getRegionId(), region);
    }

    /** Connects two regions bidirectionally. */
    public void connect(String regionIdA, String regionIdB) {
        Region a = regions.get(regionIdA);
        Region b = regions.get(regionIdB);
        if (a != null && b != null) {
            a.addAdjacentRegion(regionIdB);
            b.addAdjacentRegion(regionIdA);
        }
    }

    /** Returns a region by ID. */
    public Optional<Region> getRegion(String regionId) {
        return Optional.ofNullable(regions.get(regionId));
    }

    /** Returns all regions. */
    public List<Region> getAllRegions() {
        return List.copyOf(regions.values());
    }

    /** Returns all regions adjacent to the given region. */
    public List<Region> getAdjacentRegions(String regionId) {
        Region region = regions.get(regionId);
        if (region == null) return List.of();
        return region.getAdjacentRegionIds().stream()
                .map(regions::get)
                .filter(r -> r != null)
                .toList();
    }

    /**
     * A* pathfinding between two regions using terrain movement cost.
     *
     * @param startId the starting region ID
     * @param goalId  the goal region ID
     * @return the path as a list of region IDs (empty if unreachable)
     */
    public List<String> findPath(String startId, String goalId) {
        if (!regions.containsKey(startId) || !regions.containsKey(goalId)) {
            return List.of();
        }
        if (startId.equals(goalId)) {
            return List.of(startId);
        }

        Map<String, Double> gScore = new HashMap<>();
        Map<String, String> cameFrom = new HashMap<>();
        Set<String> closedSet = new HashSet<>();

        gScore.put(startId, 0.0);

        PriorityQueue<String> openSet = new PriorityQueue<>(
                Comparator.comparingDouble(id -> gScore.getOrDefault(id, Double.MAX_VALUE))
        );
        openSet.add(startId);

        while (!openSet.isEmpty()) {
            String current = openSet.poll();

            if (current.equals(goalId)) {
                return reconstructPath(cameFrom, current);
            }

            closedSet.add(current);
            Region currentRegion = regions.get(current);
            if (currentRegion == null) continue;

            for (String neighborId : currentRegion.getAdjacentRegionIds()) {
                if (closedSet.contains(neighborId)) continue;

                Region neighbor = regions.get(neighborId);
                if (neighbor == null) continue;

                double tentativeG = gScore.getOrDefault(current, Double.MAX_VALUE)
                        + neighbor.getTerrain().getMovementCost();

                if (tentativeG < gScore.getOrDefault(neighborId, Double.MAX_VALUE)) {
                    cameFrom.put(neighborId, current);
                    gScore.put(neighborId, tentativeG);
                    if (!openSet.contains(neighborId)) {
                        openSet.add(neighborId);
                    }
                }
            }
        }

        return List.of(); // Unreachable
    }

    /**
     * Radius search — finds all regions reachable within a given movement budget.
     *
     * @param startId       the start region
     * @param movementBudget the maximum total movement cost
     * @return a list of reachable regions within budget
     */
    public List<Region> findRegionsInRadius(String startId, int movementBudget) {
        List<Region> result = new ArrayList<>();
        Map<String, Integer> costSoFar = new HashMap<>();
        PriorityQueue<String> frontier = new PriorityQueue<>(
                Comparator.comparingInt(id -> costSoFar.getOrDefault(id, Integer.MAX_VALUE))
        );

        frontier.add(startId);
        costSoFar.put(startId, 0);

        while (!frontier.isEmpty()) {
            String current = frontier.poll();
            Region currentRegion = regions.get(current);
            if (currentRegion == null) continue;

            result.add(currentRegion);

            for (String neighborId : currentRegion.getAdjacentRegionIds()) {
                Region neighbor = regions.get(neighborId);
                if (neighbor == null) continue;

                int newCost = costSoFar.getOrDefault(current, 0) + neighbor.getTerrain().getMovementCost();
                if (newCost <= movementBudget
                        && newCost < costSoFar.getOrDefault(neighborId, Integer.MAX_VALUE)) {
                    costSoFar.put(neighborId, newCost);
                    frontier.add(neighborId);
                }
            }
        }

        return result;
    }

    private List<String> reconstructPath(Map<String, String> cameFrom, String current) {
        List<String> path = new ArrayList<>();
        path.add(current);
        while (cameFrom.containsKey(current)) {
            current = cameFrom.get(current);
            path.add(current);
        }
        Collections.reverse(path);
        return path;
    }

    /** Returns the total number of regions. */
    public int getRegionCount() { return regions.size(); }
}
