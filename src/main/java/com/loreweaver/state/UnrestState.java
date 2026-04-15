package com.loreweaver.state;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.event.WorldEvent;
import java.util.List;
import java.util.Map;

/** Unrest: civil disorder, reduced stability, increased combat. */
public class UnrestState implements WorldStateHandler {
    @Override public String getStateId() { return "UNREST"; }
    @Override public String getDisplayName() { return "Age of Unrest"; }
    @Override public Map<String, Double> getGlobalModifiers() {
        return Map.of("fertility", 0.7, "tradeMod", 0.6, "combatMod", 1.5, "diseaseMod", 1.2, "growthMod", 0.5);
    }
    @Override public List<WorldEvent> onTick(WorldStateView w) { return List.of(); }
    @Override public void onEnter(WorldStateView w) {}
    @Override public void onExit(WorldStateView w) {}
    @Override public String evaluateTransition(WorldStateView world) {
        if (world != null) {
            double conflict = world.getGlobalMetrics().getOrDefault("conflictIndex", 0.0);
            if (conflict > 70) return "WAR";
            if (conflict < 20) return "NORMAL";
        }
        return null;
    }
}
