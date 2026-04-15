package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;
import com.loreweaver.entity.EntityView;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Maximizes personal resource accumulation through trade and harvesting.
 *
 * <p>The merchant prioritizes trade actions when profitable markets exist,
 * falls back to harvesting, and avoids combat unless cornered.</p>
 */
public class GreedyMerchantStrategy extends AbstractStrategy {

    public GreedyMerchantStrategy() {
        super("greedy_merchant", 5);
    }

    @Override
    public List<StrategyAction> decideActions(Entity self, WorldStateView world) {
        List<StrategyAction> actions = new ArrayList<>();
        double greedFactor = getParam("greedFactor", 1.5);
        String region = self.getRegionId();

        // Priority 1: Trade with nearby merchants
        List<EntityView> nearbyEntities = world.getEntitiesInRegion(region);
        Optional<EntityView> tradePartner = nearbyEntities.stream()
                .filter(e -> !e.id().equals(self.getId()))
                .filter(e -> "MERCHANT".equals(e.strategyId()) || e.personalMetrics().getOrDefault("wealth", 0.0) > 30)
                .findFirst();

        if (tradePartner.isPresent()) {
            actions.add(StrategyAction.simple(
                    ActionType.TRADE, tradePartner.get().id(),
                    computeWeightFull(self, "trade", 0.8 * greedFactor, ActionType.TRADE, world),
                    "Seeking profit from trade with " + tradePartner.get().name()
            ));
        }

        // Priority 2: Harvest resources
        actions.add(StrategyAction.toRegion(
                ActionType.HARVEST, region,
                computeWeightFull(self, "trade", 0.6 * greedFactor, ActionType.HARVEST, world),
                "Harvesting resources for accumulation"
        ));

        // Priority 3: Migrate to richer region if current is depleted
        WorldStateView.EconomySnapshot economy = world.getEconomySnapshot();
        if (economy != null && self.getPersonalMetric("wealth") < 20) {
            actions.add(StrategyAction.toRegion(
                    ActionType.MIGRATE, region,
                    computeWeightFull(self, "trade", 0.4, ActionType.MIGRATE, world),
                    "Seeking richer markets"
            ));
        }

        // Flee if in danger
        if (self.getPersonalMetric("health") < 30) {
            actions.add(StrategyAction.simple(
                    ActionType.FLEE, null,
                    computeWeightFull(self, "flee", 0.9, ActionType.FLEE, world),
                    "Health critically low, fleeing to survive"
            ));
        }

        return actions;
    }
}
