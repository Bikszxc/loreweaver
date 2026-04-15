package com.loreweaver.decorator.cursed;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.AbstractTrait;
import com.loreweaver.entity.Entity;
import com.loreweaver.event.WorldEvent;

import java.util.List;
import java.util.Map;

/**
 * Greedy Trait: Increases trade drive but reduces willingness to share or ally.
 * Acquired from picking up cursed artifacts related to wealth.
 */
public class GreedyTrait extends AbstractTrait {

    public GreedyTrait() {
        super("greedy", "Greedy", "An insatiable hunger for wealth warps all decisions", "CURSED");
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of("charisma", -5.0, "perception", 3.0);
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) {
        // Greedy entities feel richer but are never satisfied
        double wealth = entity.getPersonalMetric("wealth");
        if (wealth > 50) {
            entity.modifyPersonalMetric("sanity", -0.2);
        }
    }

    @Override
    public void postTickModify(Entity entity, List<WorldEvent> generatedEvents) {
        // Boost urgency of trade/steal actions, dampen ally actions
        // (Traits modify the event stream metadata for Chronicle)
    }
}
