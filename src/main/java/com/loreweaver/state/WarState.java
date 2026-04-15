package com.loreweaver.state;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.event.WorldEvent;
import java.util.List;
import java.util.Map;

/** War: boosted combat, reduced trade and growth. */
public class WarState implements WorldStateHandler {
    @Override public String getStateId() { return "WAR"; }
    @Override public String getDisplayName() { return "Age of War"; }
    @Override public Map<String, Double> getGlobalModifiers() {
        return Map.of("fertility", 0.5, "tradeMod", 0.4, "combatMod", 2.0, "diseaseMod", 1.3, "growthMod", 0.3);
    }
    @Override public List<WorldEvent> onTick(WorldStateView w) { return List.of(); }
    @Override public void onEnter(WorldStateView w) {}
    @Override public void onExit(WorldStateView w) {}
    @Override public String evaluateTransition(WorldStateView world) {
        if (world != null) {
            double conflict = world.getGlobalMetrics().getOrDefault("conflictIndex", 0.0);
            if (conflict < 40) return "RECOVERY";
        }
        return null;
    }
}
