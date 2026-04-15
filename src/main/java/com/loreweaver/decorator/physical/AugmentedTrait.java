package com.loreweaver.decorator.physical;

import com.loreweaver.decorator.AbstractTrait;

import java.util.HashMap;
import java.util.Map;

/**
 * AugmentedTrait — cyberpunk genre trait representing cybernetic augmentation.
 * Boosts specific attributes based on augmentation configuration.
 *
 * <p><strong>Design (Decorator Pattern):</strong> The augmentation type determines which
 * stats are boosted. Multiple augmentations can stack if the trait is configured as
 * stackable. This is the genre-swappable counterpart to magical enhancement traits.</p>
 */
public class AugmentedTrait extends AbstractTrait {

    private final String augmentationType;
    private final Map<String, Double> modifiers;

    public AugmentedTrait() {
        this("neural", Map.of("intelligence", 12.0, "perception", 8.0, "speed", 5.0));
    }

    public AugmentedTrait(String augmentationType, Map<String, Double> modifiers) {
        super("augmented", "Augmented",
                "Carbon and silicon woven into flesh — faster, stronger, beyond human limits",
                "PHYSICAL", true); // stackable for multiple augmentations
        this.augmentationType = augmentationType;
        this.modifiers = Map.copyOf(modifiers);
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return modifiers;
    }

    /** Returns the augmentation type (e.g., "neural", "dermal", "optical", "skeletal"). */
    public String getAugmentationType() { return augmentationType; }

    /** Creates a neural augmentation (intelligence + perception). */
    public static AugmentedTrait neural() {
        return new AugmentedTrait("neural", Map.of("intelligence", 12.0, "perception", 8.0));
    }

    /** Creates a dermal augmentation (endurance + strength). */
    public static AugmentedTrait dermal() {
        return new AugmentedTrait("dermal", Map.of("endurance", 15.0, "strength", 8.0));
    }

    /** Creates an optical augmentation (perception + speed). */
    public static AugmentedTrait optical() {
        return new AugmentedTrait("optical", Map.of("perception", 15.0, "speed", 5.0));
    }

    /** Creates a skeletal augmentation (strength + speed). */
    public static AugmentedTrait skeletal() {
        return new AugmentedTrait("skeletal", Map.of("strength", 15.0, "speed", 10.0, "endurance", 5.0));
    }
}
