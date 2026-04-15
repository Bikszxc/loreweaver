package com.loreweaver.decorator.cursed;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.AbstractTrait;
import com.loreweaver.entity.Entity;

import java.util.Map;

/**
 * Cursed Trait: A supernatural curse that drains health and sanity each tick.
 * Can only be removed by artifact-based events or divine intervention.
 */
public class CursedTrait extends AbstractTrait {

    private final double healthDrain;
    private final double sanityDrain;

    public CursedTrait() {
        this(0.5, 0.3);
    }

    public CursedTrait(double healthDrain, double sanityDrain) {
        super("cursed", "Cursed", "A dark curse slowly drains life force and wits", "CURSED");
        this.healthDrain = healthDrain;
        this.sanityDrain = sanityDrain;
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of("endurance", -10.0, "intelligence", -5.0);
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) {
        entity.modifyPersonalMetric("health", -healthDrain);
        entity.modifyPersonalMetric("sanity", -sanityDrain);
    }
}
