package com.loreweaver.event;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents a discrete event that occurs within the simulation world.
 *
 * <p>World events are the fundamental unit of change in LoreWeaver. Every action,
 * state change, and interaction is modeled as a {@code WorldEvent}. Events flow through
 * the {@link EventBus} and are recorded by the Chronicle system for narrative generation.</p>
 *
 * <p><strong>Design Pattern</strong>: This is the message object in the Observer pattern.
 * Events carry all context needed for handlers to react without coupling to the source.</p>
 *
 * <p>Events support causal chaining via {@link #causalEventId}, enabling the Chronicle
 * system to reconstruct "why-chains" — the causal sequence leading to any event.</p>
 *
 * @see EventBus
 * @see WorldEventType
 * @see EventPriority
 */
public class WorldEvent implements Comparable<WorldEvent> {

    private final String eventId;
    private final WorldEventType type;
    private final long tick;
    private final String sourceEntityId;
    private final String targetEntityId;
    private final String regionId;
    private final Map<String, Object> payload;
    private final EventPriority priority;
    private final String causalEventId;
    private final List<String> witnessEntityIds;
    private final String chronicleAnnotation;

    private WorldEvent(Builder builder) {
        this.eventId = builder.eventId;
        this.type = Objects.requireNonNull(builder.type, "WorldEventType must not be null");
        this.tick = builder.tick;
        this.sourceEntityId = builder.sourceEntityId;
        this.targetEntityId = builder.targetEntityId;
        this.regionId = builder.regionId;
        this.payload = builder.payload != null
                ? Collections.unmodifiableMap(builder.payload)
                : Collections.emptyMap();
        this.priority = builder.priority != null ? builder.priority : EventPriority.NORMAL;
        this.causalEventId = builder.causalEventId;
        this.witnessEntityIds = builder.witnessEntityIds != null
                ? Collections.unmodifiableList(builder.witnessEntityIds)
                : Collections.emptyList();
        this.chronicleAnnotation = builder.chronicleAnnotation;
    }

    /**
     * Returns the unique identifier for this event.
     *
     * @return the event ID (UUID format)
     */
    public String getEventId() {
        return eventId;
    }

    /**
     * Returns the type classification of this event.
     *
     * @return the event type
     */
    public WorldEventType getType() {
        return type;
    }

    /**
     * Returns the simulation tick at which this event occurred.
     *
     * @return the tick number
     */
    public long getTick() {
        return tick;
    }

    /**
     * Returns the ID of the entity that caused this event.
     *
     * @return the source entity ID, or null if no specific source
     */
    public String getSourceEntityId() {
        return sourceEntityId;
    }

    /**
     * Returns the ID of the entity targeted by this event.
     *
     * @return the target entity ID, or null if no specific target
     */
    public String getTargetEntityId() {
        return targetEntityId;
    }

    /**
     * Returns the ID of the region where this event occurred.
     *
     * @return the region ID, or null if not region-specific
     */
    public String getRegionId() {
        return regionId;
    }

    /**
     * Returns the payload data associated with this event.
     *
     * @return an unmodifiable map of payload key-value pairs
     */
    public Map<String, Object> getPayload() {
        return payload;
    }

    /**
     * Returns the dispatch priority of this event.
     *
     * @return the event priority
     */
    public EventPriority getPriority() {
        return priority;
    }

    /**
     * Returns the ID of the event that caused this event, forming a causal chain.
     *
     * @return the causal event ID, or null if this is a root cause event
     */
    public String getCausalEventId() {
        return causalEventId;
    }

    /**
     * Returns the IDs of entities that witnessed this event.
     *
     * @return an unmodifiable list of witness entity IDs
     */
    public List<String> getWitnessEntityIds() {
        return witnessEntityIds;
    }

    /**
     * Returns the Chronicle annotation for narrative generation.
     *
     * @return the annotation string, or null if none
     */
    public String getChronicleAnnotation() {
        return chronicleAnnotation;
    }

    /**
     * Compares events by priority for dispatch ordering.
     * Lower priority order values sort first (CRITICAL before BACKGROUND).
     *
     * @param other the other event to compare to
     * @return negative if this event has higher priority, positive if lower
     */
    @Override
    public int compareTo(WorldEvent other) {
        return Integer.compare(this.priority.getOrder(), other.priority.getOrder());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof WorldEvent that)) return false;
        return Objects.equals(eventId, that.eventId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId);
    }

    @Override
    public String toString() {
        return "WorldEvent{" +
                "id='" + eventId + '\'' +
                ", type=" + type +
                ", tick=" + tick +
                ", source='" + sourceEntityId + '\'' +
                ", target='" + targetEntityId + '\'' +
                ", priority=" + priority +
                '}';
    }

    /**
     * Creates a new Builder for constructing WorldEvent instances.
     *
     * @param type the event type (required)
     * @param tick the simulation tick (required)
     * @return a new Builder instance
     */
    public static Builder builder(WorldEventType type, long tick) {
        return new Builder(type, tick);
    }

    /**
     * Builder for constructing {@link WorldEvent} instances.
     *
     * <p>The builder pattern is used here because WorldEvent has many optional fields
     * and should be immutable once constructed.</p>
     */
    public static class Builder {
        private final String eventId;
        private final WorldEventType type;
        private final long tick;
        private String sourceEntityId;
        private String targetEntityId;
        private String regionId;
        private Map<String, Object> payload;
        private EventPriority priority;
        private String causalEventId;
        private List<String> witnessEntityIds;
        private String chronicleAnnotation;

        private Builder(WorldEventType type, long tick) {
            this.eventId = UUID.randomUUID().toString();
            this.type = type;
            this.tick = tick;
        }

        /** Sets the source entity ID. */
        public Builder sourceEntityId(String sourceEntityId) {
            this.sourceEntityId = sourceEntityId;
            return this;
        }

        /** Sets the target entity ID. */
        public Builder targetEntityId(String targetEntityId) {
            this.targetEntityId = targetEntityId;
            return this;
        }

        /** Sets the region ID where the event occurred. */
        public Builder regionId(String regionId) {
            this.regionId = regionId;
            return this;
        }

        /** Sets the event payload data. */
        public Builder payload(Map<String, Object> payload) {
            this.payload = payload;
            return this;
        }

        /** Sets the event dispatch priority. */
        public Builder priority(EventPriority priority) {
            this.priority = priority;
            return this;
        }

        /** Sets the causal event ID for chain tracking. */
        public Builder causalEventId(String causalEventId) {
            this.causalEventId = causalEventId;
            return this;
        }

        /** Sets the list of witness entity IDs. */
        public Builder witnessEntityIds(List<String> witnessEntityIds) {
            this.witnessEntityIds = witnessEntityIds;
            return this;
        }

        /** Sets the Chronicle annotation string. */
        public Builder chronicleAnnotation(String chronicleAnnotation) {
            this.chronicleAnnotation = chronicleAnnotation;
            return this;
        }

        /**
         * Builds and returns an immutable WorldEvent instance.
         *
         * @return the constructed WorldEvent
         */
        public WorldEvent build() {
            return new WorldEvent(this);
        }
    }
}
