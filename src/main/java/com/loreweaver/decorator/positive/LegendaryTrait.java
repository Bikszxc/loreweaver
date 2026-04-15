package com.loreweaver.decorator.positive;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.AbstractTrait;
import com.loreweaver.entity.Entity;

import java.util.Map;

/**
 * LegendaryTrait — unlocked when an entity's legendScore exceeds a threshold.
 * Boosts all stats and triggers Chronicle mythic annotation.
 *
 * <p><strong>Design (Decorator Pattern):</strong> Once applied, permanently enhances
 * the entity and marks all their Chronicle events with mythic metadata. The trait
 * is typically applied by {@code MythologizationEngine} when an entity's combined
 * reputation exceeds the legendary threshold.</p>
 */
public class LegendaryTrait extends AbstractTrait {

    public LegendaryTrait() {
        super("legendary", "Legendary",
                "Their name echoes through the ages — a figure of myth made flesh",
                "POSITIVE");
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of(
                "strength", 10.0,
                "speed", 5.0,
                "perception", 8.0,
                "intelligence", 8.0,
                "charisma", 12.0,
                "endurance", 10.0
        );
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) {
        // Legendary entities continuously build mysterious and respected reputation
        entity.getReputation().modify("mysterious", 0.3);
        entity.getReputation().modify("respected", 0.2);
        entity.getReputation().modify("feared", 0.1);
    }
}
