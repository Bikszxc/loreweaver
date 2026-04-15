package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Wildlife prey: flees predators, finds safety in numbers.
 */
public class PreyStrategy extends AbstractStrategy {

    public PreyStrategy() { super("prey", 7); }

    @Override
    public List<StrategyAction> decideActions(Entity self, WorldStateView world) {
        List<StrategyAction> actions = new ArrayList<>();

        // Priority 1: Flee if predators nearby
        boolean predatorsNearby = world.getEntitiesInRegion(self.getRegionId()).stream()
                .anyMatch(e -> "predator".equals(e.strategyId()));

        if (predatorsNearby) {
            // Flee to safest adjacent region (fewest predators)
            world.getAdjacentRegions(self.getRegionId()).stream()
                    .min(Comparator.comparingInt(WorldStateView.RegionView::entityCount))
                    .ifPresent(safeRegion -> actions.add(StrategyAction.toRegion(
                            ActionType.FLEE, safeRegion.regionId(),
                            computeWeightFull(self, "flee", 0.95, ActionType.FLEE, world),
                            "Fleeing from predator!"
                    )));
        }

        // Priority 2: Harvest food
        actions.add(StrategyAction.toRegion(ActionType.HARVEST, self.getRegionId(),
                computeWeightFull(self, "trade", 0.5, ActionType.HARVEST, world),
                "Grazing peacefully"
        ));

        // Priority 3: Stay in groups (migrate toward more prey)
        if (!predatorsNearby) {
            world.getAdjacentRegions(self.getRegionId()).stream()
                    .max(Comparator.comparingInt(WorldStateView.RegionView::entityCount))
                    .ifPresent(region -> actions.add(StrategyAction.toRegion(
                            ActionType.MIGRATE, region.regionId(),
                            computeWeightFull(self, "trade", 0.3, ActionType.MIGRATE, world),
                            "Joining herd for safety"
                    )));
        }

        return actions;
    }
}
