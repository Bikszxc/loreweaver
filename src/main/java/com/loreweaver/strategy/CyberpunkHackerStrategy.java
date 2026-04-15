package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Tech-world equivalent: data theft, system infiltration, hacking.
 */
public class CyberpunkHackerStrategy extends AbstractStrategy {

    public CyberpunkHackerStrategy() { super("cyberpunk_hacker", 5); }

    @Override
    public List<StrategyAction> decideActions(Entity self, WorldStateView world) {
        List<StrategyAction> actions = new ArrayList<>();

        // Priority 1: Steal data/resources from corp entities
        world.getEntitiesInRegion(self.getRegionId()).stream()
                .filter(e -> !e.id().equals(self.getId()))
                .filter(e -> e.personalMetrics().getOrDefault("wealth", 0.0) > 40)
                .findFirst()
                .ifPresent(target -> actions.add(StrategyAction.simple(
                        ActionType.STEAL, target.id(),
                        computeWeightFull(self, "combat", 0.85, ActionType.STEAL, world),
                        "Hacking into " + target.name() + "'s data systems"
                )));

        // Priority 2: Research tech
        actions.add(StrategyAction.toRegion(ActionType.RESEARCH, self.getRegionId(),
                computeWeightFull(self, "trade", 0.7, ActionType.RESEARCH, world),
                "Developing new exploits and tools"
        ));

        // Priority 3: Broadcast misinformation
        actions.add(StrategyAction.simple(ActionType.BROADCAST_RUMOR, null,
                computeWeightFull(self, "diplomacy", 0.6, ActionType.BROADCAST_RUMOR, world),
                "Flooding networks with false data"
        ));

        // Priority 4: Flee if detected
        if (self.getPersonalMetric("health") < 30) {
            actions.add(0, StrategyAction.simple(ActionType.FLEE, null,
                    computeWeightFull(self, "flee", 0.95, ActionType.FLEE, world),
                    "Trace detected — disconnecting and fleeing"
            ));
        }

        return actions;
    }
}
