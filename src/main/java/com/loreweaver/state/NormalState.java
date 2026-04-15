package com.loreweaver.state;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.event.WorldEvent;

import java.util.List;
import java.util.Map;

/** Normal state: balanced modifiers, transitions to War/Famine/Plague under threshold conditions. */
public class NormalState implements WorldStateHandler {
    @Override public String getStateId() { return "NORMAL"; }
    @Override public String getDisplayName() { return "Age of Balance"; }
    @Override public Map<String, Double> getGlobalModifiers() {
        return Map.of("fertility", 1.0, "tradeMod", 1.0, "combatMod", 1.0, "diseaseMod", 1.0, "growthMod", 1.0);
    }
    @Override public List<WorldEvent> onTick(WorldStateView world) { return List.of(); }
    @Override public void onEnter(WorldStateView world) {}
    @Override public void onExit(WorldStateView world) {}
    @Override public String evaluateTransition(WorldStateView world) {
        if (world != null) {
            Map<String, Double> metrics = world.getGlobalMetrics();
            double conflict = metrics.getOrDefault("conflictIndex", 0.0);
            double hunger = metrics.getOrDefault("hungerIndex", 0.0);
            double disease = metrics.getOrDefault("diseaseIndex", 0.0);
            if (conflict > 70) return "WAR";
            if (hunger > 70) return "FAMINE";
            if (disease > 60) return "PLAGUE";
            double prosperity = metrics.getOrDefault("prosperity", 50.0);
            if (prosperity > 80) return "GOLDEN_AGE";
        }
        return null;
    }
}
