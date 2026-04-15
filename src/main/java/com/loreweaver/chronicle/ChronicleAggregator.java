package com.loreweaver.chronicle;

import com.loreweaver.event.EventHandler;
import com.loreweaver.event.EventPriority;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * EventHandler that aggregates all world events into a structured chronicle.
 *
 * <p>Maintains a full chronological log, per-entity chronicles, per-region chronicles,
 * and provides context string generation for LLM consumption.</p>
 */
public class ChronicleAggregator implements EventHandler {

    private final List<WorldEvent> fullLog;
    private final Map<String, List<WorldEvent>> entityChronicles; // entityId → events
    private final Map<String, List<WorldEvent>> regionChronicles; // regionId → events
    private final Map<WorldEventType, Integer> eventTypeCounts;
    private final Map<String, String> entityNameMap; // entityId → display name

    /** Constructs a new ChronicleAggregator. */
    public ChronicleAggregator() {
        this.fullLog = Collections.synchronizedList(new ArrayList<>());
        this.entityChronicles = new ConcurrentHashMap<>();
        this.regionChronicles = new ConcurrentHashMap<>();
        this.eventTypeCounts = new ConcurrentHashMap<>();
        this.entityNameMap = new ConcurrentHashMap<>();
    }

    /** Register an entity's display name for chronicle resolution. */
    public void registerEntityName(String entityId, String displayName) {
        entityNameMap.put(entityId, displayName);
    }

    /** Resolve an entity ID to its display name, falling back to the ID. */
    public String resolveEntityName(String entityId) {
        if (entityId == null) return "World";
        return entityNameMap.getOrDefault(entityId, entityId);
    }

    @Override
    public String getHandlerId() { return "chronicle-aggregator"; }

    @Override
    public Set<WorldEventType> getSubscribedTypes() {
        return Set.of(WorldEventType.values()); // Subscribe to everything
    }

    @Override
    public EventPriority getHandlerPriority() {
        return EventPriority.BACKGROUND;
    }

    @Override
    public void onEvent(WorldEvent event) {
        fullLog.add(event);
        eventTypeCounts.merge(event.getType(), 1, Integer::sum);

        // Index by source entity
        if (event.getSourceEntityId() != null) {
            entityChronicles.computeIfAbsent(event.getSourceEntityId(),
                    k -> Collections.synchronizedList(new ArrayList<>())).add(event);
        }
        // Index by target entity
        if (event.getTargetEntityId() != null) {
            entityChronicles.computeIfAbsent(event.getTargetEntityId(),
                    k -> Collections.synchronizedList(new ArrayList<>())).add(event);
        }
        // Index by region
        if (event.getRegionId() != null) {
            regionChronicles.computeIfAbsent(event.getRegionId(),
                    k -> Collections.synchronizedList(new ArrayList<>())).add(event);
        }
    }

    /**
     * Generates a narrative context string suitable for LLM consumption.
     *
     * @param maxTokenBudget the approximate max characters for the context
     * @return the context string
     */
    /**
     * Generates a narrative context string for a specific tick range.
     *
     * @param fromTick       the start tick (inclusive)
     * @param toTick         the end tick (inclusive)
     * @param maxTokenBudget max characters
     * @return the context string
     */
    public String generateContextString(long fromTick, long toTick, int maxTokenBudget) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== WORLD CHRONICLE (Ticks ").append(fromTick).append("-").append(toTick).append(") ===\n");
        sb.append("Current Log Size: ").append(fullLog.size()).append(" events\n\n");

        // Filter annotated events by tick range
        List<WorldEvent> annotated = fullLog.stream()
                .filter(e -> e.getTick() >= fromTick && e.getTick() <= toTick)
                .filter(e -> e.getChronicleAnnotation() != null && !e.getChronicleAnnotation().isEmpty())
                .toList();

        sb.append("--- KEY EVENTS ---\n");
        // If we have too many events, prioritize the most RECENT ones within this window
        List<WorldEvent> prioritized = new ArrayList<>(annotated);
        if (prioritized.size() > 50) {
            prioritized = prioritized.subList(prioritized.size() - 50, prioritized.size());
        }

        for (WorldEvent event : prioritized) {
            String who = resolveEntityName(event.getSourceEntityId());
            String line = "[Tick %d] %s | %s: %s\n".formatted(
                    event.getTick(), who, event.getType(), event.getChronicleAnnotation());
            if (sb.length() + line.length() > maxTokenBudget - 500) break; // leave room for summary
            sb.append(line);
        }

        // Add event type summary for this window
        sb.append("\n--- CHAPTER EVENT DISTRIBUTION ---\n");
        Map<WorldEventType, Integer> windowCounts = new HashMap<>();
        fullLog.stream()
                .filter(e -> e.getTick() >= fromTick && e.getTick() <= toTick)
                .forEach(e -> windowCounts.merge(e.getType(), 1, Integer::sum));

        windowCounts.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(10)
                .forEach(e -> sb.append(e.getKey()).append(": ").append(e.getValue()).append("\n"));

        return sb.toString();
    }

    /** Legacy default context generation (cumulative). */
    public String generateContextString(int maxTokenBudget) {
        return generateContextString(0, Long.MAX_VALUE, maxTokenBudget);
    }

    /**
     * Returns the per-entity chronicle.
     */
    public EntityChronicle getEntityChronicle(String entityId) {
        List<WorldEvent> events = entityChronicles.getOrDefault(entityId, List.of());
        return new EntityChronicle(entityId, events);
    }

    // --- Getters ---
    public List<WorldEvent> getFullLog() { return List.copyOf(fullLog); }
    public int getTotalEvents() { return fullLog.size(); }
    public Map<WorldEventType, Integer> getEventTypeCounts() { return Map.copyOf(eventTypeCounts); }
    public List<WorldEvent> getRegionChronicle(String regionId) {
        return List.copyOf(regionChronicles.getOrDefault(regionId, List.of()));
    }
}
