package com.loreweaver.decorator.physical;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.AbstractTrait;
import com.loreweaver.entity.Entity;

import java.util.Map;

/**
 * ElderTrait — applied when an entity's age exceeds a configurable threshold.
 * Reduces physical stats but boosts intelligence and wisdom-related stats.
 *
 * <p><strong>Design (Decorator Pattern):</strong> Represents the natural effects of aging.
 * Applied dynamically by the entity lifecycle system when age passes the elder threshold.
 * The entity becomes physically weaker but gains wisdom and experience.</p>
 */
public class ElderTrait extends AbstractTrait {

    private static final int DEFAULT_AGE_THRESHOLD = 60;

    public ElderTrait() {
        super("elder", "Elder",
                "Years have stolen strength but granted wisdom — their counsel shapes nations",
                "PHYSICAL");
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of(
                "strength", -10.0,
                "speed", -12.0,
                "endurance", -8.0,
                "intelligence", 15.0,
                "perception", 10.0,
                "charisma", 5.0
        );
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) {
        // Elders accumulate fatigue faster but build respected reputation
        entity.modifyPersonalMetric("fatigue", 0.15);
        entity.getReputation().modify("respected", 0.15);
        entity.getReputation().modify("trusted", 0.1);
    }

    /** Returns the default age threshold for applying this trait. */
    public static int getDefaultAgeThreshold() { return DEFAULT_AGE_THRESHOLD; }
}
