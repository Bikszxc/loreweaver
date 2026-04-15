package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;
import com.loreweaver.entity.EntityView;

import java.util.ArrayList;
import java.util.List;

/**
 * Territorial expansion and dominance. Attacks weaker targets, recruits allies, declares wars.
 */
public class WarchiefStrategy extends AbstractStrategy {

    public WarchiefStrategy() { super("warchief", 6); }

    @Override
    public List<StrategyAction> decideActions(Entity self, WorldStateView world) {
        List<StrategyAction> actions = new ArrayList<>();
        double strength = self.getAttributes().getStrength();
        List<EntityView> nearby = world.getEntitiesInRegion(self.getRegionId());

        // Priority 1: Attack weaker enemies
        nearby.stream()
                .filter(e -> !e.id().equals(self.getId()))
                .filter(e -> e.attributes().getOrDefault("strength", 50.0) < strength * 0.8)
                .findFirst()
                .ifPresent(target -> actions.add(StrategyAction.simple(
                        ActionType.ATTACK, target.id(),
                        computeWeightFull(self, "combat", 0.85, ActionType.ATTACK, world),
                        "Targeting weaker entity for territorial dominance"
                )));

        // Priority 2: Recruit warriors (skip already recruited, NPCs only)
        nearby.stream()
                .filter(e -> !e.id().equals(self.getId()))
                .filter(e -> "NPC".equals(e.entityClass()))
                .filter(e -> e.attributes().getOrDefault("strength", 0.0) > 40)
                .filter(e -> !self.hasRecruited(e.id()))
                .findFirst()
                .ifPresent(recruit -> actions.add(StrategyAction.simple(
                        ActionType.RECRUIT, recruit.id(),
                        computeWeightFull(self, "diplomacy", 0.6, ActionType.RECRUIT, world),
                        "Recruiting strong warrior to bolster forces"
                )));

        // Priority 3: Declare war on rival factions
        if (self.getFactionId() != null) {
            actions.add(StrategyAction.simple(ActionType.DECLARE_WAR, null,
                    computeWeightFull(self, "combat", 0.5, ActionType.DECLARE_WAR, world),
                    "Seeking new conquest targets"
            ));
        }

        // Priority 4: Build military structures
        actions.add(StrategyAction.toRegion(ActionType.BUILD, self.getRegionId(),
                computeWeightFull(self, "combat", 0.4, ActionType.BUILD, world),
                "Building military infrastructure"
        ));

        return actions;
    }
}
