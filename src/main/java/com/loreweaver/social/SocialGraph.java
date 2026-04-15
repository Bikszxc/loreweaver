package com.loreweaver.social;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Social graph tracking all inter-entity relationships.
 *
 * <p>Features: relationship lookup, coalition detection, reputation propagation,
 * and ally/enemy queries.</p>
 */
public class SocialGraph {

    /** Keyed by "A::B" where A < B alphabetically to avoid duplicates. */
    private final Map<String, Relationship> relationships;

    /** Constructs an empty SocialGraph. */
    public SocialGraph() {
        this.relationships = new HashMap<>();
    }

    /** Returns or creates a relationship between two entities. */
    public Relationship getOrCreate(String entityIdA, String entityIdB) {
        String key = makeKey(entityIdA, entityIdB);
        return relationships.computeIfAbsent(key,
                k -> new Relationship(entityIdA, entityIdB));
    }

    /** Gets an existing relationship (if any). */
    public Optional<Relationship> get(String entityIdA, String entityIdB) {
        return Optional.ofNullable(relationships.get(makeKey(entityIdA, entityIdB)));
    }

    /** Returns all allies of an entity (positive overall score). */
    public List<String> getAllies(String entityId) {
        List<String> allies = new ArrayList<>();
        for (var entry : relationships.entrySet()) {
            Relationship r = entry.getValue();
            if (r.isFriendly()) {
                if (r.getEntityIdA().equals(entityId)) allies.add(r.getEntityIdB());
                else if (r.getEntityIdB().equals(entityId)) allies.add(r.getEntityIdA());
            }
        }
        return allies;
    }

    /** Returns all enemies of an entity (negative overall score). */
    public List<String> getEnemies(String entityId) {
        List<String> enemies = new ArrayList<>();
        for (var entry : relationships.entrySet()) {
            Relationship r = entry.getValue();
            if (r.isHostile()) {
                if (r.getEntityIdA().equals(entityId)) enemies.add(r.getEntityIdB());
                else if (r.getEntityIdB().equals(entityId)) enemies.add(r.getEntityIdA());
            }
        }
        return enemies;
    }

    /**
     * Detects coalitions — groups of entities with mutual positive relationships.
     *
     * @return a list of coalitions (each coalition is a set of entity IDs)
     */
    public List<Set<String>> detectCoalitions() {
        Map<String, Set<String>> adjacency = new HashMap<>();

        // Build adjacency for friendly relationships
        for (Relationship r : relationships.values()) {
            if (r.isFriendly()) {
                adjacency.computeIfAbsent(r.getEntityIdA(), k -> new HashSet<>())
                        .add(r.getEntityIdB());
                adjacency.computeIfAbsent(r.getEntityIdB(), k -> new HashSet<>())
                        .add(r.getEntityIdA());
            }
        }

        // BFS to find connected components (coalitions)
        Set<String> visited = new HashSet<>();
        List<Set<String>> coalitions = new ArrayList<>();

        for (String entityId : adjacency.keySet()) {
            if (visited.contains(entityId)) continue;

            Set<String> coalition = new HashSet<>();
            List<String> queue = new ArrayList<>();
            queue.add(entityId);

            while (!queue.isEmpty()) {
                String current = queue.remove(0);
                if (visited.contains(current)) continue;
                visited.add(current);
                coalition.add(current);

                Set<String> neighbors = adjacency.getOrDefault(current, Set.of());
                for (String neighbor : neighbors) {
                    if (!visited.contains(neighbor)) {
                        queue.add(neighbor);
                    }
                }
            }

            if (coalition.size() > 1) {
                coalitions.add(coalition);
            }
        }

        return coalitions;
    }

    /**
     * Propagates reputation from one entity to its social connections.
     *
     * @param entityId     the entity whose reputation is being propagated
     * @param axis         the reputation axis
     * @param magnitude    the magnitude
     * @param propagation  the decay factor per hop (0.0–1.0)
     */
    public void propagateReputation(String entityId, String axis, double magnitude,
                                     double propagation) {
        Set<String> visited = new HashSet<>();
        visited.add(entityId);
        List<String> frontier = getAllies(entityId);
        double currentMagnitude = magnitude * propagation;

        while (!frontier.isEmpty() && currentMagnitude > 0.01) {
            List<String> nextFrontier = new ArrayList<>();
            for (String neighbor : frontier) {
                if (visited.contains(neighbor)) continue;
                visited.add(neighbor);

                // Apply reputation to relationship
                Relationship r = getOrCreate(entityId, neighbor);
                r.modify(axis, currentMagnitude);

                nextFrontier.addAll(getAllies(neighbor));
            }
            frontier = nextFrontier;
            currentMagnitude *= propagation;
        }
    }

    /** Decays all relationships by the given rate. */
    public void decayAll(double rate) {
        relationships.values().forEach(r -> r.decay(rate));
    }

    /** Returns all relationships as a list. */
    public List<Relationship> getAllRelationships() {
        return List.copyOf(relationships.values());
    }

    /** Returns the total number of relationships tracked. */
    public int getRelationshipCount() { return relationships.size(); }

    private String makeKey(String a, String b) {
        return a.compareTo(b) < 0 ? a + "::" + b : b + "::" + a;
    }
}
