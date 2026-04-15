package com.loreweaver.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.loreweaver.analytics.WorldAnalyticsDashboard;
import com.loreweaver.chronicle.ChronicleAggregator;
import com.loreweaver.core.SimulationEngine;
import com.loreweaver.core.WorldContext;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;
import com.loreweaver.event.EventPriority;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Lightweight HTTP API server for the simulation engine.
 *
 * <p>Endpoints:</p>
 * <ul>
 *   <li>GET /api/status — simulation status</li>
 *   <li>GET /api/metrics — analytics dashboard</li>
 *   <li>GET /api/chronicle — full chronicle context</li>
 *   <li>GET /api/entities — all entities</li>
 *   <li>GET /api/entity/{id} — single entity</li>
 *   <li>GET /api/world-state — current world state</li>
 *   <li>POST /api/inject-event — inject an external event</li>
 *   <li>POST /api/start — start simulation</li>
 *   <li>POST /api/stop — stop simulation</li>
 *   <li>GET /api/economy — economy snapshot</li>
 * </ul>
 */
public class SimulationAPI {

    private static final Logger LOG = LoggerFactory.getLogger("API");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private HttpServer server;
    private final SimulationEngine engine;
    private final WorldContext context;
    private final ChronicleAggregator chronicle;
    private final WorldAnalyticsDashboard analytics;

    public SimulationAPI(SimulationEngine engine, WorldContext context,
                          ChronicleAggregator chronicle, WorldAnalyticsDashboard analytics) {
        this.engine = engine;
        this.context = context;
        this.chronicle = chronicle;
        this.analytics = analytics;
    }

    /**
     * Starts the API server on the given port.
     */
    public void start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/api/status", this::handleStatus);
        server.createContext("/api/metrics", this::handleMetrics);
        server.createContext("/api/chronicle", this::handleChronicle);
        server.createContext("/api/entities", this::handleEntities);
        server.createContext("/api/world-state", this::handleWorldState);
        server.createContext("/api/inject-event", this::handleInjectEvent);
        server.createContext("/api/economy", this::handleEconomy);
        server.createContext("/api/advance", this::handleAdvance);

        server.setExecutor(null);
        server.start();
        LOG.info("SimulationAPI started on port {}", port);
    }

    /** Stops the API server. */
    public void stop() {
        if (server != null) {
            server.stop(0);
            LOG.info("SimulationAPI stopped");
        }
    }

    // --- Handlers ---

    private void handleStatus(HttpExchange exchange) throws IOException {
        respond(exchange, Map.of(
                "running", engine.isRunning(),
                "currentTick", context.getCurrentTick(),
                "worldState", context.getCurrentWorldStateName(),
                "entityCount", context.getAllEntities().size(),
                "totalEvents", chronicle.getTotalEvents()
        ));
    }

    private void handleMetrics(HttpExchange exchange) throws IOException {
        respond(exchange, analytics.computeMetrics());
    }

    private void handleChronicle(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getQuery();
        long from = context.getCurrentTick() - 100;
        long to = context.getCurrentTick();

        if (query != null && query.contains("from=")) {
            try {
                String fromStr = query.replaceAll(".*from=(\\d+).*", "$1");
                from = Long.parseLong(fromStr);
            } catch (Exception ignored) {}
        }
        if (query != null && query.contains("to=")) {
            try {
                String toStr = query.replaceAll(".*to=(\\d+).*", "$1");
                to = Long.parseLong(toStr);
            } catch (Exception ignored) {}
        }

        // Default to a sane minimum of 0
        from = Math.max(0, from);
        
        respond(exchange, Map.of("chronicle", chronicle.generateContextString(from, to, 8000)));
    }

    private void handleEntities(HttpExchange exchange) throws IOException {
        respond(exchange, Map.of("entities", context.getAllEntities()));
    }

    private void handleWorldState(HttpExchange exchange) throws IOException {
        respond(exchange, Map.of(
                "state", context.getCurrentWorldStateName(),
                "globalMetrics", context.getGlobalMetrics(),
                "calendar", context.getCalendar()
        ));
    }

    private void handleEconomy(HttpExchange exchange) throws IOException {
        respond(exchange, Map.of("economy", context.getEconomySnapshot()));
    }

    private void handleInjectEvent(HttpExchange exchange) throws IOException {
        if (!"POST".equals(exchange.getRequestMethod())) {
            respond(exchange, Map.of("error", "POST required"), 405);
            return;
        }
        try {
            WorldEvent event = WorldEvent.builder(WorldEventType.EXTERNAL_EVENT_INJECTED, context.getCurrentTick())
                    .priority(EventPriority.HIGH)
                    .chronicleAnnotation("External event injected via API")
                    .build();
            engine.injectEvent(event);
            respond(exchange, Map.of("status", "event_injected"));
        } catch (Exception e) {
            respond(exchange, Map.of("error", e.getMessage()), 500);
        }
    }

    private void handleAdvance(HttpExchange exchange) throws IOException {
        if ("POST".equals(exchange.getRequestMethod())) {
            try {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                int ticks = 50; // default
                if (body.contains("\"ticks\"")) {
                    String val = body.replaceAll(".*\"ticks\"\\s*:\\s*(\\d+).*", "$1");
                    try { ticks = Integer.parseInt(val); } catch (NumberFormatException ignored) {}
                }
                ticks = Math.min(ticks, 1000); // cap at 1000

                long tickBefore = context.getCurrentTick();
                engine.advanceTicks(ticks);
                long tickAfter = context.getCurrentTick();

                respond(exchange, Map.of(
                        "status", "advanced",
                        "tickBefore", tickBefore,
                        "tickAfter", tickAfter,
                        "ticksAdvanced", tickAfter - tickBefore,
                        "worldState", context.getCurrentWorldStateName(),
                        "entityCount", context.getAllEntities().size()
                ));
            } catch (Exception e) {
                respond(exchange, Map.of("error", e.getMessage()), 500);
            }
        } else if (!"OPTIONS".equals(exchange.getRequestMethod())) {
            respond(exchange, Map.of("error", "POST required"), 405);
        } else {
            respond(exchange, Map.of(), 204);
        }
    }

    private void respond(HttpExchange exchange, Object data) throws IOException {
        respond(exchange, data, 200);
    }

    private void respond(HttpExchange exchange, Object data, int statusCode) throws IOException {
        String json = GSON.toJson(data);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");

        // Handle CORS preflight
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
