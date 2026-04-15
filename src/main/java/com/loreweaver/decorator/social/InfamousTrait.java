package com.loreweaver.decorator.social;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.AbstractTrait;
import com.loreweaver.entity.Entity;

import java.util.Map;

/**
 * InfamousTrait — notorious reputation modifier that creates fear-based relationship dynamics.
 *
 * <p><strong>Design (Decorator Pattern):</strong> Pre-tick continuously builds feared and
 * notorious reputation. Nearby entities in the same region have their fear of this entity
 * amplified, creating a social radius of intimidation.</p>
 */
public class InfamousTrait extends AbstractTrait {

    public InfamousTrait() {
        super("infamous", "Infamous",
                "Their name is spoken in whispers — a legend of terror that precedes them everywhere",
                "SOCIAL");
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of("strength", 10.0, "speed", 5.0, "charisma", -5.0, "intelligence", -3.0);
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) {
        // Infamous entities build feared and notorious reputation
        entity.getReputation().modify("feared", 0.3);
        entity.getReputation().modify("notorious", 0.2);
        // Infamy drains sanity in crowded regions
        long entityCount = world.getEntitiesInRegion(entity.getRegionId()).size();
        if (entityCount > 3) {
            entity.modifyPersonalMetric("sanity", -0.3);
        }
    }
}
