package com.loreweaver.event;

/**
 * Priority levels for world events, determining dispatch order and handling method.
 *
 * <p>During the write phase of each tick, events are sorted and dispatched according to
 * their priority level:</p>
 * <ul>
 *   <li>{@link #CRITICAL} — Dispatched synchronously in order. Must complete before next event.</li>
 *   <li>{@link #HIGH} — Dispatched via CompletableFuture chains.</li>
 *   <li>{@link #NORMAL} — Dispatched via CompletableFuture chains alongside HIGH.</li>
 *   <li>{@link #BACKGROUND} — Dispatched asynchronously to a separate low-priority thread pool.</li>
 * </ul>
 *
 * @see EventBus#dispatchBatch(java.util.List)
 */
public enum EventPriority {

    /** Synchronous, blocking dispatch. World-altering events that must resolve immediately. */
    CRITICAL(0),

    /** High-priority async dispatch. Important events that affect multiple entities. */
    HIGH(1),

    /** Normal-priority async dispatch. Standard simulation events. */
    NORMAL(2),

    /** Low-priority async dispatch on separate thread pool. Logging, analytics, background tasks. */
    BACKGROUND(3);

    private final int order;

    EventPriority(int order) {
        this.order = order;
    }

    /**
     * Returns the numeric sort order. Lower values indicate higher priority.
     *
     * @return the sort order value
     */
    public int getOrder() {
        return order;
    }
}
