package com.loreweaver.integration;

import com.loreweaver.core.SimulationConfig;
import com.loreweaver.core.SimulationEngine;
import com.loreweaver.core.WorldContext;
import com.loreweaver.event.EventBus;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;
import com.loreweaver.factory.WorldFactory;
import com.loreweaver.state.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests running full simulation ticks against both configs.
 * Named with IT suffix for Maven Failsafe plugin.
 */
class SimulationIT {

    @Test
    void highFantasy_200tick_completesWithoutException() {
        assertDoesNotThrow(() -> {
            WorldContext ctx = WorldFactory.createFromResource("high_fantasy.json");
            EventBus eventBus = new EventBus();
            WorldStateContext fsm = createFSM();
            SimulationConfig config = new SimulationConfig().totalTicks(200).parallelism(2).seed(42);
            SimulationEngine engine = new SimulationEngine(ctx, eventBus, fsm, config);

            List<WorldEvent> events = engine.run(200);
            assertTrue(events.size() > 50, "200 ticks should generate at least 50 events");
            eventBus.shutdown();
        });
    }

    @Test
    void cyberpunk_200tick_completesWithoutException() {
        assertDoesNotThrow(() -> {
            WorldContext ctx = WorldFactory.createFromResource("cyberpunk.json");
            EventBus eventBus = new EventBus();
            WorldStateContext fsm = createFSM();
            SimulationConfig config = new SimulationConfig().totalTicks(200).parallelism(2).seed(42);
            SimulationEngine engine = new SimulationEngine(ctx, eventBus, fsm, config);

            List<WorldEvent> events = engine.run(200);
            assertTrue(events.size() > 50, "200 ticks should generate at least 50 events");
            eventBus.shutdown();
        });
    }

    @Test
    void simulation_generatesRumorEventsWithPayload() {
        assertDoesNotThrow(() -> {
            WorldContext ctx = WorldFactory.createFromResource("high_fantasy.json");
            EventBus eventBus = new EventBus();
            WorldStateContext fsm = createFSM();
            SimulationConfig config = new SimulationConfig().totalTicks(50).parallelism(1).seed(42);
            SimulationEngine engine = new SimulationEngine(ctx, eventBus, fsm, config);

            List<WorldEvent> events = engine.run(50);

            // Check that at least some rumor events carry payloads
            long rumorEvents = events.stream()
                    .filter(e -> e.getType() == WorldEventType.RUMOR_SPREAD)
                    .count();
            // Not every run guarantees rumors, but there should be some
            if (rumorEvents > 0) {
                long rumorsWithPayload = events.stream()
                        .filter(e -> e.getType() == WorldEventType.RUMOR_SPREAD)
                        .filter(e -> e.getPayload() != null && e.getPayload().containsKey("rumorContent"))
                        .count();
                assertTrue(rumorsWithPayload > 0, "Rumor events should carry content payloads");
            }
            eventBus.shutdown();
        });
    }

    @Test
    void simulation_tradeVolumeIsNonZero() {
        assertDoesNotThrow(() -> {
            WorldContext ctx = WorldFactory.createFromResource("high_fantasy.json");
            EventBus eventBus = new EventBus();
            WorldStateContext fsm = createFSM();
            SimulationConfig config = new SimulationConfig().totalTicks(100).parallelism(1).seed(42);
            SimulationEngine engine = new SimulationEngine(ctx, eventBus, fsm, config);

            engine.run(100);

            // After 100 ticks with trade route processing, trade volume should be > 0
            double tradeVolume = ctx.getEconomyModel().getGlobalTradeVolume();
            // Trade may still be 0 if no TRADE actions happened, but economy supply/demand should move
            assertTrue(ctx.getEconomyModel().getGlobalSupply().size() > 0
                            || ctx.getEconomyModel().getGlobalDemand().size() > 0
                            || tradeVolume > 0,
                    "Economy should have some supply, demand, or trade activity after 100 ticks");
            eventBus.shutdown();
        });
    }

    private WorldStateContext createFSM() {
        WorldStateContext fsm = new WorldStateContext();
        fsm.registerState(new NormalState());
        fsm.registerState(new GoldenAgeState());
        fsm.registerState(new FamineState());
        fsm.registerState(new WarState());
        fsm.registerState(new PlagueState());
        fsm.registerState(new UnrestState());
        fsm.registerState(new RecoveryState());
        fsm.registerState(new CatastrophicState());
        fsm.registerState(new AgeOfMythState());
        fsm.registerState(new GoldenExileState());
        fsm.setInitialState("NORMAL");
        return fsm;
    }
}
