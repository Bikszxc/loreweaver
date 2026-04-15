package com.loreweaver.decorator.cursed;

import com.loreweaver.decorator.AbstractTrait;

import java.util.Map;

/**
 * Obsessed Trait: Single-target fixation that overrides rational strategy.
 * Applied when VendettaStrategy is adopted.
 */
public class ObsessedTrait extends AbstractTrait {

    private final String fixationTargetId;

    public ObsessedTrait(String fixationTargetId) {
        super("obsessed", "Obsessed",
                "Consumed by fixation on a single target — nothing else matters", "CURSED");
        this.fixationTargetId = fixationTargetId;
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of("intelligence", -5.0, "perception", 8.0, "endurance", 5.0);
    }

    public String getFixationTargetId() { return fixationTargetId; }
}
