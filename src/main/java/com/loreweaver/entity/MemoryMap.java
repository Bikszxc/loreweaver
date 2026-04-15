package com.loreweaver.entity;

import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Memory system for an entity, storing witnessed events and rumors as retrievable memories.
 *
 * <p>Memories are organized by tick in a {@link TreeMap} for efficient temporal queries.
 * The memory system supports rumor propagation with reliability decay — each retelling
 * multiplies reliability by a configurable factor (default 0.85).</p>
 *
 * <p>Memory management includes consolidation (compress old memories into summaries)
 * and forgetting (remove very old memories), preventing unbounded memory growth.</p>
 *
 * @see Entity
 * @see MemoryEntry
 */
public class MemoryMap {

    private static final double RUMOR_RELIABILITY_DECAY = 0.85;
    private static final int DEFAULT_CONSOLIDATION_THRESHOLD = 50;
    private static final int DEFAULT_FORGET_THRESHOLD = 200;

    private final TreeMap<Long, List<MemoryEntry>> memories;
    private final int consolidationThreshold;
    private final int forgetThreshold;

    /**
     * Constructs a new empty MemoryMap with default thresholds.
     */
    public MemoryMap() {
        this(DEFAULT_CONSOLIDATION_THRESHOLD, DEFAULT_FORGET_THRESHOLD);
    }

    /**
     * Constructs a new empty MemoryMap with specified thresholds.
     *
     * @param consolidationThreshold ticks before memories get consolidated
     * @param forgetThreshold        ticks before memories are forgotten
     */
    public MemoryMap(int consolidationThreshold, int forgetThreshold) {
        this.memories = new TreeMap<>();
        this.consolidationThreshold = consolidationThreshold;
        this.forgetThreshold = forgetThreshold;
    }

    /**
     * Stores a new memory entry.
     *
     * @param event       the world event being remembered
     * @param isRumor     true if heard from another entity, false if witnessed
     * @param sourceId    the ID of the entity who told the rumor (null if witnessed)
     * @param reliability the reliability of this memory (1.0 for witnessed)
     */
    public void remember(WorldEvent event, boolean isRumor, String sourceId, double reliability) {
        MemoryEntry entry = new MemoryEntry(
                event.getTick(),
                event,
                computeEmotionalWeight(event),
                isRumor,
                sourceId,
                reliability
        );
        memories.computeIfAbsent(event.getTick(), k -> new ArrayList<>()).add(entry);
    }

    /**
     * Stores a directly witnessed event with full reliability.
     *
     * @param event the witnessed event
     */
    public void rememberWitnessed(WorldEvent event) {
        remember(event, false, null, 1.0);
    }

    /**
     * Stores a rumor with reliability decayed from the source.
     *
     * @param event             the rumored event
     * @param sourceId          who told the rumor
     * @param sourceReliability the reliability of the source's memory
     */
    public void rememberRumor(WorldEvent event, String sourceId, double sourceReliability) {
        remember(event, true, sourceId, sourceReliability * RUMOR_RELIABILITY_DECAY);
    }

    /**
     * Retrieves memories of a specific event type, most recent first.
     *
     * @param eventType  the type of event to recall
     * @param maxResults maximum number of memories to return
     * @return a list of matching memory entries, ordered by recency
     */
    public List<MemoryEntry> recall(WorldEventType eventType, int maxResults) {
        return memories.descendingMap().values().stream()
                .flatMap(List::stream)
                .filter(entry -> entry.event().getType() == eventType)
                .limit(maxResults)
                .collect(Collectors.toList());
    }

    /**
     * Retrieves all memories from a specific tick range.
     *
     * @param fromTick starting tick (inclusive)
     * @param toTick   ending tick (inclusive)
     * @return list of memory entries in the range
     */
    public List<MemoryEntry> recallRange(long fromTick, long toTick) {
        return memories.subMap(fromTick, true, toTick, true).values().stream()
                .flatMap(List::stream)
                .collect(Collectors.toList());
    }

    /**
     * Consolidates memories older than the consolidation threshold into summary entries.
     *
     * <p>Groups old memories by type and creates a single summary entry per type,
     * reducing memory footprint while preserving aggregate information.</p>
     *
     * @param currentTick the current simulation tick
     */
    public void consolidate(long currentTick) {
        long threshold = currentTick - consolidationThreshold;
        var oldEntries = memories.headMap(threshold, true);

        if (oldEntries.isEmpty()) return;

        // Count events by type for summary
        var typeCounts = oldEntries.values().stream()
                .flatMap(List::stream)
                .collect(Collectors.groupingBy(
                        entry -> entry.event().getType(),
                        Collectors.counting()
                ));

        // Find the highest emotional weight per type
        var maxWeights = oldEntries.values().stream()
                .flatMap(List::stream)
                .collect(Collectors.groupingBy(
                        entry -> entry.event().getType(),
                        Collectors.maxBy((a, b) -> Double.compare(a.emotionalWeight(), b.emotionalWeight()))
                ));

        // Reduce each type to its most significant memory
        long consolidationTick = oldEntries.isEmpty() ? threshold : oldEntries.firstKey();
        List<MemoryEntry> consolidated = new ArrayList<>();

        for (var entry : maxWeights.entrySet()) {
            entry.getValue().ifPresent(mem -> {
                // Keep the most emotionally significant memory of each type
                if (mem.emotionalWeight() > 0.3 || typeCounts.getOrDefault(entry.getKey(), 0L) > 5) {
                    consolidated.add(mem);
                }
            });
        }

        // Remove old entries and add consolidated ones
        oldEntries.clear();
        if (!consolidated.isEmpty()) {
            memories.put(consolidationTick, consolidated);
        }
    }

    /**
     * Forgets (removes) memories older than the forget threshold.
     *
     * @param currentTick the current simulation tick
     */
    public void forget(long currentTick) {
        long threshold = currentTick - forgetThreshold;
        memories.headMap(threshold, true).clear();
    }

    /**
     * Checks if this entity has any information about a specific entity.
     *
     * @param entityId the entity ID to check for
     * @return true if any memory references this entity
     */
    public boolean knowsAbout(String entityId) {
        return memories.values().stream()
                .flatMap(List::stream)
                .anyMatch(entry -> {
                    WorldEvent e = entry.event();
                    return entityId.equals(e.getSourceEntityId()) ||
                           entityId.equals(e.getTargetEntityId()) ||
                           e.getWitnessEntityIds().contains(entityId);
                });
    }

    /**
     * Gets memories involving a specific entity, for sharing as rumors.
     *
     * @param entityId   the entity to get memories about
     * @param maxResults maximum memories to return
     * @return list of memory entries involving the entity
     */
    public List<MemoryEntry> getMemoriesAbout(String entityId, int maxResults) {
        return memories.descendingMap().values().stream()
                .flatMap(List::stream)
                .filter(entry -> {
                    WorldEvent e = entry.event();
                    return entityId.equals(e.getSourceEntityId()) ||
                           entityId.equals(e.getTargetEntityId());
                })
                .limit(maxResults)
                .collect(Collectors.toList());
    }

    /**
     * Returns the total number of memory entries.
     *
     * @return total memory count
     */
    public int getMemoryCount() {
        return memories.values().stream().mapToInt(List::size).sum();
    }

    /**
     * Returns an unmodifiable view of all memories.
     *
     * @return unmodifiable map of tick to memory entries
     */
    public TreeMap<Long, List<MemoryEntry>> getAllMemories() {
        return new TreeMap<>(memories);
    }

    /**
     * Computes how emotionally impactful a given event is for memory weighting.
     */
    private double computeEmotionalWeight(WorldEvent event) {
        return switch (event.getType()) {
            case ENTITY_DEATH -> 1.0;
            case BETRAYAL -> 0.95;
            case COMBAT_INITIATED, COMBAT_RESOLVED -> 0.7;
            case ALLIANCE_FORMED, WAR_DECLARED -> 0.8;
            case TRADE_COMPLETED -> 0.3;
            case AMBITION_ACHIEVED, AMBITION_FAILED -> 0.9;
            case PROPHECY_FULFILLED, LEGEND_BORN -> 0.95;
            case WORLD_STATE_TRANSITION -> 0.6;
            case RUMOR_SPREAD -> 0.2;
            default -> 0.4;
        };
    }

    /**
     * Creates a deep copy of this memory map.
     *
     * @return a new MemoryMap with identical entries
     */
    public MemoryMap copy() {
        MemoryMap copy = new MemoryMap(consolidationThreshold, forgetThreshold);
        for (var entry : memories.entrySet()) {
            copy.memories.put(entry.getKey(), new ArrayList<>(entry.getValue()));
        }
        return copy;
    }

    /**
     * A single memory entry representing a remembered or rumored event.
     *
     * @param tick            the tick when this memory was formed
     * @param event           the world event being remembered
     * @param emotionalWeight how impactful this memory is (0.0–1.0)
     * @param isRumor         false if witnessed firsthand, true if told by another entity
     * @param sourceEntityId  who told the rumor (null if witnessed)
     * @param reliability     trust score (1.0 for witnessed, decays for rumors)
     */
    public record MemoryEntry(
            long tick,
            WorldEvent event,
            double emotionalWeight,
            boolean isRumor,
            String sourceEntityId,
            double reliability
    ) {}
}
