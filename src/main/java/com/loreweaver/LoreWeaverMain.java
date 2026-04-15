package com.loreweaver;

import com.loreweaver.analytics.EmergentBehaviorDetector;
import com.loreweaver.analytics.WorldAnalyticsDashboard;
import com.loreweaver.api.SimulationAPI;
import com.loreweaver.chronicle.ChronicleAggregator;
import com.loreweaver.core.SimulationConfig;
import com.loreweaver.core.SimulationEngine;
import com.loreweaver.core.WorldContext;
import com.loreweaver.event.EventBus;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.factory.WorldFactory;
import com.loreweaver.factory.WorldFactoryException;
import com.loreweaver.lineage.DynastyTracker;
import com.loreweaver.state.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

/**
 * Main entry point for the LoreWeaver simulation engine.
 *
 * <p>
 * Usage: java -jar loreweaver.jar [config.json] [--ticks N] [--api-port PORT]
 * </p>
 */
public class LoreWeaverMain {

    private static final Logger LOG = LoggerFactory.getLogger("SIMULATION");

    public static void main(String[] args) {
        // Fix console encoding for box-drawing characters on Windows
        try {
            System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
            System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8));
        } catch (Exception ignored) {}

        LOG.info("╔══════════════════════════════════════╗");
        LOG.info("║       LoreWeaver Engine v1.2         ║");
        LOG.info("║  Metadata-Driven World Simulation    ║");
        LOG.info("╚══════════════════════════════════════╝");

        // Parse CLI args
        String configFile = (args.length > 0 && !args[0].startsWith("--")) ? args[0] : null;
        int totalTicks = 100;
        int apiPort = 0;
        int chronicleBudget = 20000;
        String dumpLogFile = null;
        long seed = -1; // -1 = non-deterministic
        boolean serveAfterRun = false;

        for (int i = 0; i < args.length; i++) {
            if ("--ticks".equals(args[i]) && i + 1 < args.length) {
                totalTicks = Integer.parseInt(args[i + 1]);
            }
            if ("--api-port".equals(args[i]) && i + 1 < args.length) {
                apiPort = Integer.parseInt(args[i + 1]);
            }
            if ("--chronicle-budget".equals(args[i]) && i + 1 < args.length) {
                chronicleBudget = Integer.parseInt(args[i + 1]);
            }
            if ("--dump-log".equals(args[i]) && i + 1 < args.length) {
                dumpLogFile = args[i + 1];
            }
            if ("--seed".equals(args[i]) && i + 1 < args.length) {
                seed = Long.parseLong(args[i + 1]);
            }
            if ("--serve".equals(args[i])) {
                serveAfterRun = true;
            }
        }

        try {
            // 1. Load config
            WorldContext context;
            if (configFile != null) {
                // Try as file first, then as classpath resource
                Path filePath = Path.of(configFile);
                if (java.nio.file.Files.exists(filePath)) {
                    context = WorldFactory.createFromFile(filePath);
                } else {
                    LOG.info("Config file not found on disk, trying classpath resource: {}", configFile);
                    context = WorldFactory.createFromResource(configFile);
                }
            } else {
                // Try loading default config from classpath
                try {
                    context = WorldFactory.createFromResource("cyberpunk.json");
                } catch (Exception e) {
                    LOG.warn("No config file specified and default not found. Creating empty world.");
                    context = WorldFactory.createFromJson("{\"regions\":[], \"entities\":[]}");
                }
            }

            // 2. Set up EventBus and Chronicle
            EventBus eventBus = new EventBus();
            ChronicleAggregator chronicle = new ChronicleAggregator();
            DynastyTracker dynastyTracker = new DynastyTracker();
            EmergentBehaviorDetector emergentDetector = new EmergentBehaviorDetector();

            // Register entity names for readable chronicle output
            context.getMutableEntities()
                    .forEach(entity -> chronicle.registerEntityName(entity.getId(), entity.getName()));

            eventBus.subscribe(chronicle);
            eventBus.subscribe(dynastyTracker);
            eventBus.subscribe(emergentDetector);
            eventBus.subscribe(context.getEconomyModel());

            // 3. Set up World State FSM
            WorldStateContext worldStateFSM = new WorldStateContext();
            worldStateFSM.registerState(new NormalState());
            worldStateFSM.registerState(new GoldenAgeState());
            worldStateFSM.registerState(new FamineState());
            worldStateFSM.registerState(new WarState());
            worldStateFSM.registerState(new PlagueState());
            worldStateFSM.registerState(new UnrestState());
            worldStateFSM.registerState(new RecoveryState());
            worldStateFSM.registerState(new CatastrophicState());
            worldStateFSM.registerState(new AgeOfMythState());
            worldStateFSM.registerState(new GoldenExileState());
            worldStateFSM.setInitialState("NORMAL");

            // 4. Create engine
            SimulationConfig config = new SimulationConfig()
                    .totalTicks(totalTicks)
                    .parallelism(Runtime.getRuntime().availableProcessors())
                    .seed(seed);

            SimulationEngine engine = new SimulationEngine(context, eventBus, worldStateFSM, config);

            // 5. Optional: Start API server
            SimulationAPI api = null;
            WorldAnalyticsDashboard analytics = new WorldAnalyticsDashboard(context, chronicle);
            if (apiPort > 0) {
                api = new SimulationAPI(engine, context, chronicle, analytics);
                api.start(apiPort);
                LOG.info("API server started on port {}", apiPort);
            }

            // 6. Run simulation or serve on-demand
            if (serveAfterRun && api != null) {
                // On-demand mode: don't run ticks upfront, wait for /api/advance calls
                LOG.info("=== Engine ready in ON-DEMAND mode on port {} ===", apiPort);
                LOG.info("World: {} | Entities: {} | Use POST /api/advance to simulate ticks",
                        context.getCurrentWorldStateName(),
                        context.getMutableEntities().size());
                LOG.info("Press Ctrl+C to stop.");
                Thread.currentThread().join();
            } else {
                // Batch mode: run all ticks at once
                List<WorldEvent> allEvents = engine.run(totalTicks);

                // 7. Output results
                allEvents.sort(java.util.Comparator.comparingLong(WorldEvent::getTick));

                LOG.info("=== SIMULATION RESULTS ===");
                LOG.info("Total ticks: {}", totalTicks);
                LOG.info("Total events: {}", allEvents.size());
                LOG.info("Final world state: {}", context.getCurrentWorldStateName());
                LOG.info("Entities alive: {}", context.getMutableEntities().stream()
                        .filter(e -> e.isAlive()).count());

                // Print analytics
                LOG.info("\n{}", analytics.toJson());

                // Print chronicle summary
                LOG.info("\n{}", chronicle.generateContextString(chronicleBudget));

                // Print emergent behaviors
                emergentDetector.getDetectedBehaviors().forEach(b -> LOG.info("EMERGENT: {} at tick {} — {}",
                        b.type(), b.detectedTick(), b.description()));

                // Dump full log to file if requested
                if (dumpLogFile != null) {
                    try (BufferedWriter writer = new BufferedWriter(new FileWriter(dumpLogFile))) {
                        writer.write("=== FULL EVENT LOG: " + allEvents.size() + " events ===");
                        writer.newLine();
                        for (WorldEvent event : allEvents) {
                            String who = chronicle.resolveEntityName(event.getSourceEntityId());
                            String target = event.getTargetEntityId() != null
                                    ? " → " + chronicle.resolveEntityName(event.getTargetEntityId())
                                    : "";
                            String region = event.getRegionId() != null ? " [" + event.getRegionId() + "]" : "";
                            String desc = event.getChronicleAnnotation() != null
                                    ? event.getChronicleAnnotation()
                                    : event.getType().name();
                            writer.write("[Tick %d] %s | %s%s%s: %s".formatted(
                                    event.getTick(), who, event.getType(), target, region, desc));
                            writer.newLine();
                        }
                        LOG.info("Full event log dumped to: {}", dumpLogFile);
                    }
                }

                // Cleanup
                eventBus.shutdown();
                if (api != null)
                    api.stop();
                LOG.info("=== LoreWeaver Simulation Complete ===");
            }

        } catch (WorldFactoryException e) {
            LOG.error("World factory error: {}", e.getMessage(), e);
            System.exit(1);
        } catch (Exception e) {
            LOG.error("Fatal error: {}", e.getMessage(), e);
            System.exit(1);
        }
    }
}
