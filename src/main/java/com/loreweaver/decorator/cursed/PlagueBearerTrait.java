package com.loreweaver.decorator.cursed;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.AbstractTrait;
import com.loreweaver.entity.Entity;
import com.loreweaver.entity.EntityView;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;
import com.loreweaver.event.EventPriority;

import java.util.List;
import java.util.Map;

/**
 * Plague Bearer: Spreads disease to nearby entities each tick.
 * Carrier may not know they are infected.
 */
public class PlagueBearerTrait extends AbstractTrait {

    private final double spreadChance;
    private final double selfDamage;

    public PlagueBearerTrait() {
        this(0.3, 0.2);
    }

    public PlagueBearerTrait(double spreadChance, double selfDamage) {
        super("plague_bearer", "Plague Bearer",
                "Carries a deadly plague that spreads to the unwary", "CURSED");
        this.spreadChance = spreadChance;
        this.selfDamage = selfDamage;
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of("endurance", -8.0, "charisma", -15.0);
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) {
        // Self-damage from disease
        entity.modifyPersonalMetric("health", -selfDamage);
    }

    @Override
    public void postTickModify(Entity entity, List<WorldEvent> generatedEvents) {
        // Generate plague spread events for Chronicle
        generatedEvents.add(WorldEvent.builder(WorldEventType.PLAGUE_OUTBREAK, 0)
                .regionId(entity.getRegionId())
                .sourceEntityId(entity.getId())
                .priority(EventPriority.NORMAL)
                .payload(Map.of("spread_chance", spreadChance))
                .build());
    }
}
