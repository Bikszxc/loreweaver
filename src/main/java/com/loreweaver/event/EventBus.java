package com.loreweaver.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Thread-safe publish-subscribe event hub for the LoreWeaver simulation.
 *
 * <p><strong>Design Pattern</strong>: Observer pattern — this is the Subject/Mediator.
 * The EventBus decouples event producers (entities, world systems) from event consumers
 * (handlers, chronicle, analytics) by acting as a central dispatch hub. This was chosen
 * over direct handler references because the simulation has many-to-many event relationships
 * and handlers must be dynamically subscribable.</p>
 *
 * <h3>Dispatch Rules</h3>
 * <ul>
 *   <li>{@link EventPriority#CRITICAL} events are dispatched synchronously in priority order</li>
 *   <li>{@link EventPriority#HIGH} and {@link EventPriority#NORMAL} events are dispatched via
 *       CompletableFuture chains</li>
 *   <li>{@link EventPriority#BACKGROUND} events are dispatched to a separate async thread pool</li>
 * </ul>
 *
 * <h3>Cascade Prevention</h3>
 * <p>A {@link ThreadLocal} dispatch guard flag prevents handlers from calling {@link #publish(WorldEvent)}
 * during event dispatch, which would cause infinite cascading. Handlers MUST use
 * {@link #publishNextTick(WorldEvent)} instead to schedule follow-up events for the next tick.</p>
 *
 * @see EventHandler
 * @see WorldEvent
 */
public class EventBus {

    private static final Logger EVENTS_LOG = LoggerFactory.getLogger("EVENTS");
    private static final Logger PERF_LOG = LoggerFactory.getLogger("PERFORMANCE");

    /**
     * ThreadLocal guard that prevents publish() calls during event dispatch.
     * Set to true during handler execution; any publish() call while true throws IllegalStateException.
     */
    private static final ThreadLocal<Boolean> dispatchGuard = ThreadLocal.withInitial(() -> false);

    private final ConcurrentHashMap<WorldEventType, CopyOnWriteArrayList<EventHandler>> handlers;
    private final ExecutorService asyncDispatchPool;
    private final ConcurrentLinkedQueue<WorldEvent> nextTickQueue;
    private final List<WorldEvent> currentTickBatch;
    private final Object batchLock;

    /**
     * Constructs a new EventBus with the specified number of async dispatch threads.
     *
     * @param asyncPoolSize the number of threads for background event dispatch
     */
    public EventBus(int asyncPoolSize) {
        this.handlers = new ConcurrentHashMap<>();
        this.asyncDispatchPool = Executors.newFixedThreadPool(
                asyncPoolSize,
                r -> {
                    Thread t = new Thread(r, "EventBus-Async");
                    t.setDaemon(true);
                    return t;
                }
        );
        this.nextTickQueue = new ConcurrentLinkedQueue<>();
        this.currentTickBatch = Collections.synchronizedList(new ArrayList<>());
        this.batchLock = new Object();
    }

    /**
     * Constructs a new EventBus with a default async pool of 2 threads.
     */
    public EventBus() {
        this(2);
    }

    /**
     * Subscribes a handler to specific event types.
     *
     * <p>The handler will receive events matching any of the types returned by
     * {@link EventHandler#getSubscribedTypes()}.</p>
     *
     * @param handler the event handler to subscribe
     * @throws NullPointerException if handler is null
     */
    public void subscribe(EventHandler handler) {
        Objects.requireNonNull(handler, "EventHandler must not be null");
        Set<WorldEventType> types = handler.getSubscribedTypes();
        if (types == null || types.isEmpty()) {
            EVENTS_LOG.warn("Handler '{}' subscribes to no event types", handler.getHandlerId());
            return;
        }
        for (WorldEventType type : types) {
            handlers.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).addIfAbsent(handler);
            EVENTS_LOG.debug("Handler '{}' subscribed to {}", handler.getHandlerId(), type);
        }
    }

    /**
     * Subscribes a handler to a single specific event type.
     *
     * @param type    the event type to subscribe to
     * @param handler the handler to subscribe
     */
    public void subscribe(WorldEventType type, EventHandler handler) {
        Objects.requireNonNull(type, "WorldEventType must not be null");
        Objects.requireNonNull(handler, "EventHandler must not be null");
        handlers.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(handler);
        EVENTS_LOG.debug("Handler '{}' subscribed to {}", handler.getHandlerId(), type);
    }

    /**
     * Unsubscribes a handler from a specific event type.
     *
     * @param type    the event type to unsubscribe from
     * @param handler the handler to remove
     */
    public void unsubscribe(WorldEventType type, EventHandler handler) {
        CopyOnWriteArrayList<EventHandler> typeHandlers = handlers.get(type);
        if (typeHandlers != null) {
            typeHandlers.remove(handler);
            EVENTS_LOG.debug("Handler '{}' unsubscribed from {}", handler.getHandlerId(), type);
        }
    }

    /**
     * Unsubscribes a handler from all event types.
     *
     * @param handler the handler to remove completely
     */
    public void unsubscribeAll(EventHandler handler) {
        handlers.values().forEach(list -> list.remove(handler));
        EVENTS_LOG.debug("Handler '{}' unsubscribed from all types", handler.getHandlerId());
    }

    /**
     * Publishes an event to the current tick batch.
     *
     * <p><strong>CRITICAL</strong>: This method MUST NOT be called from within an
     * {@link EventHandler#onEvent(WorldEvent)} callback. Doing so would cause infinite
     * event cascading. The dispatch guard will throw {@link IllegalStateException} if
     * this rule is violated. Use {@link #publishNextTick(WorldEvent)} instead.</p>
     *
     * @param event the event to publish
     * @throws IllegalStateException if called during event dispatch (cascade prevention)
     */
    public void publish(WorldEvent event) {
        if (Boolean.TRUE.equals(dispatchGuard.get())) {
            throw new IllegalStateException(
                    "Cannot call publish() during event dispatch. Use publishNextTick() instead. " +
                    "Event: " + event.getType() + " from handler on thread " + Thread.currentThread().getName()
            );
        }
        Objects.requireNonNull(event, "WorldEvent must not be null");
        synchronized (batchLock) {
            currentTickBatch.add(event);
        }
        EVENTS_LOG.debug("Event published to batch: {} [priority={}]", event.getType(), event.getPriority());
    }

    /**
     * Schedules an event for the next tick's batch. Safe to call from within event handlers.
     *
     * <p>This is the ONLY way handlers should generate follow-up events during dispatch.</p>
     *
     * @param event the event to schedule for next tick
     */
    public void publishNextTick(WorldEvent event) {
        Objects.requireNonNull(event, "WorldEvent must not be null");
        nextTickQueue.add(event);
        EVENTS_LOG.debug("Event scheduled for next tick: {}", event.getType());
    }

    /**
     * Drains the current tick batch and dispatches all events to subscribed handlers.
     *
     * <p>Dispatch order is determined by {@link EventPriority}:</p>
     * <ol>
     *   <li>CRITICAL — dispatched synchronously, one at a time, in order</li>
     *   <li>HIGH + NORMAL — dispatched via CompletableFuture chains</li>
     *   <li>BACKGROUND — dispatched to the async thread pool</li>
     * </ol>
     *
     * @param events the events to dispatch (typically the resolved events for this tick)
     */
    public void dispatchBatch(List<WorldEvent> events) {
        if (events == null || events.isEmpty()) {
            return;
        }

        long startTime = System.nanoTime();

        // Sort by priority (CRITICAL first)
        List<WorldEvent> sorted = new ArrayList<>(events);
        sorted.sort(Comparator.comparingInt(e -> e.getPriority().getOrder()));

        List<WorldEvent> criticalEvents = new ArrayList<>();
        List<WorldEvent> asyncEvents = new ArrayList<>();
        List<WorldEvent> backgroundEvents = new ArrayList<>();

        for (WorldEvent event : sorted) {
            switch (event.getPriority()) {
                case CRITICAL -> criticalEvents.add(event);
                case HIGH, NORMAL -> asyncEvents.add(event);
                case BACKGROUND -> backgroundEvents.add(event);
            }
        }

        // Phase 1: Dispatch CRITICAL events synchronously
        for (WorldEvent event : criticalEvents) {
            dispatchSingle(event);
        }

        // Phase 2: Dispatch HIGH + NORMAL via CompletableFuture chain
        if (!asyncEvents.isEmpty()) {
            List<CompletableFuture<Void>> futures = asyncEvents.stream()
                    .map(event -> CompletableFuture.runAsync(
                            () -> dispatchSingle(event),
                            asyncDispatchPool
                    ))
                    .toList();

            // Wait for all HIGH/NORMAL to complete
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        }

        // Phase 3: Dispatch BACKGROUND to async pool (fire-and-forget)
        for (WorldEvent event : backgroundEvents) {
            asyncDispatchPool.submit(() -> dispatchSingle(event));
        }

        long elapsed = System.nanoTime() - startTime;
        PERF_LOG.info("Dispatched {} events in {}ms (CRIT={}, ASYNC={}, BG={})",
                sorted.size(), elapsed / 1_000_000.0,
                criticalEvents.size(), asyncEvents.size(), backgroundEvents.size());
    }

    /**
     * Dispatches a single event to all subscribed handlers, with the cascade guard active.
     *
     * @param event the event to dispatch
     */
    private void dispatchSingle(WorldEvent event) {
        CopyOnWriteArrayList<EventHandler> typeHandlers = handlers.get(event.getType());
        if (typeHandlers == null || typeHandlers.isEmpty()) {
            return;
        }

        // Sort handlers by priority
        List<EventHandler> sortedHandlers = new ArrayList<>(typeHandlers);
        sortedHandlers.sort(Comparator.comparingInt(h -> h.getHandlerPriority().getOrder()));

        for (EventHandler handler : sortedHandlers) {
            try {
                // Activate cascade guard
                dispatchGuard.set(true);
                handler.onEvent(event);
            } catch (IllegalStateException e) {
                // Re-throw cascade violations
                throw e;
            } catch (Exception e) {
                EVENTS_LOG.error("Handler '{}' threw exception processing event {}: {}",
                        handler.getHandlerId(), event.getType(), e.getMessage(), e);
            } finally {
                dispatchGuard.set(false);
            }
        }
    }

    /**
     * Drains and returns all events in the current tick batch, clearing it for the next tick.
     *
     * @return a list of all events in the current tick batch
     */
    public List<WorldEvent> drainCurrentBatch() {
        synchronized (batchLock) {
            List<WorldEvent> drained = new ArrayList<>(currentTickBatch);
            currentTickBatch.clear();
            return drained;
        }
    }

    /**
     * Drains and returns all events queued for the next tick, moving them into the current batch.
     *
     * <p>Called at the start of each tick to promote next-tick events into the active batch.</p>
     *
     * @return a list of events that were queued for this tick
     */
    public List<WorldEvent> drainNextTickQueue() {
        List<WorldEvent> drained = new ArrayList<>();
        WorldEvent event;
        while ((event = nextTickQueue.poll()) != null) {
            drained.add(event);
        }
        return drained;
    }

    /**
     * Returns the number of handlers subscribed to a specific event type.
     *
     * @param type the event type to query
     * @return the number of subscribed handlers
     */
    public int getHandlerCount(WorldEventType type) {
        CopyOnWriteArrayList<EventHandler> typeHandlers = handlers.get(type);
        return typeHandlers != null ? typeHandlers.size() : 0;
    }

    /**
     * Returns the total number of events in the current tick batch.
     *
     * @return the current batch size
     */
    public int getCurrentBatchSize() {
        synchronized (batchLock) {
            return currentTickBatch.size();
        }
    }

    /**
     * Returns the number of events queued for the next tick.
     *
     * @return the next tick queue size
     */
    public int getNextTickQueueSize() {
        return nextTickQueue.size();
    }

    /**
     * Shuts down the async dispatch thread pool gracefully.
     */
    public void shutdown() {
        asyncDispatchPool.shutdown();
        EVENTS_LOG.info("EventBus shutdown initiated");
    }
}
