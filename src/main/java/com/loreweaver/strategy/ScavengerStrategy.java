package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;
import com.loreweaver.entity.EntityView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Opportunistic targeting of weakened entities. Steals, attacks low-health targets.
 */
public class ScavengerStrategy extends AbstractStrategy {

    public ScavengerStrategy() { super("scavenger", 4); }

    @Override
    public List<StrategyAction> decideActions(Entity self, WorldStateView world) {
        List<StrategyAction> actions = new ArrayList<>();
        List<EntityView> nearby = world.getEntitiesInRegion(self.getRegionId());

        // Priority 1: Steal from weakened entities
        nearby.stream()
                .filter(e -> !e.id().equals(self.getId()))
                .filter(e -> e.personalMetrics().getOrDefault("health", 100.0) < 30)
                .min(Comparator.comparingDouble(e -> e.personalMetrics().getOrDefault("health", 100.0)))
                .ifPresent(target -> actions.add(StrategyAction.simple(
                        ActionType.STEAL, target.id(),
                        computeWeightFull(self, "combat", 0.85, ActionType.STEAL, world),
                        "Targeting weakened " + target.name() + " for easy pickings"
                )));

        // Priority 2: Attack severely injured entities
        nearby.stream()
                .filter(e -> !e.id().equals(self.getId()))
                .filter(e -> e.personalMetrics().getOrDefault("health", 100.0) < 15)
                .findFirst()
                .ifPresent(target -> actions.add(StrategyAction.simple(
                        ActionType.ATTACK, target.id(),
                        computeWeightFull(self, "combat", 0.7, ActionType.ATTACK, world),
                        "Finishing off mortally wounded " + target.name()
                )));

        // Priority 3: Harvest from depleted areas (others abandoned)
        actions.add(StrategyAction.toRegion(ActionType.HARVEST, self.getRegionId(),
                computeWeightFull(self, "trade", 0.5, ActionType.HARVEST, world),
                "Scavenging remaining resources"
        ));

        // Priority 4: Flee if outmatched
        if (self.getPersonalMetric("health") < 25) {
            actions.add(0, StrategyAction.simple(ActionType.FLEE, null,
                    computeWeightFull(self, "flee", 0.95, ActionType.FLEE, world),
                    "Too injured to scavenge, fleeing"
            ));
        }

        return actions;
    }
}
