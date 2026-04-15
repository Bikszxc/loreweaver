package com.loreweaver.world;

import com.loreweaver.event.EventHandler;
import com.loreweaver.event.EventPriority;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Simple economy model tracking global supply/demand, pricing, and trade volume.
 *
 * <p>Prices are determined by the supply-demand ratio. Monopoly detection occurs
 * when a single faction controls more than 60% of a resource's supply.</p>
 */
public class EconomyModel implements EventHandler {

    private final Map<String, Double> globalSupply;
    private final Map<String, Double> globalDemand;
    private final Map<String, Double> basePrices;
    private double globalTradeVolume;
    private double inflationIndex;

    /** Constructs a new EconomyModel with default base prices. */
    public EconomyModel() {
        this.globalSupply = new HashMap<>();
        this.globalDemand = new HashMap<>();
        this.basePrices = new HashMap<>();
        this.globalTradeVolume = 0;
        this.inflationIndex = 1.0;

        // Default resource base prices
        basePrices.put("food", 1.0);
        basePrices.put("wood", 2.0);
        basePrices.put("stone", 3.0);
        basePrices.put("iron", 5.0);
        basePrices.put("gold", 10.0);
        basePrices.put("herbs", 4.0);
        basePrices.put("gems", 15.0);
    }

    /**
     * Computes the current price of a resource based on supply/demand.
     *
     * @param resourceType the resource to price
     * @return the computed price
     */
    public double getPrice(String resourceType) {
        double base = basePrices.getOrDefault(resourceType, 5.0);
        double supply = globalSupply.getOrDefault(resourceType, 1.0);
        double demand = globalDemand.getOrDefault(resourceType, 1.0);
        double ratio = demand / Math.max(supply, 0.01);
        return base * ratio * inflationIndex;
    }

    /** Returns all current prices. */
    public Map<String, Double> getAllPrices() {
        Map<String, Double> prices = new HashMap<>();
        for (String resource : basePrices.keySet()) {
            prices.put(resource, getPrice(resource));
        }
        return prices;
    }

    /** Updates global supply for a resource. */
    public void updateSupply(String resourceType, double amount) {
        globalSupply.merge(resourceType, amount, Double::sum);
    }

    /** Updates global demand for a resource. */
    public void updateDemand(String resourceType, double amount) {
        globalDemand.merge(resourceType, amount, Double::sum);
    }

    /** Records a trade transaction and adjusts supply/demand. */
    public void recordTrade(String resourceType, double quantity, double price) {
        globalTradeVolume += quantity * price;
        globalSupply.merge(resourceType, -quantity * 0.1, Double::sum);
        globalDemand.merge(resourceType, -quantity * 0.1, Double::sum);
    }

    /**
     * Detects if any faction has a monopoly on a resource.
     *
     * @param factionSupply map of factionId → supply amount
     * @param totalSupply   the total global supply
     * @return the monopolist faction ID, or empty
     */
    public Optional<String> detectMonopoly(Map<String, Double> factionSupply, double totalSupply) {
        for (var entry : factionSupply.entrySet()) {
            if (entry.getValue() / totalSupply > 0.6) {
                return Optional.of(entry.getKey());
            }
        }
        return Optional.empty();
    }

    /** Called each tick to adjust inflation. */
    public void tickEconomy() {
        if (globalTradeVolume > 1000) {
            inflationIndex = Math.min(3.0, inflationIndex + 0.001);
        } else if (globalTradeVolume < 100) {
            inflationIndex = Math.max(0.5, inflationIndex - 0.001);
        }
    }

    /**
     * Creates an immutable economy snapshot for WorldStateView.
     */
    public com.loreweaver.core.WorldStateView.EconomySnapshot toSnapshot() {
        return new com.loreweaver.core.WorldStateView.EconomySnapshot(
                getAllPrices(),
                Map.copyOf(globalSupply),
                Map.copyOf(globalDemand),
                globalTradeVolume,
                inflationIndex
        );
    }

    // --- Getters ---
    public double getGlobalTradeVolume() { return globalTradeVolume; }
    public double getInflationIndex() { return inflationIndex; }
    public Map<String, Double> getGlobalSupply() { return Map.copyOf(globalSupply); }
    public Map<String, Double> getGlobalDemand() { return Map.copyOf(globalDemand); }

    // --- EventHandler Implementation ---

    @Override
    public String getHandlerId() { return "economy-model"; }

    @Override
    public Set<WorldEventType> getSubscribedTypes() {
        return Set.of(WorldEventType.TRADE_COMPLETED);
    }

    @Override
    public EventPriority getHandlerPriority() {
        return EventPriority.HIGH;
    }

    @Override
    public void onEvent(WorldEvent event) {
        if (event.getType() == WorldEventType.TRADE_COMPLETED) {
            Map<String, Object> payload = event.getPayload();
            if (payload != null && payload.containsKey("resource")) {
                String res = (String) payload.get("resource");
                double qty = ((Number) payload.getOrDefault("quantity", 1.0)).doubleValue();
                double prc = ((Number) payload.getOrDefault("price", 0.0)).doubleValue();
                recordTrade(res, qty, prc);
            }
        }
    }
}
