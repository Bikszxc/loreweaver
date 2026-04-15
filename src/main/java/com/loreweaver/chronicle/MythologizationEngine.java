package com.loreweaver.chronicle;

import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;

import java.util.ArrayList;
import java.util.List;

/**
 * Transforms events and narrative arcs into myths, legends, prophecies, and religions.
 *
 * <p>Detects when events achieve mythological significance and generates
 * cultural artifacts — legends born, prophecies issued, religions founded.</p>
 */
public class MythologizationEngine {

    /** A generated myth or legend. */
    public record Myth(String title, String narrative, String entityId,
                        MythType type, long originTick) {}

    public enum MythType { LEGEND, PROPHECY, RELIGION, ORAL_TRADITION, CAUTIONARY_TALE }

    private final List<Myth> myths;
    private int legendThreshold;

    /** Constructs a new MythologizationEngine. */
    public MythologizationEngine() {
        this.myths = new ArrayList<>();
        this.legendThreshold = 5; // minimum impactful events for legend
    }

    /**
     * Processes an entity chronicle and generates myths if applicable.
     *
     * @param entityId the entity ID
     * @param events   the entity's events
     * @param arcs     detected narrative arcs
     * @return newly generated myths
     */
    public List<Myth> processForMyths(String entityId, List<WorldEvent> events,
                                       List<NarrativeArc.DetectedArc> arcs) {
        List<Myth> generated = new ArrayList<>();

        // Check for legend status
        long impactfulEvents = events.stream()
                .filter(e -> e.getPriority().getOrder() <= 2)
                .count();

        if (impactfulEvents >= legendThreshold) {
            Myth legend = new Myth(
                    "The Legend of " + entityId,
                    "Through " + impactfulEvents + " great deeds, " + entityId +
                            " passed into the legends of the realm.",
                    entityId, MythType.LEGEND,
                    events.isEmpty() ? 0 : events.get(events.size() - 1).getTick()
            );
            generated.add(legend);
            myths.add(legend);
        }

        // Check for prophecy fulfillment
        boolean hasProphecy = events.stream()
                .anyMatch(e -> e.getType() == WorldEventType.PROPHECY_FULFILLED);
        if (hasProphecy) {
            Myth prophecy = new Myth(
                    "The Fulfilled Prophecy of " + entityId,
                    entityId + " fulfilled the ancient prophecy, altering the fate of the world.",
                    entityId, MythType.PROPHECY,
                    events.get(events.size() - 1).getTick()
            );
            generated.add(prophecy);
            myths.add(prophecy);
        }

        // Check for religion founding
        boolean hasReligion = events.stream()
                .anyMatch(e -> e.getType() == WorldEventType.RELIGION_FOUNDED);
        if (hasReligion) {
            Myth religion = new Myth(
                    "The Faith of " + entityId,
                    entityId + " founded a new religion that spread across the land.",
                    entityId, MythType.RELIGION,
                    events.get(events.size() - 1).getTick()
            );
            generated.add(religion);
            myths.add(religion);
        }

        // Cautionary tales from tragic arcs
        for (NarrativeArc.DetectedArc arc : arcs) {
            if (arc.type() == NarrativeArc.ArcType.RISE_AND_FALL
                    || arc.type() == NarrativeArc.ArcType.TRAGEDY) {
                Myth tale = new Myth(
                        "The Cautionary Tale of " + entityId,
                        arc.narrativeSummary() + " — a warning to future generations.",
                        entityId, MythType.CAUTIONARY_TALE,
                        arc.keyEvents().isEmpty() ? 0 : arc.keyEvents().get(arc.keyEvents().size() - 1).getTick()
                );
                generated.add(tale);
                myths.add(tale);
            }
        }

        return generated;
    }

    // --- Getters ---
    public List<Myth> getAllMyths() { return List.copyOf(myths); }
    public void setLegendThreshold(int t) { this.legendThreshold = t; }
}
