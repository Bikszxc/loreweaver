package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;
import com.loreweaver.entity.EntityView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Wildlife predator: hunts prey entities.
 */
public class PredatorStrategy extends AbstractStrategy {

    public PredatorStrategy() { super("predator", 4); }

    @Override
    public List<StrategyAction> decideActions(Entity self, WorldStateView world) {
        List<StrategyAction> actions = new ArrayList<>();

        // Priority 1: Hunt weakest prey in region
        world.getEntitiesInRegion(self.getRegionId()).stream()
                .filter(e -> !e.id().equals(self.getId()))
                .filter(e -> "prey".equals(e.strategyId()) || e.attributes().getOrDefault("strength", 50.0) < 30)
                .min(Comparator.comparingDouble(e -> e.attributes().getOrDefault("strength", 50.0)))
                .ifPresent(prey -> actions.add(StrategyAction.simple(
                        ActionType.ATTACK, prey.id(),
                        computeWeightFull(self, "combat", 0.9, ActionType.ATTACK, world),
                        "Hunting " + prey.name()
                )));

        // Priority 2: Migrate to regions with more prey
        if (actions.isEmpty()) {
            world.getAdjacentRegions(self.getRegionId()).stream()
                    .max(Comparator.comparingInt(WorldStateView.RegionView::entityCount))
                    .ifPresent(region -> actions.add(StrategyAction.toRegion(
                            ActionType.MIGRATE, region.regionId(),
                            computeWeightFull(self, "trade", 0.6, ActionType.MIGRATE, world),
                            "Roaming to new hunting grounds"
                    )));
        }

        return actions;
    }
}
