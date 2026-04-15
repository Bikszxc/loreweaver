package com.loreweaver.state;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.event.WorldEvent;
import java.util.List;
import java.util.Map;

/** Famine: reduced fertility and growth, increased disease. */
public class FamineState implements WorldStateHandler {
    @Override public String getStateId() { return "FAMINE"; }
    @Override public String getDisplayName() { return "The Great Famine"; }
    @Override public Map<String, Double> getGlobalModifiers() {
        return Map.of("fertility", 0.3, "tradeMod", 0.7, "combatMod", 1.2, "diseaseMod", 1.5, "growthMod", 0.2);
    }
    @Override public List<WorldEvent> onTick(WorldStateView w) { return List.of(); }
    @Override public void onEnter(WorldStateView w) {}
    @Override public void onExit(WorldStateView w) {}
    @Override public String evaluateTransition(WorldStateView world) {
        if (world != null) {
            double hunger = world.getGlobalMetrics().getOrDefault("hungerIndex", 0.0);
            if (hunger < 30) return "RECOVERY";
        }
        return null;
    }
}
