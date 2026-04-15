package com.loreweaver.event;

import java.util.Set;

/**
 * Interface for handling world events dispatched by the {@link EventBus}.
 *
 * <p><strong>Design Pattern</strong>: Observer pattern — this is the Observer interface.
 * Implementations subscribe to specific {@link WorldEventType}s and react when events
 * of those types are dispatched during the tick resolution phase.</p>
 *
 * <p><strong>CRITICAL RULE</strong>: Implementations MUST NOT call {@link EventBus#publish(WorldEvent)}
 * directly from within {@link #onEvent(WorldEvent)}. This would cause infinite event cascades.
 * Instead, use {@link EventBus#publishNextTick(WorldEvent)} to schedule follow-up events
 * for the next tick's batch. This rule is enforced at runtime via a ThreadLocal dispatch guard.</p>
 *
 * @see EventBus
 * @see WorldEvent
 */
public interface EventHandler {

    /**
     * Called when a subscribed event is dispatched.
     *
     * <p>The handler should process the event and optionally generate new events
     * using {@link EventBus#publishNextTick(WorldEvent)}. Direct calls to
     * {@link EventBus#publish(WorldEvent)} from within this method will throw
     * {@link IllegalStateException}.</p>
     *
     * @param event the world event to handle
     */
    void onEvent(WorldEvent event);

    /**
     * Returns the set of event types this handler wants to receive.
     *
     * @return the subscribed event types
     */
    Set<WorldEventType> getSubscribedTypes();

    /**
     * Returns the priority of this handler, determining its position in the dispatch order
     * among handlers subscribed to the same event type.
     *
     * @return the handler's priority level
     */
    EventPriority getHandlerPriority();

    /**
     * Returns a unique identifier for this handler, used for subscription management and logging.
     *
     * @return the handler ID
     */
    String getHandlerId();
}
