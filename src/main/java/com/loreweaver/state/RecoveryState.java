package com.loreweaver.state;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.event.WorldEvent;
import java.util.List;
import java.util.Map;

/** Recovery: returning to normal after crisis. */
public class RecoveryState implements WorldStateHandler {
    @Override public String getStateId() { return "RECOVERY"; }
    @Override public String getDisplayName() { return "Age of Recovery"; }
    @Override public Map<String, Double> getGlobalModifiers() {
        return Map.of("fertility", 1.1, "tradeMod", 1.1, "combatMod", 0.8, "diseaseMod", 0.9, "growthMod", 1.2);
    }
    @Override public List<WorldEvent> onTick(WorldStateView w) { return List.of(); }
    @Override public void onEnter(WorldStateView w) {}
    @Override public void onExit(WorldStateView w) {}
    @Override public String evaluateTransition(WorldStateView world) {
        if (world != null) {
            double prosperity = world.getGlobalMetrics().getOrDefault("prosperity", 50.0);
            if (prosperity > 60) return "NORMAL";
        }
        return null;
    }
}
