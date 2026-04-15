package com.loreweaver.factory;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.loreweaver.core.SimulationConfig;
import com.loreweaver.core.WorldContext;
import com.loreweaver.entity.*;
import com.loreweaver.event.EventBus;
import com.loreweaver.social.Faction;
import com.loreweaver.social.Ideology;
import com.loreweaver.social.SocialGraph;
import com.loreweaver.state.*;
import com.loreweaver.strategy.*;
import com.loreweaver.world.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Reflection-style factory that inflates a full simulation from a JSON config.
 *
 * <p>Pipeline: parse → resolve → instantiate → configure → decorate → register → wire.</p>
 */
public class WorldFactory {

    private static final Logger LOG = LoggerFactory.getLogger("SIMULATION");
    private static final Gson GSON = new Gson();
    private static final Random RNG = new Random();
    private static final Map<String, Class<? extends DecisionStrategy>> STRATEGY_MAP = new HashMap<>();

    static {
        STRATEGY_MAP.put("greedy_merchant", GreedyMerchantStrategy.class);
        STRATEGY_MAP.put("survivalist", SurvivalistStrategy.class);
        STRATEGY_MAP.put("warchief", WarchiefStrategy.class);
        STRATEGY_MAP.put("diplomat", DiplomatStrategy.class);
        STRATEGY_MAP.put("scavenger", ScavengerStrategy.class);
        STRATEGY_MAP.put("scholar", ScholarStrategy.class);
        STRATEGY_MAP.put("prophet", ProphetStrategy.class);
        STRATEGY_MAP.put("spy", SpyStrategy.class);
        STRATEGY_MAP.put("nomad", NomadStrategy.class);
        STRATEGY_MAP.put("regent", RegentStrategy.class);
        STRATEGY_MAP.put("vendetta", VendettaStrategy.class);
        STRATEGY_MAP.put("cyberpunk_hacker", CyberpunkHackerStrategy.class);
        STRATEGY_MAP.put("predator", PredatorStrategy.class);
        STRATEGY_MAP.put("prey", PreyStrategy.class);
        STRATEGY_MAP.put("adaptive", AdaptiveStrategy.class);
    }

    /**
     * Creates a full simulation world from a JSON config file.
     *
     * @param configPath path to the JSON configuration
     * @return a fully wired WorldContext
     * @throws WorldFactoryException if the config is invalid
     */
    public static WorldContext createFromFile(Path configPath) throws WorldFactoryException {
        try {
            String json = Files.readString(configPath, StandardCharsets.UTF_8);
            return createFromJson(json);
        } catch (IOException e) {
            throw new WorldFactoryException("Failed to read config file: " + configPath, e);
        }
    }

    /**
     * Creates a full simulation world from a JSON config on the classpath.
     *
     * @param resourceName classpath resource name
     * @return a fully wired WorldContext
     * @throws WorldFactoryException if the config is invalid
     */
    public static WorldContext createFromResource(String resourceName) throws WorldFactoryException {
        try (Reader reader = new InputStreamReader(
                WorldFactory.class.getClassLoader().getResourceAsStream(resourceName),
                StandardCharsets.UTF_8)) {
            JsonObject config = GSON.fromJson(reader, JsonObject.class);
            return buildWorld(config);
        } catch (Exception e) {
            throw new WorldFactoryException("Failed to load resource: " + resourceName, e);
        }
    }

    /**
     * Creates a full simulation world from a JSON string.
     */
    public static WorldContext createFromJson(String json) throws WorldFactoryException {
        JsonObject config = GSON.fromJson(json, JsonObject.class);
        return buildWorld(config);
    }

    private static WorldContext buildWorld(JsonObject config) throws WorldFactoryException {
        LOG.info("=== WorldFactory: Building world from config ===");

        // 1. Create subsystems
        CalendarSystem calendar = new CalendarSystem();
        EconomyModel economy = new EconomyModel();
        RegionMap regionMap = new RegionMap();
        SocialGraph socialGraph = new SocialGraph();

        // 2. Parse regions
        if (config.has("regions")) {
            JsonArray regions = config.getAsJsonArray("regions");
            for (JsonElement elem : regions) {
                JsonObject rObj = elem.getAsJsonObject();
                String id = rObj.get("id").getAsString();
                String name = rObj.get("name").getAsString();
                TerrainType terrain = TerrainType.valueOf(
                        rObj.has("terrain") ? rObj.get("terrain").getAsString().toUpperCase() : "PLAINS");
                Region region = new Region(id, name, terrain);
                regionMap.addRegion(region);
            }
            // Connect adjacencies
            for (JsonElement elem : regions) {
                JsonObject rObj = elem.getAsJsonObject();
                if (rObj.has("adjacent")) {
                    String id = rObj.get("id").getAsString();
                    for (JsonElement adj : rObj.getAsJsonArray("adjacent")) {
                        regionMap.connect(id, adj.getAsString());
                    }
                }
            }
        }

        // 3. Build WorldContext
        WorldContext context = new WorldContext(regionMap, calendar, economy, socialGraph);

        // 4. Parse entities
        if (config.has("entities")) {
            JsonArray entities = config.getAsJsonArray("entities");
            for (JsonElement elem : entities) {
                JsonObject eObj = elem.getAsJsonObject();
                Entity entity = createEntity(eObj);
                if (entity != null) {
                    context.registerEntity(entity);
                }
            }
        }

        // 5. Parse factions (registered but not wired to context for now)
        if (config.has("factions")) {
            for (JsonElement elem : config.getAsJsonArray("factions")) {
                JsonObject fObj = elem.getAsJsonObject();
                String fId = fObj.get("id").getAsString();
                String fName = fObj.get("name").getAsString();
                Faction.HierarchyStructure hierarchy = Faction.HierarchyStructure.valueOf(
                        fObj.has("hierarchy") ? fObj.get("hierarchy").getAsString().toUpperCase() : "MONARCHY");
                Ideology ideology = new Ideology();
                Faction faction = new Faction(fId, fName, hierarchy,
                        Faction.SuccessionRule.HEREDITARY, ideology);
                // Wire members
                if (fObj.has("member_ids")) {
                    for (JsonElement mId : fObj.getAsJsonArray("member_ids")) {
                        faction.addMember(mId.getAsString());
                    }
                }
                LOG.info("Faction created: {} ({})", fName, hierarchy);
            }
        }

        LOG.info("=== WorldFactory: World built ({} regions, {} entities) ===",
                regionMap.getRegionCount(), context.getAllEntities().size());

        return context;
    }

    private static Entity createEntity(JsonObject eObj) throws WorldFactoryException {
        String type = eObj.get("type").getAsString();
        String name = eObj.get("name").getAsString();
        String regionId = eObj.has("region_id") ? eObj.get("region_id").getAsString() : "default";

        Entity entity = switch (type) {
            case "npc" -> {
                String role = eObj.has("role") ? eObj.get("role").getAsString() : "commoner";
                NPC npc = new NPC(name, role, regionId,
                        parseAttributes(eObj), new BeliefSystem());
                // Randomize Big Five personality traits for emergent behavior diversity
                npc.getPsychProfile().initializeRandom(RNG);
                yield npc;
            }
            case "settlement" -> {
                int pop = eObj.has("population") ? eObj.get("population").getAsInt() : 100;
                int maxPop = eObj.has("max_population") ? eObj.get("max_population").getAsInt() : 500;
                yield new Settlement(name, regionId, pop, maxPop);
            }
            case "resource_node" -> {
                String resType = eObj.has("resource_type") ? eObj.get("resource_type").getAsString() : "food";
                double maxYield = eObj.has("max_yield") ? eObj.get("max_yield").getAsDouble() : 100;
                yield new ResourceNode(name, regionId, resType, maxYield, 1.0, 10.0);
            }
            case "artifact" -> {
                String artClass = eObj.has("artifact_class") ? eObj.get("artifact_class").getAsString() : "relic";
                boolean cursed = eObj.has("cursed") && eObj.get("cursed").getAsBoolean();
                boolean legendary = eObj.has("legendary") && eObj.get("legendary").getAsBoolean();
                yield new ArtifactEntity(name, regionId, artClass, cursed, legendary);
            }
            case "wildlife" -> {
                String species = eObj.has("species") ? eObj.get("species").getAsString() : "wolf";
                boolean isPredator = eObj.has("predator") && eObj.get("predator").getAsBoolean();
                int packSize = eObj.has("pack_size") ? eObj.get("pack_size").getAsInt() : 5;
                yield new WildlifeEntity(name, species, regionId, isPredator, packSize);
            }
            default -> throw new WorldFactoryException("Unknown entity type: " + type);
        };

        // Apply strategy
        if (eObj.has("strategy")) {
            String strategyKey = eObj.get("strategy").getAsString();
            Class<? extends DecisionStrategy> stratClass = STRATEGY_MAP.get(strategyKey);
            if (stratClass != null) {
                try {
                    entity.setStrategy(stratClass.getDeclaredConstructor().newInstance());
                } catch (Exception e) {
                    LOG.warn("Failed to instantiate strategy {}: {}", strategyKey, e.getMessage());
                }
            }
        }

        return entity;
    }

    private static EntityAttributes parseAttributes(JsonObject eObj) {
        if (eObj.has("attributes")) {
            JsonObject a = eObj.getAsJsonObject("attributes");
            return new EntityAttributes(
                    a.has("strength") ? a.get("strength").getAsInt() : 50,
                    a.has("speed") ? a.get("speed").getAsInt() : 50,
                    a.has("perception") ? a.get("perception").getAsInt() : 50,
                    a.has("intelligence") ? a.get("intelligence").getAsInt() : 50,
                    a.has("charisma") ? a.get("charisma").getAsInt() : 50,
                    a.has("endurance") ? a.get("endurance").getAsInt() : 50,
                    a.has("magic") ? a.get("magic").getAsInt() : 0
            );
        }
        return new EntityAttributes(50, 50, 50, 50, 50, 50, 0);
    }
}
