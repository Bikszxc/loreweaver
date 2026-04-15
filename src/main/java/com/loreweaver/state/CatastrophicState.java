package com.loreweaver.state;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.event.WorldEvent;
import java.util.List;
import java.util.Map;

/** Dragon Raid / Corporate War: genre-flexible catastrophic state. */
public class CatastrophicState implements WorldStateHandler {
    @Override public String getStateId() { return "CATASTROPHIC"; }
    @Override public String getDisplayName() { return "Age of Catastrophe"; }
    @Override public Map<String, Double> getGlobalModifiers() {
        return Map.of("fertility", 0.2, "tradeMod", 0.2, "combatMod", 2.5, "diseaseMod", 2.0, "growthMod", 0.1);
    }
    @Override public List<WorldEvent> onTick(WorldStateView w) { return List.of(); }
    @Override public void onEnter(WorldStateView w) {}
    @Override public void onExit(WorldStateView w) {}
    @Override public String evaluateTransition(WorldStateView world) {
        if (world != null) {
            double destruction = world.getGlobalMetrics().getOrDefault("destructionIndex", 0.0);
            if (destruction < 15) return "RECOVERY";
        }
        return null;
    }
}
