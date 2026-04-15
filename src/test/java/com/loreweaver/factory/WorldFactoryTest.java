package com.loreweaver.factory;

import com.loreweaver.core.WorldContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for WorldFactory + NameGenerator.
 */
class WorldFactoryTest {

    @Test
    void createFromResource_loadsHighFantasy() {
        assertDoesNotThrow(() -> {
            WorldContext ctx = WorldFactory.createFromResource("high_fantasy.json");
            assertNotNull(ctx);
            assertTrue(ctx.getAllEntities().size() > 0, "Should load at least one entity");
            assertTrue(ctx.getRegionMap().getRegionCount() > 0, "Should load at least one region");
        });
    }

    @Test
    void createFromResource_loadsCyberpunk() {
        assertDoesNotThrow(() -> {
            WorldContext ctx = WorldFactory.createFromResource("cyberpunk.json");
            assertNotNull(ctx);
            assertTrue(ctx.getAllEntities().size() > 0);
        });
    }

    @Test
    void createFromJson_handlesEmptyWorld() {
        assertDoesNotThrow(() -> {
            WorldContext ctx = WorldFactory.createFromJson("{\"regions\":[], \"entities\":[]}");
            assertNotNull(ctx);
            assertEquals(0, ctx.getAllEntities().size());
        });
    }

    @Test
    void createFromJson_invalidTypeFails() {
        assertThrows(WorldFactoryException.class, () -> {
            WorldFactory.createFromJson("{\"regions\":[], \"entities\":[{\"type\":\"invalid\",\"name\":\"x\"}]}");
        });
    }

    @Test
    void nameGenerator_allCulturesWork() {
        for (NameGenerator.Culture culture : NameGenerator.Culture.values()) {
            String name = NameGenerator.generateName(culture);
            assertNotNull(name);
            assertFalse(name.isEmpty(), "Generated name should not be empty for " + culture);
        }
    }

    @Test
    void nameGenerator_producesVariety() {
        java.util.Set<String> names = new java.util.HashSet<>();
        for (int i = 0; i < 20; i++) {
            names.add(NameGenerator.generateName(NameGenerator.Culture.NORSE));
        }
        assertTrue(names.size() > 5, "20 generations should produce at least 6 unique names");
    }

    @Test
    void nameGenerator_settlementNames() {
        String name = NameGenerator.generateSettlementName(NameGenerator.Culture.ELVISH);
        assertTrue(name.contains("Keep") || name.contains("Hall"),
                "Settlement name should end with Keep or Hall");
    }
}
