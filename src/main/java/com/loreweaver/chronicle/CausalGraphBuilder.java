package com.loreweaver.chronicle;

import com.loreweaver.event.WorldEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds a causal graph (DAG) from world events for why-chain analysis.
 *
 * <p>Edges represent causal relationships: one event leading to another.
 * Supports why-chain traversal ("why did X happen?") and causal weight scoring.</p>
 */
public class CausalGraphBuilder {

    /** A node in the causal graph. */
    public record CausalNode(WorldEvent event, List<String> causeIds, double causalWeight) {}

    private final Map<String, CausalNode> nodes; // eventId → node
    private final Map<String, List<String>> edges; // eventId → list of caused eventIds
    private int nextId;

    /** Constructs a new CausalGraphBuilder. */
    public CausalGraphBuilder() {
        this.nodes = new HashMap<>();
        this.edges = new HashMap<>();
        this.nextId = 0;
    }

    /**
     * Adds an event to the causal graph with its cause events.
     *
     * @param event    the new event
     * @param causeIds the IDs of events that caused this one
     * @return the assigned node ID
     */
    public String addEvent(WorldEvent event, List<String> causeIds) {
        String nodeId = "causal_" + (nextId++);
        double weight = computeCausalWeight(event);
        nodes.put(nodeId, new CausalNode(event, causeIds != null ? causeIds : List.of(), weight));

        // Add forward edges from causes to this event
        if (causeIds != null) {
            for (String causeId : causeIds) {
                edges.computeIfAbsent(causeId, k -> new ArrayList<>()).add(nodeId);
            }
        }
        return nodeId;
    }

    /**
     * Traces the why-chain: finds all root causes of a given event.
     *
     * @param nodeId the event to trace
     * @return the chain of cause events from root to the given event
     */
    public List<WorldEvent> traceWhyChain(String nodeId) {
        List<WorldEvent> chain = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        traceBackward(nodeId, chain, visited);
        return chain;
    }

    private void traceBackward(String nodeId, List<WorldEvent> chain, Set<String> visited) {
        if (visited.contains(nodeId)) return;
        visited.add(nodeId);

        CausalNode node = nodes.get(nodeId);
        if (node == null) return;

        for (String causeId : node.causeIds) {
            traceBackward(causeId, chain, visited);
        }
        chain.add(node.event);
    }

    /**
     * Returns all consequences of a given event (forward traversal).
     */
    public List<WorldEvent> traceConsequences(String nodeId) {
        List<WorldEvent> consequences = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        traceForward(nodeId, consequences, visited);
        return consequences;
    }

    private void traceForward(String nodeId, List<WorldEvent> consequences, Set<String> visited) {
        if (visited.contains(nodeId)) return;
        visited.add(nodeId);

        List<String> caused = edges.getOrDefault(nodeId, List.of());
        for (String causedId : caused) {
            CausalNode node = nodes.get(causedId);
            if (node != null) {
                consequences.add(node.event);
                traceForward(causedId, consequences, visited);
            }
        }
    }

    private double computeCausalWeight(WorldEvent event) {
        return switch (event.getPriority()) {
            case CRITICAL -> 10.0;
            case HIGH -> 5.0;
            case NORMAL -> 2.0;
            case BACKGROUND -> 0.5;
        };
    }

    // --- Getters ---
    public int getNodeCount() { return nodes.size(); }
    public int getEdgeCount() { return edges.values().stream().mapToInt(List::size).sum(); }
}
