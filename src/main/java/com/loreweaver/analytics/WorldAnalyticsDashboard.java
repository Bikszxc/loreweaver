package com.loreweaver.analytics;

import com.loreweaver.chronicle.ChronicleAggregator;
import com.loreweaver.core.WorldContext;
import com.loreweaver.entity.Entity;
import com.loreweaver.event.WorldEventType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Computes 10+ analytics metrics and outputs a JSON-ready dashboard.
 */
public class WorldAnalyticsDashboard {

    private final WorldContext context;
    private final ChronicleAggregator chronicle;

    public WorldAnalyticsDashboard(WorldContext context, ChronicleAggregator chronicle) {
        this.context = context;
        this.chronicle = chronicle;
    }

    /**
     * Computes all analytics metrics.
     */
    public Map<String, Object> computeMetrics() {
        Map<String, Object> metrics = new HashMap<>();
        List<Entity> alive = context.getMutableEntities().stream()
                .filter(Entity::isAlive).toList();

        metrics.put("totalEntities", context.getMutableEntities().size());
        metrics.put("aliveEntities", alive.size());
        metrics.put("totalEvents", chronicle.getTotalEvents());
        metrics.put("currentWorldState", context.getCurrentWorldStateName());
        metrics.put("currentTick", context.getCurrentTick());

        // Average health
        double avgHealth = alive.stream()
                .mapToDouble(e -> e.getPersonalMetric("health"))
                .average().orElse(0);
        metrics.put("averageHealth", avgHealth);

        // Average wealth
        double avgWealth = alive.stream()
                .mapToDouble(e -> e.getPersonalMetric("wealth"))
                .average().orElse(0);
        metrics.put("averageWealth", avgWealth);

        // Global metrics
        metrics.put("globalMetrics", context.getGlobalMetrics());

        // Economy
        metrics.put("economy", context.getEconomyModel().getAllPrices());
        metrics.put("inflationIndex", context.getEconomyModel().getInflationIndex());
        metrics.put("tradeVolume", context.getEconomyModel().getGlobalTradeVolume());

        // Coalition count
        metrics.put("coalitionCount", context.getSocialGraph().detectCoalitions().size());
        metrics.put("relationshipCount", context.getSocialGraph().getRelationshipCount());

        // Event type distribution (top 10)
        Map<WorldEventType, Integer> counts = chronicle.getEventTypeCounts();
        metrics.put("topEventTypes", counts.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(10)
                .collect(HashMap::new, (m, e) -> m.put(e.getKey().name(), e.getValue()), HashMap::putAll));

        // Region statistics
        metrics.put("regionCount", context.getRegionMap().getRegionCount());

        return metrics;
    }

    /** Generates a JSON-formatted string of all metrics. */
    public String toJson() {
        return new com.google.gson.GsonBuilder().setPrettyPrinting()
                .create().toJson(computeMetrics());
    }
}
