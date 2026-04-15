package com.loreweaver.decorator.social;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.AbstractTrait;
import com.loreweaver.entity.Entity;

import java.util.Map;

/**
 * RoyalTrait — unlocks RegentStrategy actions and triggers succession events on death.
 *
 * <p><strong>Design (Decorator Pattern):</strong> Represents royal bloodline. Entities with
 * this trait gain charisma and intelligence bonuses, build respected reputation faster,
 * and their death triggers SUCCESSION_CRISIS events in the Chronicle.</p>
 */
public class RoyalTrait extends AbstractTrait {

    public RoyalTrait() {
        super("royal", "Royal Blood",
                "Born to the purple — their blood carries the weight of crowns and the burden of rule",
                "SOCIAL");
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of("charisma", 10.0, "intelligence", 5.0);
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) {
        // Royals gain respect and fear just by existing
        entity.getReputation().modify("respected", 0.15);
        entity.getReputation().modify("feared", 0.05);
    }
}
