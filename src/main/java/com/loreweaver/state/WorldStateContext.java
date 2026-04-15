package com.loreweaver.state;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;
import com.loreweaver.event.EventPriority;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * FSM container managing world state transitions, state history, and modifier application.
 */
public class WorldStateContext {

    private static final Logger LOG = LoggerFactory.getLogger("SIMULATION");

    private final Map<String, WorldStateHandler> states;
    private WorldStateHandler currentState;
    private final List<StateTransitionRecord> transitionHistory;

    /**
     * A record of a state transition.
     */
    public record StateTransitionRecord(long tick, String fromState, String toState,
                                          String reason) {}

    /** Constructs a new WorldStateContext. */
    public WorldStateContext() {
        this.states = new HashMap<>();
        this.transitionHistory = new ArrayList<>();
    }

    /** Registers a world state handler. */
    public void registerState(WorldStateHandler handler) {
        states.put(handler.getStateId(), handler);
    }

    /** Sets the initial state without triggering enter/exit. */
    public void setInitialState(String stateId) {
        this.currentState = states.get(stateId);
        if (currentState != null) {
            LOG.info("World state initialized to: {}", currentState.getDisplayName());
        }
    }

    /**
     * Transitions to a new state, calling exit/enter hooks.
     *
     * @param newStateId the target state ID
     * @param tick       the current tick
     * @param reason     the reason for transition
     * @return the transition event, or null if transition failed
     */
    public WorldEvent transition(String newStateId, long tick, String reason) {
        WorldStateHandler newState = states.get(newStateId);
        if (newState == null || newState == currentState) return null;

        String oldStateId = currentState != null ? currentState.getStateId() : "none";
        LOG.info("World state transition: {} → {} (reason: {})",
                oldStateId, newStateId, reason);

        if (currentState != null) {
            currentState.onExit(null); // WorldStateView will be passed by engine
        }

        transitionHistory.add(new StateTransitionRecord(tick, oldStateId, newStateId, reason));
        currentState = newState;
        currentState.onEnter(null);

        return WorldEvent.builder(WorldEventType.WORLD_STATE_TRANSITION, tick)
                .priority(EventPriority.CRITICAL)
                .chronicleAnnotation("The world shifts from " + oldStateId + " to " + newStateId + ": " + reason)
                .payload(Map.of("from", oldStateId, "to", newStateId, "reason", reason))
                .build();
    }

    /**
     * Evaluates whether a transition should occur and executes it.
     *
     * @param world the current world state
     * @param tick  the current tick
     * @return the transition event, or null
     */
    public WorldEvent evaluateAndTransition(WorldStateView world, long tick) {
        if (currentState == null) return null;
        String targetState = currentState.evaluateTransition(world);
        if (targetState != null && !targetState.equals(currentState.getStateId())) {
            return transition(targetState, tick, "threshold condition met");
        }
        return null;
    }

    /** Returns global modifiers from the current state. */
    public Map<String, Double> getCurrentModifiers() {
        return currentState != null ? currentState.getGlobalModifiers() : Map.of();
    }

    /** Ticks the current state. */
    public List<WorldEvent> tickCurrentState(WorldStateView world) {
        return currentState != null ? currentState.onTick(world) : List.of();
    }

    // --- Getters ---
    public WorldStateHandler getCurrentState() { return currentState; }
    public String getCurrentStateId() { return currentState != null ? currentState.getStateId() : "none"; }
    public List<StateTransitionRecord> getTransitionHistory() { return List.copyOf(transitionHistory); }
    public Map<String, WorldStateHandler> getStates() { return Map.copyOf(states); }
}
