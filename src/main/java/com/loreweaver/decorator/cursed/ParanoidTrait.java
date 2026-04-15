package com.loreweaver.decorator.cursed;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.AbstractTrait;
import com.loreweaver.entity.Entity;

import java.util.Map;

/**
 * Paranoid Trait: Reduces trust in all entities, boosts perception.
 * Triggered by trauma accumulation (PsychologicalProfile threshold).
 */
public class ParanoidTrait extends AbstractTrait {

    public ParanoidTrait() {
        super("paranoid", "Paranoid",
                "Trust no one — every shadow hides a knife", "CURSED");
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of("perception", 10.0, "charisma", -10.0);
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) {
        // Paranoid entities lose sanity faster in crowded regions
        long nearbyCount = world.getEntitiesInRegion(entity.getRegionId()).size();
        if (nearbyCount > 5) {
            entity.modifyPersonalMetric("sanity", -0.5);
        }
    }
}
