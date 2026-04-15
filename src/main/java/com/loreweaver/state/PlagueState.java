package com.loreweaver.state;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.event.WorldEvent;
import java.util.List;
import java.util.Map;

/** Plague: devastating disease, reduced everything. */
public class PlagueState implements WorldStateHandler {
    @Override public String getStateId() { return "PLAGUE"; }
    @Override public String getDisplayName() { return "The Great Plague"; }
    @Override public Map<String, Double> getGlobalModifiers() {
        return Map.of("fertility", 0.4, "tradeMod", 0.3, "combatMod", 0.7, "diseaseMod", 3.0, "growthMod", 0.1);
    }
    @Override public List<WorldEvent> onTick(WorldStateView w) { return List.of(); }
    @Override public void onEnter(WorldStateView w) {}
    @Override public void onExit(WorldStateView w) {}
    @Override public String evaluateTransition(WorldStateView world) {
        if (world != null) {
            double disease = world.getGlobalMetrics().getOrDefault("diseaseIndex", 0.0);
            if (disease < 20) return "RECOVERY";
        }
        return null;
    }
}
