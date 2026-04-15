package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Spreads ideology, recruits believers, seeks prophecy fulfillment.
 */
public class ProphetStrategy extends AbstractStrategy {

    public ProphetStrategy() { super("prophet", 5); }

    @Override
    public List<StrategyAction> decideActions(Entity self, WorldStateView world) {
        List<StrategyAction> actions = new ArrayList<>();

        // Priority 1: Recruit followers (skip already recruited, NPCs only)
        world.getEntitiesInRegion(self.getRegionId()).stream()
                .filter(e -> !e.id().equals(self.getId()))
                .filter(e -> "NPC".equals(e.entityClass()))
                .filter(e -> !"prophet".equals(e.strategyId()))
                .filter(e -> !self.hasRecruited(e.id()))
                .limit(3)
                .forEach(target -> actions.add(StrategyAction.simple(
                        ActionType.RECRUIT, target.id(),
                        computeWeightFull(self, "diplomacy", 0.8, ActionType.RECRUIT, world),
                        "Preaching ideology and recruiting believers"
                )));

        // Priority 2: Broadcast ideology/rumors
        actions.add(StrategyAction.simple(ActionType.BROADCAST_RUMOR, null,
                computeWeightFull(self, "diplomacy", 0.7, ActionType.BROADCAST_RUMOR, world),
                "Spreading prophetic vision to the masses"
        ));

        // Priority 3: Pray for divine intervention
        actions.add(StrategyAction.simple(ActionType.PRAY, null,
                computeWeightFull(self, "trade", 0.6, ActionType.PRAY, world),
                "Seeking divine guidance for prophecy fulfillment"
        ));

        // Priority 4: Migrate to spread the word
        world.getAdjacentRegions(self.getRegionId()).stream()
                .max((a, b) -> Integer.compare(b.entityCount(), a.entityCount()))
                .ifPresent(region -> actions.add(StrategyAction.toRegion(
                        ActionType.MIGRATE, region.regionId(),
                        computeWeightFull(self, "trade", 0.4, ActionType.MIGRATE, world),
                        "Seeking larger congregation in " + region.name()
                )));

        return actions;
    }
}
