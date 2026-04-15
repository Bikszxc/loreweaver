package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Knowledge accumulation and artifact seeking. Researches, communicates, seeks artifacts.
 */
public class ScholarStrategy extends AbstractStrategy {

    public ScholarStrategy() { super("scholar", 4); }

    @Override
    public List<StrategyAction> decideActions(Entity self, WorldStateView world) {
        List<StrategyAction> actions = new ArrayList<>();

        // Priority 1: Research
        actions.add(StrategyAction.toRegion(ActionType.RESEARCH, self.getRegionId(),
                computeWeightFull(self, "trade", 0.85, ActionType.RESEARCH, world),
                "Conducting research to expand knowledge"
        ));

        // Priority 2: Seek artifacts
        world.getEntitiesInRegion(self.getRegionId()).stream()
                .filter(e -> "Artifact".equals(e.entityClass()))
                .findFirst()
                .ifPresent(artifact -> actions.add(StrategyAction.simple(
                        ActionType.TRADE, artifact.id(),
                        computeWeightFull(self, "trade", 0.75, ActionType.TRADE, world),
                        "Seeking to study artifact " + artifact.name()
                )));

        // Priority 3: Share knowledge with nearby scholars
        world.getEntitiesInRegion(self.getRegionId()).stream()
                .filter(e -> !e.id().equals(self.getId()))
                .filter(e -> "scholar".equals(e.strategyId()))
                .findFirst()
                .ifPresent(peer -> actions.add(StrategyAction.simple(
                        ActionType.COMMUNICATE, peer.id(),
                        computeWeightFull(self, "diplomacy", 0.6, ActionType.COMMUNICATE, world),
                        "Exchanging knowledge with fellow scholar"
                )));

        // Priority 4: Migrate to ruins or libraries
        world.getAdjacentRegions(self.getRegionId()).stream()
                .filter(r -> "RUINS".equals(r.terrain()) || "URBAN".equals(r.terrain()))
                .findFirst()
                .ifPresent(region -> actions.add(StrategyAction.toRegion(
                        ActionType.MIGRATE, region.regionId(),
                        computeWeightFull(self, "trade", 0.4, ActionType.MIGRATE, world),
                        "Seeking knowledge in " + region.name()
                )));

        // Flee if threatened
        if (self.getPersonalMetric("health") < 30) {
            actions.add(0, StrategyAction.simple(ActionType.FLEE, null,
                    computeWeightFull(self, "flee", 0.9, ActionType.FLEE, world),
                    "Scholar's survival takes priority"
            ));
        }

        return actions;
    }
}
