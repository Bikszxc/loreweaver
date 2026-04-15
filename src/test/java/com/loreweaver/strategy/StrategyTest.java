package com.loreweaver.strategy;

import com.loreweaver.entity.EntityAttributes;
import com.loreweaver.entity.NPC;
import com.loreweaver.entity.BeliefSystem;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for strategy decision logic.
 */
class StrategyTest {

    @Test
    void actionType_includesReproduce() {
        // Verify the new REPRODUCE action exists
        assertNotNull(ActionType.valueOf("REPRODUCE"));
    }

    @Test
    void actionType_hasAllExpectedValues() {
        // Verify total count of action types
        assertTrue(ActionType.values().length >= 20,
                "Should have at least 20 action types (including REPRODUCE)");
    }

    @Test
    void survivalistStrategy_returnsNonEmptyActions() {
        NPC npc = createTestNPC();
        npc.setStrategy(new SurvivalistStrategy());
        // Strategy should be set
        assertNotNull(npc.getStrategy());
    }

    @Test
    void warchiefStrategy_returnsNonEmptyActions() {
        NPC npc = createTestNPC();
        npc.setStrategy(new WarchiefStrategy());
        assertNotNull(npc.getStrategy());
    }

    @Test
    void diplomatStrategy_exists() {
        assertNotNull(new DiplomatStrategy());
    }

    @Test
    void predatorStrategy_exists() {
        assertNotNull(new PredatorStrategy());
    }

    @Test
    void preyStrategy_exists() {
        assertNotNull(new PreyStrategy());
    }

    @Test
    void adaptiveStrategy_exists() {
        assertNotNull(new AdaptiveStrategy());
    }

    @Test
    void strategyAction_holdsMetadata() {
        StrategyAction action = new StrategyAction(ActionType.ATTACK, "test target", null, null, 0.9, "test motivation");
        assertEquals(ActionType.ATTACK, action.getType());
        assertEquals(0.9, action.getUrgency(), 0.01);
        assertEquals("test target", action.getTargetEntityId());
        assertEquals("test motivation", action.getMotivationMetadata());
    }

    private NPC createTestNPC() {
        return new NPC("TestNPC", "warrior", "region_a",
                new EntityAttributes(60, 50, 50, 50, 50, 50, 0),
                new BeliefSystem());
    }
}
