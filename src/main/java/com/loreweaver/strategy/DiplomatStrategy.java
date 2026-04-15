package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;
import com.loreweaver.entity.EntityView;

import java.util.ArrayList;
import java.util.List;

/**
 * Alliance chain building. Prioritizes forming alliances and suing for peace.
 */
public class DiplomatStrategy extends AbstractStrategy {

    public DiplomatStrategy() { super("diplomat", 5); }

    @Override
    public List<StrategyAction> decideActions(Entity self, WorldStateView world) {
        List<StrategyAction> actions = new ArrayList<>();
        List<EntityView> nearby = world.getEntitiesInRegion(self.getRegionId());

        // Priority 1: Form alliances with non-hostile entities (skip already allied, NPCs only)
        nearby.stream()
                .filter(e -> !e.id().equals(self.getId()))
                .filter(e -> "NPC".equals(e.entityClass()))
                .filter(e -> !self.isAlliedWith(e.id()))
                .filter(e -> e.personalMetrics().getOrDefault("health", 50.0) > 20)
                .limit(2)
                .forEach(partner -> actions.add(StrategyAction.simple(
                        ActionType.ALLY, partner.id(),
                        computeWeightFull(self, "diplomacy", 0.85, ActionType.ALLY, world),
                        "Extending alliance offer to build coalition"
                )));

        // Priority 2: Sue for peace with hostile entities
        nearby.stream()
                .filter(e -> !e.id().equals(self.getId()))
                .filter(e -> e.attributes().getOrDefault("strength", 0.0) > 60)
                .findFirst()
                .ifPresent(enemy -> actions.add(StrategyAction.simple(
                        ActionType.SUE_FOR_PEACE, enemy.id(),
                        computeWeightFull(self, "diplomacy", 0.7, ActionType.SUE_FOR_PEACE, world),
                        "Seeking peaceful resolution to prevent conflict"
                )));

        // Priority 3: Communicate/share information
        nearby.stream().filter(e -> !e.id().equals(self.getId())).findFirst()
                .ifPresent(e -> actions.add(StrategyAction.simple(
                        ActionType.COMMUNICATE, e.id(),
                        computeWeightFull(self, "diplomacy", 0.5, ActionType.COMMUNICATE, world),
                        "Sharing knowledge to build trust"
                )));

        // Priority 4: Trade as relationship-building
        nearby.stream().filter(e -> !e.id().equals(self.getId())).findFirst()
                .ifPresent(e -> actions.add(StrategyAction.simple(
                        ActionType.TRADE, e.id(),
                        computeWeightFull(self, "trade", 0.4, ActionType.TRADE, world),
                        "Trade as diplomatic gesture"
                )));

        return actions;
    }
}
