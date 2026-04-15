package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Infiltrates factions, gathers intelligence, spreads misinformation.
 */
public class SpyStrategy extends AbstractStrategy {

    public SpyStrategy() { super("spy", 6); }

    @Override
    public List<StrategyAction> decideActions(Entity self, WorldStateView world) {
        List<StrategyAction> actions = new ArrayList<>();

        // Priority 1: Steal intelligence
        world.getEntitiesInRegion(self.getRegionId()).stream()
                .filter(e -> !e.id().equals(self.getId()))
                .filter(e -> e.factionId() != null && !e.factionId().equals(self.getFactionId()))
                .findFirst()
                .ifPresent(target -> actions.add(StrategyAction.simple(
                        ActionType.STEAL, target.id(),
                        computeWeightFull(self, "combat", 0.8, ActionType.STEAL, world),
                        "Infiltrating " + target.name() + "'s faction for intelligence"
                )));

        // Priority 2: Spread misinformation
        actions.add(StrategyAction.simple(ActionType.BROADCAST_RUMOR, null,
                computeWeightFull(self, "diplomacy", 0.75, ActionType.BROADCAST_RUMOR, world),
                "Planting false intelligence to sow discord"
        ));

        // Priority 3: Communicate with handler/faction
        world.getEntitiesInRegion(self.getRegionId()).stream()
                .filter(e -> !e.id().equals(self.getId()))
                .filter(e -> e.factionId() != null && e.factionId().equals(self.getFactionId()))
                .findFirst()
                .ifPresent(ally -> actions.add(StrategyAction.simple(
                        ActionType.COMMUNICATE, ally.id(),
                        computeWeightFull(self, "diplomacy", 0.6, ActionType.COMMUNICATE, world),
                        "Reporting intelligence to faction handler"
                )));

        // Priority 4: Migrate to enemy territory
        world.getAdjacentRegions(self.getRegionId()).stream()
                .findFirst()
                .ifPresent(region -> actions.add(StrategyAction.toRegion(
                        ActionType.MIGRATE, region.regionId(),
                        computeWeightFull(self, "trade", 0.4, ActionType.MIGRATE, world),
                        "Infiltrating new territory"
                )));

        // Flee if cover is blown
        if (self.getPersonalMetric("health") < 25) {
            actions.add(0, StrategyAction.simple(ActionType.FLEE, null,
                    computeWeightFull(self, "flee", 0.95, ActionType.FLEE, world),
                    "Cover compromised, emergency extraction"
            ));
        }

        return actions;
    }
}
