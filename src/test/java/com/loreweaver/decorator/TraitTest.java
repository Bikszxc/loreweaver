package com.loreweaver.decorator;

import com.loreweaver.decorator.positive.*;
import com.loreweaver.decorator.physical.*;
import com.loreweaver.decorator.social.*;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for all spec-compliant trait implementations.
 * Verifies trait metadata, passive modifiers, and category assignments.
 */
class TraitTest {

    // --- Positive Traits ---

    @Test
    void honoredTrait_hasCorrectMetadata() {
        HonoredTrait trait = new HonoredTrait();
        assertEquals("honored", trait.getTraitId());
        assertEquals("POSITIVE", trait.getTraitCategory());
        assertFalse(trait.isStackable());
    }

    @Test
    void honoredTrait_boostsCharismaAndEndurance() {
        Map<String, Double> mods = new HonoredTrait().getPassiveStatModifiers();
        assertTrue(mods.get("charisma") > 0);
        assertTrue(mods.get("endurance") > 0);
        assertTrue(mods.get("strength") > 0);
    }

    @Test
    void blessedTrait_reducesEntropy() {
        BlessedTrait trait = new BlessedTrait();
        assertEquals("blessed", trait.getTraitId());
        Map<String, Double> mods = trait.getPassiveStatModifiers();
        assertTrue(mods.get("endurance") > 0, "Blessed should boost endurance");
    }

    @Test
    void legendaryTrait_boostsAllStats() {
        LegendaryTrait trait = new LegendaryTrait();
        assertEquals("legendary", trait.getTraitId());
        Map<String, Double> mods = trait.getPassiveStatModifiers();
        assertTrue(mods.size() >= 5, "Legendary should boost at least 5 stats");
        mods.values().forEach(v -> assertTrue(v > 0, "All Legendary modifiers should be positive"));
    }

    @Test
    void propheticTrait_isPositiveCategory() {
        PropheticTrait trait = new PropheticTrait();
        assertEquals("POSITIVE", trait.getTraitCategory(), "Prophetic should be in POSITIVE category per spec");
        assertTrue(trait.getPassiveStatModifiers().get("perception") > 0);
    }

    @Test
    void strategicMindTrait_boostsIntelligence() {
        StrategicMindTrait trait = new StrategicMindTrait();
        assertEquals("strategic_mind", trait.getTraitId());
        assertTrue(trait.getPassiveStatModifiers().get("intelligence") >= 10);
    }

    @Test
    void charismaticTrait_hasHighCharisma() {
        CharismaticTrait trait = new CharismaticTrait();
        assertEquals("charismatic", trait.getTraitId());
        assertTrue(trait.getPassiveStatModifiers().get("charisma") >= 10);
    }

    // --- Physical Traits ---

    @Test
    void injuredTrait_penalizesStats() {
        InjuredTrait trait = new InjuredTrait("wound", 1.0);
        Map<String, Double> mods = trait.getPassiveStatModifiers();
        assertTrue(mods.get("speed") < 0, "Injured should penalize speed");
        assertTrue(mods.get("endurance") < 0, "Injured should penalize endurance");
        assertEquals(1.0, trait.getSeverity());
    }

    @Test
    void injuredTrait_defaultSeverityIsHalf() {
        InjuredTrait trait = new InjuredTrait();
        assertEquals(0.5, trait.getSeverity(), 0.01);
        assertFalse(trait.isHealed());
    }

    @Test
    void augmentedTrait_isStackable() {
        AugmentedTrait trait = new AugmentedTrait();
        assertTrue(trait.isStackable(), "Augmented should be stackable for multiple augmentations");
        assertEquals("PHYSICAL", trait.getTraitCategory());
    }

    @Test
    void augmentedTrait_factoryMethods() {
        AugmentedTrait neural = AugmentedTrait.neural();
        assertTrue(neural.getPassiveStatModifiers().get("intelligence") > 0);
        assertEquals("neural", neural.getAugmentationType());

        AugmentedTrait dermal = AugmentedTrait.dermal();
        assertTrue(dermal.getPassiveStatModifiers().get("endurance") > 0);
    }

    @Test
    void elderTrait_boostsIntelligencePenalizesStrength() {
        ElderTrait trait = new ElderTrait();
        Map<String, Double> mods = trait.getPassiveStatModifiers();
        assertTrue(mods.get("intelligence") > 0, "Elder should boost intelligence");
        assertTrue(mods.get("strength") < 0, "Elder should penalize strength");
    }

    @Test
    void fatiguredTrait_debuffsAllStats() {
        FatiguredTrait trait = new FatiguredTrait();
        Map<String, Double> mods = trait.getPassiveStatModifiers();
        assertTrue(mods.get("speed") < 0);
        assertTrue(mods.get("perception") < 0);
        assertTrue(mods.get("intelligence") < 0);
        assertEquals(80.0, FatiguredTrait.APPLY_THRESHOLD);
        assertEquals(20.0, FatiguredTrait.REMOVE_THRESHOLD);
    }

    // --- Social Traits ---

    @Test
    void outlawTrait_hasBountyValue() {
        OutlawTrait trait = new OutlawTrait(100.0);
        assertEquals(100.0, trait.getBountyValue());
        trait.increaseBounty(50);
        assertEquals(150.0, trait.getBountyValue());
        assertEquals("SOCIAL", trait.getTraitCategory());
    }

    @Test
    void exiledTrait_detectsTrespassing() {
        ExiledTrait trait = new ExiledTrait(java.util.Set.of("region_a", "region_b"), "faction_1");
        assertTrue(trait.isTrespassing("region_a"));
        assertFalse(trait.isTrespassing("region_c"));
        assertEquals("faction_1", trait.getExiledFromFactionId());
    }

    @Test
    void royalTrait_boostsCharisma() {
        RoyalTrait trait = new RoyalTrait();
        assertEquals("royal", trait.getTraitId());
        assertTrue(trait.getPassiveStatModifiers().get("charisma") >= 10);
    }

    @Test
    void infamousTrait_penalizesCharisma() {
        InfamousTrait trait = new InfamousTrait();
        assertEquals("infamous", trait.getTraitId());
        assertTrue(trait.getPassiveStatModifiers().get("charisma") < 0);
        assertTrue(trait.getPassiveStatModifiers().get("strength") > 0);
    }
}
