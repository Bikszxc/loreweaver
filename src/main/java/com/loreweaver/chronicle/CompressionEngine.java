package com.loreweaver.chronicle;

import com.loreweaver.event.WorldEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Compresses large event logs for LLM token budget constraints.
 *
 * <p>Five compression strategies:</p>
 * <ol>
 *   <li>KEEP_ANNOTATED — keep only Chronicle-annotated events</li>
 *   <li>PRIORITY_FILTER — keep only HIGH/CRITICAL events</li>
 *   <li>TEMPORAL_SAMPLE — keep every Nth event</li>
 *   <li>TYPE_DEDUP — keep only the first event of each type per tick range</li>
 *   <li>NARRATIVE_SUMMARY — group events into narrative blocks</li>
 * </ol>
 */
public class CompressionEngine {

    public enum Strategy {
        KEEP_ANNOTATED, PRIORITY_FILTER, TEMPORAL_SAMPLE, TYPE_DEDUP, NARRATIVE_SUMMARY
    }

    /**
     * Compresses an event log using the specified strategy.
     *
     * @param events the full event log
     * @param strategy the compression strategy
     * @param targetSize the target number of events (approximate)
     * @return the compressed event list
     */
    public List<WorldEvent> compress(List<WorldEvent> events, Strategy strategy, int targetSize) {
        return switch (strategy) {
            case KEEP_ANNOTATED -> keepAnnotated(events);
            case PRIORITY_FILTER -> priorityFilter(events);
            case TEMPORAL_SAMPLE -> temporalSample(events, targetSize);
            case TYPE_DEDUP -> typeDedup(events);
            case NARRATIVE_SUMMARY -> narrativeSummary(events, targetSize);
        };
    }

    private List<WorldEvent> keepAnnotated(List<WorldEvent> events) {
        return events.stream()
                .filter(e -> e.getChronicleAnnotation() != null && !e.getChronicleAnnotation().isEmpty())
                .toList();
    }

    private List<WorldEvent> priorityFilter(List<WorldEvent> events) {
        return events.stream()
                .filter(e -> e.getPriority().getOrder() <= 2) // CRITICAL and HIGH
                .toList();
    }

    private List<WorldEvent> temporalSample(List<WorldEvent> events, int targetSize) {
        if (events.size() <= targetSize) return events;
        int step = Math.max(1, events.size() / targetSize);
        List<WorldEvent> sampled = new ArrayList<>();
        for (int i = 0; i < events.size(); i += step) {
            sampled.add(events.get(i));
        }
        return sampled;
    }

    private List<WorldEvent> typeDedup(List<WorldEvent> events) {
        Map<String, WorldEvent> seen = new HashMap<>();
        for (WorldEvent event : events) {
            String key = event.getType() + "_" + (event.getTick() / 10);
            seen.putIfAbsent(key, event);
        }
        return seen.values().stream()
                .sorted(Comparator.comparingLong(WorldEvent::getTick))
                .collect(Collectors.toList());
    }

    private List<WorldEvent> narrativeSummary(List<WorldEvent> events, int targetSize) {
        // Group events into narrative blocks of 10 ticks, keep the most impactful from each
        Map<Long, List<WorldEvent>> groups = events.stream()
                .collect(Collectors.groupingBy(e -> e.getTick() / 10));

        List<WorldEvent> summary = new ArrayList<>();
        for (var entry : groups.entrySet().stream()
                .sorted(Comparator.comparingLong(Map.Entry::getKey)).toList()) {
            // Keep the highest-priority event from each group
            entry.getValue().stream()
                    .min(Comparator.comparingInt(e -> e.getPriority().getOrder()))
                    .ifPresent(summary::add);
        }

        if (summary.size() > targetSize) {
            return summary.subList(0, targetSize);
        }
        return summary;
    }
}
