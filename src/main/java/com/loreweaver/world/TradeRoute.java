package com.loreweaver.world;

import java.util.Map;

/**
 * Represents a trade route between two settlements.
 *
 * @param routeId            unique route identifier
 * @param settlementIdA      first settlement
 * @param settlementIdB      second settlement
 * @param resourceExchange   resources traded (type → volume per tick)
 * @param active             whether the route is currently operational
 * @param securityRating     how safe the route is (0.0–1.0, affects loss)
 */
public record TradeRoute(
        String routeId,
        String settlementIdA,
        String settlementIdB,
        Map<String, Double> resourceExchange,
        boolean active,
        double securityRating
) {
    /**
     * Creates a new active trade route with default security.
     */
    public static TradeRoute create(String routeId, String settlementA,
                                     String settlementB, Map<String, Double> exchange) {
        return new TradeRoute(routeId, settlementA, settlementB, exchange, true, 0.8);
    }
}
