package com.loreweaver.state;

import com.loreweaver.core.WorldContext;
import com.loreweaver.entity.EntityAttributes;
import com.loreweaver.entity.NPC;
import com.loreweaver.entity.BeliefSystem;
import com.loreweaver.social.SocialGraph;
import com.loreweaver.world.CalendarSystem;
import com.loreweaver.world.EconomyModel;
import com.loreweaver.world.RegionMap;
import com.loreweaver.world.Region;
import com.loreweaver.world.TerrainType;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for all WorldState implementations, including the new GoldenExileState.
 */
class WorldStateTest {

    @Test
    void normalState_hasCorrectId() {
        NormalState state = new NormalState();
        assertEquals("NORMAL", state.getStateId());
        assertEquals("Age of Balance", state.getDisplayName());
    }

    @Test
    void normalState_hasBalancedModifiers() {
        Map<String, Double> mods = new NormalState().getGlobalModifiers();
        assertEquals(1.0, mods.get("fertility"));
        assertEquals(1.0, mods.get("tradeMod"));
        assertEquals(1.0, mods.get("combatMod"));
    }

    @Test
    void goldenExileState_hasCorrectId() {
        GoldenExileState state = new GoldenExileState();
        assertEquals("GOLDEN_EXILE", state.getStateId());
        assertEquals("Age of the Golden Exile", state.getDisplayName());
    }

    @Test
    void goldenExileState_suppressesTrade() {
        Map<String, Double> mods = new GoldenExileState().getGlobalModifiers();
        assertTrue(mods.get("tradeMod") < 1.0, "Golden Exile should suppress trade");
        assertTrue(mods.get("growthMod") < 1.0, "Golden Exile should suppress growth");
    }

    @Test
    void goldenExileState_transitionsToUnrestOnHighConflict() {
        WorldContext ctx = createMinimalWorldContext();
        ctx.setGlobalMetric("conflictIndex", 65.0);
        ctx.setGlobalMetric("prosperity", 50.0);

        GoldenExileState state = new GoldenExileState();
        String result = state.evaluateTransition(ctx);
        assertEquals("UNREST", result);
    }

    @Test
    void goldenExileState_transitionsToRecoveryOnLowProsperity() {
        WorldContext ctx = createMinimalWorldContext();
        ctx.setGlobalMetric("conflictIndex", 10.0);
        ctx.setGlobalMetric("prosperity", 30.0);

        GoldenExileState state = new GoldenExileState();
        String result = state.evaluateTransition(ctx);
        assertEquals("RECOVERY", result);
    }

    @Test
    void goldenExileState_staysIfStable() {
        WorldContext ctx = createMinimalWorldContext();
        ctx.setGlobalMetric("conflictIndex", 20.0);
        ctx.setGlobalMetric("prosperity", 60.0);

        GoldenExileState state = new GoldenExileState();
        String result = state.evaluateTransition(ctx);
        assertNull(result, "Should stay in Golden Exile if conditions are stable");
    }

    @Test
    void warState_hasHighCombatMod() {
        WarState state = new WarState();
        assertEquals("WAR", state.getStateId());
        Map<String, Double> mods = state.getGlobalModifiers();
        assertTrue(mods.get("combatMod") > 1.0, "War state should boost combat modifier");
    }

    @Test
    void famineState_hasLowFertility() {
        FamineState state = new FamineState();
        assertEquals("FAMINE", state.getStateId());
        Map<String, Double> mods = state.getGlobalModifiers();
        assertTrue(mods.get("fertility") < 1.0, "Famine should reduce fertility");
    }

    @Test
    void plagueState_exists() {
        PlagueState state = new PlagueState();
        assertEquals("PLAGUE", state.getStateId());
    }

    @Test
    void recoveryState_exists() {
        RecoveryState state = new RecoveryState();
        assertEquals("RECOVERY", state.getStateId());
    }

    @Test
    void catastrophicState_exists() {
        CatastrophicState state = new CatastrophicState();
        assertEquals("CATASTROPHIC", state.getStateId());
    }

    @Test
    void ageOfMythState_exists() {
        AgeOfMythState state = new AgeOfMythState();
        assertEquals("AGE_OF_MYTH", state.getStateId());
    }

    @Test
    void allTenStatesRegisterable() {
        WorldStateContext ctx = new WorldStateContext();
        ctx.registerState(new NormalState());
        ctx.registerState(new GoldenAgeState());
        ctx.registerState(new FamineState());
        ctx.registerState(new WarState());
        ctx.registerState(new PlagueState());
        ctx.registerState(new UnrestState());
        ctx.registerState(new RecoveryState());
        ctx.registerState(new CatastrophicState());
        ctx.registerState(new AgeOfMythState());
        ctx.registerState(new GoldenExileState());
        assertEquals(10, ctx.getStates().size(), "Should have exactly 10 registered world states");
    }

    /**
     * Creates a minimal WorldContext for testing state transitions.
     * WorldContext implements WorldStateView, so it can be passed directly.
     */
    private WorldContext createMinimalWorldContext() {
        RegionMap regionMap = new RegionMap();
        regionMap.addRegion(new Region("test_region", "Test Region", TerrainType.PLAINS));
        return new WorldContext(regionMap, new CalendarSystem(), new EconomyModel(), new SocialGraph());
    }
}
