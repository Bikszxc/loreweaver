package com.loreweaver.decorator.physical;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.AbstractTrait;
import com.loreweaver.entity.Entity;

import java.util.Map;

/**
 * FatiguredTrait — dynamic trait applied when fatigue exceeds 80, removed when
 * fatigue drops below 20. Debuffs all performance while active.
 *
 * <p><strong>Design (Decorator Pattern):</strong> Unlike permanent traits, this is
 * applied and removed dynamically based on entity state. The entity's tick() method
 * should check fatigue thresholds and add/remove this trait accordingly.</p>
 */
public class FatiguredTrait extends AbstractTrait {

    /** Fatigue level above which this trait is applied. */
    public static final double APPLY_THRESHOLD = 80.0;
    /** Fatigue level below which this trait is removed. */
    public static final double REMOVE_THRESHOLD = 20.0;

    public FatiguredTrait() {
        super("fatigured", "Fatigured",
                "Exhaustion weighs on every limb — the body demands rest the mind cannot afford",
                "PHYSICAL");
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of(
                "strength", -8.0,
                "speed", -10.0,
                "perception", -6.0,
                "intelligence", -4.0,
                "endurance", -5.0
        );
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) {
        // Fatigured entities are more vulnerable to injury and sanity loss
        entity.modifyPersonalMetric("sanity", -0.2);
        entity.modifyPersonalMetric("health", -0.1);
    }
}
