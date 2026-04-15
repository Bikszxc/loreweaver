package com.loreweaver.decorator.positive;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.AbstractTrait;
import com.loreweaver.entity.Entity;

import java.util.Map;

/**
 * PropheticTrait — entity receives PROPHECY events and gains a foresight modifier
 * on planning decisions.
 *
 * <p><strong>Design (Decorator Pattern):</strong> Pre-tick grants perception and
 * intelligence boosts representing prophetic visions. Drains sanity as visions
 * take their toll. Boosts mysterious reputation, making the entity both revered
 * and feared.</p>
 */
public class PropheticTrait extends AbstractTrait {

    public PropheticTrait() {
        super("prophetic", "Prophetic",
                "Touched by visions of the future — revered and feared in equal measure",
                "POSITIVE");
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of("perception", 10.0, "intelligence", 5.0, "charisma", 5.0);
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) {
        entity.getReputation().modify("mysterious", 0.2);
        // Visions drain sanity
        entity.modifyPersonalMetric("sanity", -0.3);
    }
}
