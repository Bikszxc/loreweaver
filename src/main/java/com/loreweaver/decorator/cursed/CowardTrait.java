package com.loreweaver.decorator.cursed;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.AbstractTrait;
import com.loreweaver.entity.Entity;

import java.util.Map;

/**
 * Coward Trait: massively boosts flee tendency, reduces combat effectiveness.
 * Can be acquired through repeated near-death experiences.
 */
public class CowardTrait extends AbstractTrait {

    public CowardTrait() {
        super("coward", "Coward",
                "Fear overwhelms all courage — flight over fight, always", "CURSED");
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of("strength", -10.0, "speed", 8.0, "endurance", -5.0);
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) {
        // Cowards lose fatigue faster (nervous energy)
        entity.modifyPersonalMetric("fatigue", 0.3);
    }
}
