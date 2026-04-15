package com.loreweaver.event;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for EventBus publish/subscribe/dispatch mechanics.
 */
class EventBusTest {

    private EventBus eventBus;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
    }

    @Test
    void subscribe_handlerReceivesMatchingEvents() {
        AtomicInteger count = new AtomicInteger(0);

        eventBus.subscribe(new EventHandler() {
            @Override public void onEvent(WorldEvent event) { count.incrementAndGet(); }
            @Override public Set<WorldEventType> getSubscribedTypes() {
                return Set.of(WorldEventType.COMBAT_INITIATED);
            }
            @Override public EventPriority getHandlerPriority() { return EventPriority.NORMAL; }
            @Override public String getHandlerId() { return "test-combat"; }
        });

        WorldEvent combatEvent = WorldEvent.builder(WorldEventType.COMBAT_INITIATED, 1)
                .regionId("test_region").build();
        eventBus.publish(combatEvent);
        eventBus.dispatchBatch(eventBus.drainCurrentBatch());

        assertEquals(1, count.get(), "Handler should receive one combat event");
    }

    @Test
    void subscribe_handlerIgnoresNonMatchingEvents() {
        AtomicInteger count = new AtomicInteger(0);

        eventBus.subscribe(new EventHandler() {
            @Override public void onEvent(WorldEvent event) { count.incrementAndGet(); }
            @Override public Set<WorldEventType> getSubscribedTypes() {
                return Set.of(WorldEventType.TRADE_COMPLETED);
            }
            @Override public EventPriority getHandlerPriority() { return EventPriority.NORMAL; }
            @Override public String getHandlerId() { return "test-trade"; }
        });

        WorldEvent combatEvent = WorldEvent.builder(WorldEventType.COMBAT_INITIATED, 1)
                .regionId("test_region").build();
        eventBus.publish(combatEvent);
        eventBus.dispatchBatch(eventBus.drainCurrentBatch());

        assertEquals(0, count.get(), "Trade handler should not receive combat events");
    }

    @Test
    void subscribe_emptyFilterReceivesNoEvents() {
        AtomicInteger count = new AtomicInteger(0);

        eventBus.subscribe(new EventHandler() {
            @Override public void onEvent(WorldEvent event) { count.incrementAndGet(); }
            @Override public Set<WorldEventType> getSubscribedTypes() { return Set.of(); }
            @Override public EventPriority getHandlerPriority() { return EventPriority.BACKGROUND; }
            @Override public String getHandlerId() { return "test-all"; }
        });

        eventBus.publish(WorldEvent.builder(WorldEventType.COMBAT_INITIATED, 1).build());
        eventBus.publish(WorldEvent.builder(WorldEventType.TRADE_COMPLETED, 2).build());
        eventBus.dispatchBatch(eventBus.drainCurrentBatch());

        assertEquals(0, count.get(), "Handler with empty filter should receive no events");
    }

    @Test
    void worldEvent_hasUniqueId() {
        WorldEvent e1 = WorldEvent.builder(WorldEventType.COMBAT_INITIATED, 1).build();
        WorldEvent e2 = WorldEvent.builder(WorldEventType.COMBAT_INITIATED, 1).build();
        assertNotEquals(e1.getEventId(), e2.getEventId(), "Each event should have a unique ID");
    }

    @Test
    void worldEvent_builderSetsAllFields() {
        WorldEvent event = WorldEvent.builder(WorldEventType.ALLIANCE_FORMED, 42)
                .regionId("north")
                .sourceEntityId("entity_1")
                .targetEntityId("entity_2")
                .priority(EventPriority.HIGH)
                .chronicleAnnotation("An important alliance was formed")
                .payload(Map.of("key", "value"))
                .build();

        assertEquals(WorldEventType.ALLIANCE_FORMED, event.getType());
        assertEquals(42, event.getTick());
        assertEquals("north", event.getRegionId());
        assertEquals("entity_1", event.getSourceEntityId());
        assertEquals("entity_2", event.getTargetEntityId());
        assertEquals(EventPriority.HIGH, event.getPriority());
        assertEquals("An important alliance was formed", event.getChronicleAnnotation());
        assertEquals("value", event.getPayload().get("key"));
    }
}
