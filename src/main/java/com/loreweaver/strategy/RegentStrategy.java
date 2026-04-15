package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Faction-first decisions, prioritizes collective over self.
 */
public class RegentStrategy extends AbstractStrategy {

    public RegentStrategy() { super("regent", 7); }

    @Override
    public List<StrategyAction> decideActions(Entity self, WorldStateView world) {
        List<StrategyAction> actions = new ArrayList<>();

        // Priority 1: Build for the faction
        actions.add(StrategyAction.toRegion(ActionType.BUILD, self.getRegionId(),
                computeWeightFull(self, "diplomacy", 0.8, ActionType.BUILD, world),
                "Building infrastructure for faction prosperity"
        ));

        // Priority 2: Recruit faction members (skip already recruited, NPCs only)
        world.getEntitiesInRegion(self.getRegionId()).stream()
                .filter(e -> !e.id().equals(self.getId()))
                .filter(e -> "NPC".equals(e.entityClass()))
                .filter(e -> e.factionId() == null || !e.factionId().equals(self.getFactionId()))
                .filter(e -> !self.hasRecruited(e.id()))
                .limit(2)
                .forEach(target -> actions.add(StrategyAction.simple(
                        ActionType.RECRUIT, target.id(),
                        computeWeightFull(self, "diplomacy", 0.7, ActionType.RECRUIT, world),
                        "Recruiting " + target.name() + " into the faction"
                )));

        // Priority 3: Form alliances with other factions (skip already allied, NPCs only)
        world.getEntitiesInRegion(self.getRegionId()).stream()
                .filter(e -> !e.id().equals(self.getId()))
                .filter(e -> "NPC".equals(e.entityClass()))
                .filter(e -> e.factionId() != null && !e.factionId().equals(self.getFactionId()))
                .filter(e -> !self.isAlliedWith(e.id()))
                .findFirst()
                .ifPresent(diplomat -> actions.add(StrategyAction.simple(
                        ActionType.ALLY, diplomat.id(),
                        computeWeightFull(self, "diplomacy", 0.6, ActionType.ALLY, world),
                        "Proposing inter-faction alliance"
                )));

        // Priority 4: Defend territory
        actions.add(StrategyAction.toRegion(ActionType.BUILD, self.getRegionId(),
                computeWeightFull(self, "combat", 0.5, ActionType.BUILD, world),
                "Fortifying faction territories"
        ));

        return actions;
    }
}
