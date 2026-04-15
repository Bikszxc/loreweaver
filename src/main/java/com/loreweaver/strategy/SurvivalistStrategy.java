package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;
import com.loreweaver.entity.EntityView;

import java.util.ArrayList;
import java.util.List;

/**
 * Immediate safety and resource hoarding. Avoids risks, stockpiles resources, flees threats.
 */
public class SurvivalistStrategy extends AbstractStrategy {

    public SurvivalistStrategy() { super("survivalist", 7); }

    @Override
    public List<StrategyAction> decideActions(Entity self, WorldStateView world) {
        List<StrategyAction> actions = new ArrayList<>();
        double health = self.getPersonalMetric("health");
        double hunger = self.getPersonalMetric("hunger");

        // Priority 1: Flee if hurt or outnumbered
        List<EntityView> nearbyEntities = world.getEntitiesInRegion(self.getRegionId());
        long hostileCount = nearbyEntities.stream()
                .filter(e -> !e.id().equals(self.getId()))
                .filter(e -> e.attributes().getOrDefault("strength", 0.0) > self.getAttributes().getStrength())
                .count();

        if (health < 40 || hostileCount > 2) {
            actions.add(StrategyAction.simple(ActionType.FLEE, null,
                    computeWeightFull(self, "flee", 0.95, ActionType.FLEE, world),
                    "Survival instinct — too many threats or health critical"
            ));
        }

        // Priority 2: Harvest food if hungry
        if (hunger > 50) {
            actions.add(StrategyAction.toRegion(ActionType.HARVEST, self.getRegionId(),
                    computeWeightFull(self, "trade", 0.8, ActionType.HARVEST, world),
                    "Hunger rising, must forage for food"
            ));
        }

        // Priority 3: Build shelter/defense
        actions.add(StrategyAction.toRegion(ActionType.BUILD, self.getRegionId(),
                computeWeightFull(self, "combat", 0.5, ActionType.BUILD, world),
                "Fortifying position for safety"
        ));

        // Priority 4: Cautious trade for essentials
        nearbyEntities.stream()
                .filter(e -> !e.id().equals(self.getId()))
                .findFirst()
                .ifPresent(partner -> actions.add(StrategyAction.simple(
                        ActionType.TRADE, partner.id(),
                        computeWeightFull(self, "trade", 0.4, ActionType.TRADE, world),
                        "Trading cautiously for essential supplies"
                )));

        return actions;
    }
}
