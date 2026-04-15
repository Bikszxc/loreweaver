package com.loreweaver.chronicle;

import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Detects narrative arc patterns from event sequences.
 *
 * <p>Eight arc types: RISE_AND_FALL, RAGS_TO_RICHES, REVENGE, REDEMPTION,
 * TRAGEDY, QUEST, RIVALRY, LEGEND_FORGED.</p>
 */
public class NarrativeArc {

    public enum ArcType {
        RISE_AND_FALL("Rise and Fall"),
        RAGS_TO_RICHES("Rags to Riches"),
        REVENGE("Revenge"),
        REDEMPTION("Redemption"),
        TRAGEDY("Tragedy"),
        QUEST("The Quest"),
        RIVALRY("Bitter Rivalry"),
        LEGEND_FORGED("Legend Forged");

        private final String displayName;
        ArcType(String name) { this.displayName = name; }
        public String getDisplayName() { return displayName; }
    }

    /** A detected narrative arc. */
    public record DetectedArc(ArcType type, String entityId, List<WorldEvent> keyEvents,
                                String narrativeSummary) {}

    /**
     * Detects narrative arcs from an entity's chronicle.
     *
     * @param entityId the entity ID
     * @param events   the entity's event log
     * @return detected arcs
     */
    public List<DetectedArc> detectArcs(String entityId, List<WorldEvent> events) {
        List<DetectedArc> arcs = new ArrayList<>();

        if (hasPattern(events, RISE_EVENTS, FALL_EVENTS)) {
            arcs.add(new DetectedArc(ArcType.RISE_AND_FALL, entityId,
                    extractKeyEvents(events, RISE_EVENTS, FALL_EVENTS),
                    entityId + " rose to power and then fell from grace."));
        }

        if (hasRevengeArc(events)) {
            arcs.add(new DetectedArc(ArcType.REVENGE, entityId,
                    extractByTypes(events, Set.of(WorldEventType.BETRAYAL, WorldEventType.COMBAT_INITIATED)),
                    entityId + " avenged a betrayal with violence."));
        }

        if (hasRedemptionArc(events)) {
            arcs.add(new DetectedArc(ArcType.REDEMPTION, entityId,
                    extractByTypes(events, Set.of(WorldEventType.CRIME_COMMITTED, WorldEventType.PEACE_SIGNED)),
                    entityId + " turned from crime to become a peacemaker."));
        }

        if (hasLegendArc(events)) {
            arcs.add(new DetectedArc(ArcType.LEGEND_FORGED, entityId,
                    extractByTypes(events, Set.of(WorldEventType.LEGEND_BORN)),
                    "The deeds of " + entityId + " passed into legend."));
        }

        return arcs;
    }

    // --- Pattern detection helpers ---

    private static final Set<WorldEventType> RISE_EVENTS = EnumSet.of(
            WorldEventType.ALLIANCE_FORMED, WorldEventType.TRADE_COMPLETED,
            WorldEventType.CORONATION, WorldEventType.LEGEND_BORN
    );

    private static final Set<WorldEventType> FALL_EVENTS = EnumSet.of(
            WorldEventType.BETRAYAL, WorldEventType.ENTITY_DEATH,
            WorldEventType.FACTION_DISSOLVED, WorldEventType.OUTLAW_DECLARED
    );

    private boolean hasPattern(List<WorldEvent> events, Set<WorldEventType> first, Set<WorldEventType> second) {
        boolean seenFirst = false;
        for (WorldEvent e : events) {
            if (first.contains(e.getType())) seenFirst = true;
            if (seenFirst && second.contains(e.getType())) return true;
        }
        return false;
    }

    private boolean hasRevengeArc(List<WorldEvent> events) {
        boolean betrayed = false;
        for (WorldEvent e : events) {
            if (e.getType() == WorldEventType.BETRAYAL) betrayed = true;
            if (betrayed && e.getType() == WorldEventType.COMBAT_INITIATED) return true;
        }
        return false;
    }

    private boolean hasRedemptionArc(List<WorldEvent> events) {
        boolean sinned = false;
        for (WorldEvent e : events) {
            if (e.getType() == WorldEventType.CRIME_COMMITTED) sinned = true;
            if (sinned && e.getType() == WorldEventType.PEACE_SIGNED) return true;
        }
        return false;
    }

    private boolean hasLegendArc(List<WorldEvent> events) {
        return events.stream().anyMatch(e -> e.getType() == WorldEventType.LEGEND_BORN);
    }

    private List<WorldEvent> extractKeyEvents(List<WorldEvent> events,
                                               Set<WorldEventType> types1, Set<WorldEventType> types2) {
        return events.stream()
                .filter(e -> types1.contains(e.getType()) || types2.contains(e.getType()))
                .toList();
    }

    private List<WorldEvent> extractByTypes(List<WorldEvent> events, Set<WorldEventType> types) {
        return events.stream().filter(e -> types.contains(e.getType())).toList();
    }
}
