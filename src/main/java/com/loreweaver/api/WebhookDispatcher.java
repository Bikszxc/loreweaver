package com.loreweaver.api;

import com.loreweaver.event.EventHandler;
import com.loreweaver.event.EventPriority;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/**
 * Streams Chronicle events to registered external webhook URLs.
 *
 * <p><strong>Design:</strong> Implements {@link EventHandler} to receive events
 * from the {@link com.loreweaver.event.EventBus}. Events matching the configured
 * filter are dispatched asynchronously to all registered webhook URLs with
 * retry logic (3 attempts, exponential backoff). Does not block the simulation loop.</p>
 *
 * <p>Configuration:</p>
 * <ul>
 *   <li>{@code webhookUrl} — the target URL to POST events to</li>
 *   <li>{@code eventTypesFilter} — set of event types to forward (empty = all)</li>
 *   <li>{@code authenticationHeader} — optional auth header value</li>
 * </ul>
 */
public class WebhookDispatcher implements EventHandler {

    private static final Logger LOG = LoggerFactory.getLogger("WEBHOOK");
    private static final int MAX_RETRIES = 3;
    private static final long INITIAL_BACKOFF_MS = 500;

    private final List<WebhookTarget> targets;
    private final ExecutorService dispatchPool;

    /**
     * A webhook target configuration.
     *
     * @param url              the webhook URL
     * @param eventTypeFilter  event types to forward (empty = all)
     * @param authHeader       optional Authorization header value
     */
    public record WebhookTarget(String url, Set<WorldEventType> eventTypeFilter, String authHeader) {}

    /** Constructs a new WebhookDispatcher with an async thread pool. */
    public WebhookDispatcher() {
        this.targets = new CopyOnWriteArrayList<>();
        this.dispatchPool = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "webhook-dispatcher");
            t.setDaemon(true);
            return t;
        });
    }

    /**
     * Registers a webhook target.
     *
     * @param url         the target URL
     * @param filter      event types to forward (empty set = all events)
     * @param authHeader  optional auth header (null if none)
     */
    public void registerWebhook(String url, Set<WorldEventType> filter, String authHeader) {
        targets.add(new WebhookTarget(url, filter != null ? Set.copyOf(filter) : Set.of(), authHeader));
        LOG.info("Webhook registered: {} (filter: {})", url, filter != null ? filter.size() + " types" : "all");
    }

    /** Removes a webhook target by URL. */
    public void unregisterWebhook(String url) {
        targets.removeIf(t -> t.url().equals(url));
    }

    @Override
    public void onEvent(WorldEvent event) {
        for (WebhookTarget target : targets) {
            // Apply filter: if filter is non-empty, only forward matching types
            if (!target.eventTypeFilter().isEmpty() && !target.eventTypeFilter().contains(event.getType())) {
                continue;
            }
            dispatchPool.submit(() -> dispatchWithRetry(target, event));
        }
    }

    @Override
    public Set<WorldEventType> getSubscribedTypes() {
        return Set.of(); // subscribe to ALL types; filtering happens in onEvent()
    }

    @Override
    public EventPriority getHandlerPriority() {
        return EventPriority.BACKGROUND; // never block simulation
    }

    @Override
    public String getHandlerId() {
        return "webhook_dispatcher";
    }

    /**
     * Dispatches an event to a webhook target with retry logic.
     * 3 attempts with exponential backoff (500ms, 1s, 2s).
     */
    private void dispatchWithRetry(WebhookTarget target, WorldEvent event) {
        String jsonPayload = eventToJson(event);
        long backoff = INITIAL_BACKOFF_MS;

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                int statusCode = sendHttpPost(target.url(), jsonPayload, target.authHeader());
                if (statusCode >= 200 && statusCode < 300) {
                    LOG.debug("Webhook delivered: {} -> {} (attempt {})", event.getType(), target.url(), attempt);
                    return;
                }
                LOG.warn("Webhook non-2xx response: {} from {} (attempt {})", statusCode, target.url(), attempt);
            } catch (IOException e) {
                LOG.warn("Webhook delivery failed: {} -> {} (attempt {}, error: {})",
                        event.getType(), target.url(), attempt, e.getMessage());
            }

            if (attempt < MAX_RETRIES) {
                try { Thread.sleep(backoff); } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                }
                backoff *= 2; // exponential backoff
            }
        }
        LOG.error("Webhook delivery exhausted retries: {} -> {}", event.getType(), target.url());
    }

    /**
     * Sends an HTTP POST request with JSON payload.
     */
    private int sendHttpPost(String url, String jsonPayload, String authHeader) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
        try {
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("User-Agent", "LoreWeaver/1.2");

            if (authHeader != null && !authHeader.isEmpty()) {
                conn.setRequestProperty("Authorization", authHeader);
            }

            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonPayload.getBytes(StandardCharsets.UTF_8));
            }

            return conn.getResponseCode();
        } finally {
            conn.disconnect();
        }
    }

    /**
     * Converts a WorldEvent to a JSON string for webhook delivery.
     */
    private String eventToJson(WorldEvent event) {
        StringBuilder sb = new StringBuilder(256);
        sb.append("{\"eventId\":\"").append(event.getEventId()).append("\"");
        sb.append(",\"type\":\"").append(event.getType().name()).append("\"");
        sb.append(",\"tick\":").append(event.getTick());
        if (event.getSourceEntityId() != null) {
            sb.append(",\"sourceEntityId\":\"").append(event.getSourceEntityId()).append("\"");
        }
        if (event.getTargetEntityId() != null) {
            sb.append(",\"targetEntityId\":\"").append(event.getTargetEntityId()).append("\"");
        }
        if (event.getRegionId() != null) {
            sb.append(",\"regionId\":\"").append(event.getRegionId()).append("\"");
        }
        if (event.getChronicleAnnotation() != null) {
            sb.append(",\"annotation\":\"").append(escapeJson(event.getChronicleAnnotation())).append("\"");
        }
        sb.append(",\"priority\":\"").append(event.getPriority().name()).append("\"");
        sb.append("}");
        return sb.toString();
    }

    /** Escapes special characters for JSON string values. */
    private String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    /** Shuts down the dispatch thread pool. */
    public void shutdown() {
        dispatchPool.shutdown();
        try {
            if (!dispatchPool.awaitTermination(5, TimeUnit.SECONDS)) {
                dispatchPool.shutdownNow();
            }
        } catch (InterruptedException e) {
            dispatchPool.shutdownNow();
        }
    }

    /** Returns the number of registered webhook targets. */
    public int getTargetCount() { return targets.size(); }
}
