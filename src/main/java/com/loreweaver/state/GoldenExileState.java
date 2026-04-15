package com.loreweaver.state;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.event.WorldEvent;

import java.util.List;
import java.util.Map;

/**
 * GoldenExileState — a period of factional hegemony where one dominant power
 * suppresses all rivals through economic and military dominance.
 *
 * <p><strong>Design Pattern:</strong> Implements {@link WorldStateHandler} as part of the
 * FSM (Finite State Machine) world state system managed by
 * {@link WorldStateContext}.</p>
 *
 * <h3>Global Modifiers</h3>
 * <ul>
 *   <li>{@code fertility} × 0.8 — reduced population growth under oppression</li>
 *   <li>{@code tradeMod} × 0.5 — trade severely restricted for non-dominant factions</li>
 *   <li>{@code combatMod} × 1.3 — elevated tensions and frequent skirmishes</li>
 *   <li>{@code diseaseMod} × 1.1 — marginalized populations suffer higher disease rates</li>
 *   <li>{@code growthMod} × 0.6 — economic growth stunted for minority factions</li>
 * </ul>
 *
 * <h3>Transition Conditions</h3>
 * <ul>
 *   <li>→ {@code UNREST}: when {@code conflictIndex > 60} (oppressed factions revolt)</li>
 *   <li>→ {@code RECOVERY}: when {@code prosperity < 40} (hegemony collapses)</li>
 * </ul>
 *
 * @see WorldStateContext
 * @see WorldStateHandler
 * @see NormalState
 */
public class GoldenExileState implements WorldStateHandler {

    /** {@inheritDoc} */
    @Override public String getStateId() { return "GOLDEN_EXILE"; }

    /** {@inheritDoc} */
    @Override public String getDisplayName() { return "Age of the Golden Exile"; }

    /**
     * Returns global modifiers that suppress non-dominant factions.
     *
     * @return an unmodifiable map of modifier names to multiplier values
     */
    @Override public Map<String, Double> getGlobalModifiers() {
        return Map.of(
                "fertility", 0.8,
                "tradeMod", 0.5,
                "combatMod", 1.3,
                "diseaseMod", 1.1,
                "growthMod", 0.6
        );
    }

    /** {@inheritDoc} — no per-tick events in this state. */
    @Override public List<WorldEvent> onTick(WorldStateView w) { return List.of(); }

    /** {@inheritDoc} */
    @Override public void onEnter(WorldStateView w) {}

    /** {@inheritDoc} */
    @Override public void onExit(WorldStateView w) {}

    /**
     * Evaluates whether the golden exile should end.
     *
     * <p>Transitions to {@code UNREST} if conflict exceeds 60 (revolution),
     * or to {@code RECOVERY} if prosperity drops below 40 (collapse).</p>
     *
     * @param world the current world state view
     * @return the target state ID, or {@code null} to remain in this state
     */
    @Override public String evaluateTransition(WorldStateView world) {
        if (world != null) {
            Map<String, Double> metrics = world.getGlobalMetrics();
            double conflict = metrics.getOrDefault("conflictIndex", 0.0);
            double prosperity = metrics.getOrDefault("prosperity", 50.0);
            if (conflict > 60) return "UNREST";
            if (prosperity < 40) return "RECOVERY";
        }
        return null;
    }
}
