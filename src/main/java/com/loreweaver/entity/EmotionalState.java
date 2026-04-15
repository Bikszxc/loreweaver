package com.loreweaver.entity;

import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;

import java.util.Map;

/**
 * Inner Finite State Machine managing an entity's emotional state.
 *
 * <p><strong>Design Pattern</strong>: State Pattern — each emotional state defines
 * a set of modifier values that influence strategy decision weights. Transitions are
 * triggered by the types of {@link WorldEvent}s received into the entity's memory.</p>
 *
 * <p>The emotional state also maintains an {@code intensity} value (0.0–1.0) that
 * decays over time, representing how strongly the emotion is currently felt.</p>
 *
 * @see Entity#tick(com.loreweaver.core.WorldStateView)
 */
public class EmotionalState {

    /**
     * The possible emotional states an entity can be in.
     */
    public enum State {
        CONTENT,
        HAPPY,
        GRIEVING,
        ENRAGED,
        FEARFUL,
        HOPEFUL,
        DESPAIRING,
        MANIC
    }

    private static final double DECAY_RATE = 0.05;
    private static final double MIN_INTENSITY = 0.0;
    private static final double MAX_INTENSITY = 1.0;

    private State currentState;
    private double intensity;

    /**
     * Constructs a new EmotionalState with the default state of CONTENT.
     */
    public EmotionalState() {
        this.currentState = State.CONTENT;
        this.intensity = 0.3;
    }

    /**
     * Constructs a new EmotionalState with the specified initial state and intensity.
     *
     * @param initialState    the starting emotional state
     * @param initialIntensity the starting intensity (0.0–1.0)
     */
    public EmotionalState(State initialState, double initialIntensity) {
        this.currentState = initialState;
        this.intensity = clamp(initialIntensity);
    }

    /**
     * Processes a received event and potentially transitions the emotional state.
     *
     * <p>Transitions are determined by the event type. For example, witnessing
     * an ENTITY_DEATH of a loved one triggers GRIEVING, while surviving combat
     * might trigger HOPEFUL or MANIC.</p>
     *
     * @param event the world event that may trigger a state transition
     */
    public void processEvent(WorldEvent event) {
        WorldEventType type = event.getType();
        switch (type) {
            case ENTITY_DEATH -> {
                transitionTo(State.GRIEVING, 0.9);
            }
            case COMBAT_INITIATED -> {
                if (currentState == State.FEARFUL) {
                    boostIntensity(0.3);
                } else {
                    transitionTo(State.ENRAGED, 0.7);
                }
            }
            case COMBAT_RESOLVED -> {
                if (currentState == State.ENRAGED) {
                    transitionTo(State.CONTENT, 0.5);
                }
            }
            case BETRAYAL -> {
                transitionTo(State.ENRAGED, 0.95);
            }
            case ALLIANCE_FORMED, PEACE_SIGNED -> {
                transitionTo(State.HOPEFUL, 0.6);
            }
            case TRADE_COMPLETED -> {
                if (currentState != State.GRIEVING && currentState != State.ENRAGED) {
                    transitionTo(State.HAPPY, 0.4);
                }
            }
            case FAMINE_STARTED, PLAGUE_OUTBREAK -> {
                transitionTo(State.FEARFUL, 0.8);
            }
            case AMBITION_ACHIEVED -> {
                transitionTo(State.HAPPY, 1.0);
            }
            case AMBITION_FAILED -> {
                transitionTo(State.DESPAIRING, 0.85);
            }
            case PROPHECY_ISSUED -> {
                transitionTo(State.HOPEFUL, 0.7);
            }
            case NATURAL_DISASTER, ECOSYSTEM_COLLAPSE -> {
                transitionTo(State.FEARFUL, 0.9);
            }
            case ARTIFACT_ACTIVATED, LEGEND_BORN -> {
                transitionTo(State.MANIC, 0.8);
            }
            case PUNISHMENT_EXECUTED -> {
                transitionTo(State.DESPAIRING, 0.8);
            }
            default -> {
                // Minor events slightly boost intensity of current state
                boostIntensity(0.05);
            }
        }
    }

    /**
     * Decays the emotional intensity over time, potentially returning to CONTENT.
     *
     * <p>Called once per tick in the entity's tick cycle.</p>
     */
    public void decay() {
        intensity = Math.max(MIN_INTENSITY, intensity - DECAY_RATE);
        if (intensity <= 0.1 && currentState != State.CONTENT) {
            currentState = State.CONTENT;
            intensity = 0.3;
        }
    }

    /**
     * Returns modifier values that affect strategy decision weights based on the current
     * emotional state and intensity.
     *
     * <p>For example, ENRAGED increases combat action weights, while FEARFUL increases
     * flee action weights.</p>
     *
     * @return a map of strategy modifier names to modifier values
     */
    public Map<String, Double> getStrategyModifiers() {
        double mod = intensity;
        return switch (currentState) {
            case CONTENT -> Map.of(
                    "combat", 1.0, "diplomacy", 1.0, "trade", 1.0, "flee", 1.0
            );
            case HAPPY -> Map.of(
                    "combat", 1.0 - mod * 0.2, "diplomacy", 1.0 + mod * 0.4,
                    "trade", 1.0 + mod * 0.3, "flee", 1.0
            );
            case GRIEVING -> Map.of(
                    "combat", 1.0 - mod * 0.3, "diplomacy", 1.0 - mod * 0.2,
                    "trade", 1.0 - mod * 0.5, "flee", 1.0 + mod * 0.2
            );
            case ENRAGED -> Map.of(
                    "combat", 1.0 + mod * 0.8, "diplomacy", 1.0 - mod * 0.6,
                    "trade", 1.0 - mod * 0.4, "flee", 1.0 - mod * 0.7
            );
            case FEARFUL -> Map.of(
                    "combat", 1.0 - mod * 0.5, "diplomacy", 1.0 + mod * 0.2,
                    "trade", 1.0 - mod * 0.3, "flee", 1.0 + mod * 0.9
            );
            case HOPEFUL -> Map.of(
                    "combat", 1.0, "diplomacy", 1.0 + mod * 0.5,
                    "trade", 1.0 + mod * 0.4, "flee", 1.0 - mod * 0.3
            );
            case DESPAIRING -> Map.of(
                    "combat", 1.0 - mod * 0.4, "diplomacy", 1.0 - mod * 0.3,
                    "trade", 1.0 - mod * 0.5, "flee", 1.0 + mod * 0.4
            );
            case MANIC -> Map.of(
                    "combat", 1.0 + mod * 0.5, "diplomacy", 1.0 + mod * 0.3,
                    "trade", 1.0 + mod * 0.5, "flee", 1.0 - mod * 0.5
            );
        };
    }

    private void transitionTo(State newState, double newIntensity) {
        this.currentState = newState;
        this.intensity = clamp(newIntensity);
    }

    private void boostIntensity(double amount) {
        this.intensity = clamp(this.intensity + amount);
    }

    private static double clamp(double value) {
        return Math.max(MIN_INTENSITY, Math.min(MAX_INTENSITY, value));
    }

    /**
     * Returns the current emotional state.
     *
     * @return the current state
     */
    public State getCurrentState() {
        return currentState;
    }

    /**
     * Returns the current emotional intensity (0.0–1.0).
     *
     * @return the intensity value
     */
    public double getIntensity() {
        return intensity;
    }

    /**
     * Creates a deep copy of this emotional state.
     *
     * @return a new EmotionalState with identical values
     */
    public EmotionalState copy() {
        return new EmotionalState(currentState, intensity);
    }

    @Override
    public String toString() {
        return "%s(%.2f)".formatted(currentState, intensity);
    }
}
