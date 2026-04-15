package com.loreweaver.state;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.event.WorldEvent;
import java.util.List;
import java.util.Map;

/** Golden Age: boosted trade and growth, reduces combat tendency. */
public class GoldenAgeState implements WorldStateHandler {
    @Override public String getStateId() { return "GOLDEN_AGE"; }
    @Override public String getDisplayName() { return "The Golden Age"; }
    @Override public Map<String, Double> getGlobalModifiers() {
        return Map.of("fertility", 1.3, "tradeMod", 1.5, "combatMod", 0.6, "diseaseMod", 0.8, "growthMod", 1.5);
    }
    @Override public List<WorldEvent> onTick(WorldStateView w) { return List.of(); }
    @Override public void onEnter(WorldStateView w) {}
    @Override public void onExit(WorldStateView w) {}
    @Override public String evaluateTransition(WorldStateView world) {
        if (world != null) {
            double prosperity = world.getGlobalMetrics().getOrDefault("prosperity", 50.0);
            if (prosperity < 40) return "NORMAL";
            double conflict = world.getGlobalMetrics().getOrDefault("conflictIndex", 0.0);
            if (conflict > 60) return "WAR";
        }
        return null;
    }
}
