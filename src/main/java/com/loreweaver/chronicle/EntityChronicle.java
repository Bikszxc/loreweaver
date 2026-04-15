package com.loreweaver.chronicle;

import com.loreweaver.event.WorldEvent;

import java.util.List;

/**
 * Represents a per-entity story chronicle.
 */
public class EntityChronicle {

    private final String entityId;
    private final List<WorldEvent> events;

    public EntityChronicle(String entityId, List<WorldEvent> events) {
        this.entityId = entityId;
        this.events = List.copyOf(events);
    }

    /** Generates a narrative summary for this entity. */
    public String generateNarrative() {
        if (events.isEmpty()) return entityId + " lived an unremarkable life.";

        StringBuilder sb = new StringBuilder();
        sb.append("The Chronicle of ").append(entityId).append(":\n");
        for (WorldEvent event : events) {
            if (event.getChronicleAnnotation() != null) {
                sb.append("  [Tick ").append(event.getTick()).append("] ")
                  .append(event.getChronicleAnnotation()).append("\n");
            } else {
                sb.append("  [Tick ").append(event.getTick()).append("] ")
                  .append(event.getType()).append("\n");
            }
        }
        return sb.toString();
    }

    // --- Getters ---
    public String getEntityId() { return entityId; }
    public List<WorldEvent> getEvents() { return events; }
    public int getEventCount() { return events.size(); }
}
