package com.loreweaver.decorator.positive;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.AbstractTrait;
import com.loreweaver.entity.Entity;

import java.util.Map;

/**
 * BlessedTrait — reduces entropy damage and increases positive event probability.
 *
 * <p><strong>Design (Decorator Pattern):</strong> Pre-tick reduces negative metric
 * degradation (hunger, fatigue, curse damage) making the entity more resilient
 * to environmental hazards and entropy effects.</p>
 */
public class BlessedTrait extends AbstractTrait {

    public BlessedTrait() {
        super("blessed", "Blessed",
                "Touched by divine favor — misfortune slides away like water off stone",
                "POSITIVE");
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of("perception", 5.0, "charisma", 5.0, "endurance", 8.0);
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) {
        // Blessed entities resist entropy: slow hunger/fatigue buildup
        entity.modifyPersonalMetric("hunger", -0.25);
        entity.modifyPersonalMetric("fatigue", -0.2);
        // Slow health recovery
        if (entity.getPersonalMetric("health") < 100) {
            entity.modifyPersonalMetric("health", 0.3);
        }
    }
}
