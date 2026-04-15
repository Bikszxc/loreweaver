package com.loreweaver.branch;

import com.loreweaver.core.WorldContext;
import com.loreweaver.event.WorldEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages parallel timeline branches for counterfactual analysis.
 *
 * <p>Creates snapshots, spawns branches, and compares outcomes.</p>
 */
public class BranchManager {

    /** A divergence report comparing two timelines. */
    public record DivergenceReport(String branchId, String referenceBranchId,
                                    Map<String, Object> metrics,
                                    List<String> keyDifferences) {}

    private final Map<String, List<WorldEvent>> branches; // branchId → event log
    private final Map<String, Map<String, Double>> branchMetrics;
    private int nextBranchId;

    public BranchManager() {
        this.branches = new HashMap<>();
        this.branchMetrics = new HashMap<>();
        this.nextBranchId = 0;
    }

    /**
     * Creates a new branch from the current state.
     *
     * @param description the branch description
     * @return the new branch ID
     */
    public String createBranch(String description) {
        String branchId = "branch_" + (nextBranchId++);
        branches.put(branchId, new ArrayList<>());
        branchMetrics.put(branchId, new HashMap<>());
        return branchId;
    }

    /** Records an event in a branch. */
    public void recordEvent(String branchId, WorldEvent event) {
        branches.computeIfAbsent(branchId, k -> new ArrayList<>()).add(event);
    }

    /** Records metrics for a branch snapshot. */
    public void recordMetrics(String branchId, Map<String, Double> metrics) {
        branchMetrics.put(branchId, new HashMap<>(metrics));
    }

    /**
     * Compares two branches and generates a divergence report.
     */
    public DivergenceReport compare(String branchA, String branchB) {
        List<WorldEvent> eventsA = branches.getOrDefault(branchA, List.of());
        List<WorldEvent> eventsB = branches.getOrDefault(branchB, List.of());
        Map<String, Double> metricsA = branchMetrics.getOrDefault(branchA, Map.of());
        Map<String, Double> metricsB = branchMetrics.getOrDefault(branchB, Map.of());

        List<String> differences = new ArrayList<>();
        differences.add("Branch A events: " + eventsA.size() + " vs Branch B events: " + eventsB.size());

        for (String key : metricsA.keySet()) {
            double valA = metricsA.getOrDefault(key, 0.0);
            double valB = metricsB.getOrDefault(key, 0.0);
            if (Math.abs(valA - valB) > 1.0) {
                differences.add(key + ": " + valA + " vs " + valB);
            }
        }

        Map<String, Object> combinedMetrics = new HashMap<>();
        combinedMetrics.put("branchA_events", eventsA.size());
        combinedMetrics.put("branchB_events", eventsB.size());
        combinedMetrics.putAll(metricsA);

        return new DivergenceReport(branchA, branchB, combinedMetrics, differences);
    }

    // --- Getters ---
    public Map<String, List<WorldEvent>> getAllBranches() { return Map.copyOf(branches); }
    public int getBranchCount() { return branches.size(); }
}
