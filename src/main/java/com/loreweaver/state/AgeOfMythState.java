package com.loreweaver.state;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.event.WorldEvent;
import java.util.List;
import java.util.Map;

/** Age of Myth: heightened magic, legends born frequently. */
public class AgeOfMythState implements WorldStateHandler {
    @Override public String getStateId() { return "AGE_OF_MYTH"; }
    @Override public String getDisplayName() { return "The Age of Myth"; }
    @Override public Map<String, Double> getGlobalModifiers() {
        return Map.of("fertility", 1.0, "tradeMod", 1.0, "combatMod", 1.2, "diseaseMod", 0.5, "growthMod", 1.0);
    }
    @Override public List<WorldEvent> onTick(WorldStateView w) { return List.of(); }
    @Override public void onEnter(WorldStateView w) {}
    @Override public void onExit(WorldStateView w) {}
    @Override public String evaluateTransition(WorldStateView world) {
        if (world != null) {
            double magic = world.getGlobalMetrics().getOrDefault("magicIndex", 0.0);
            if (magic < 30) return "NORMAL";
        }
        return null;
    }
}
