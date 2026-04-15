package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Constant migration, no territorial attachment. Trades along the way.
 */
public class NomadStrategy extends AbstractStrategy {

    public NomadStrategy() { super("nomad", 3); }

    @Override
    public List<StrategyAction> decideActions(Entity self, WorldStateView world) {
        List<StrategyAction> actions = new ArrayList<>();

        // Priority 1: Always migrate
        world.getAdjacentRegions(self.getRegionId()).stream()
                .min((a, b) -> Integer.compare(a.entityCount(), b.entityCount()))
                .ifPresent(region -> actions.add(StrategyAction.toRegion(
                        ActionType.MIGRATE, region.regionId(),
                        computeWeightFull(self, "trade", 0.85, ActionType.MIGRATE, world),
                        "Wandering to " + region.name() + " — the nomad's path"
                )));

        // Priority 2: Trade with locals before moving
        world.getEntitiesInRegion(self.getRegionId()).stream()
                .filter(e -> !e.id().equals(self.getId()))
                .findFirst()
                .ifPresent(local -> actions.add(StrategyAction.simple(
                        ActionType.TRADE, local.id(),
                        computeWeightFull(self, "trade", 0.6, ActionType.TRADE, world),
                        "Quick trade before moving on"
                )));

        // Priority 3: Harvest what's available
        actions.add(StrategyAction.toRegion(ActionType.HARVEST, self.getRegionId(),
                computeWeightFull(self, "trade", 0.4, ActionType.HARVEST, world),
                "Gathering supplies for the road"
        ));

        return actions;
    }
}
