package com.loreweaver.entity;

import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Models an entity's psychological profile using the Big Five personality model,
 * with a trauma system that permanently modifies behavior.
 *
 * <p>Each Big Five trait ranges from {@code -1.0} to {@code 1.0}. Critical events
 * add {@link TraumaRecord}s that permanently shift trait values and can trigger
 * {@link MentalCondition} flags that apply permanent strategy weight overrides.</p>
 *
 * @see Entity
 * @see com.loreweaver.strategy.DecisionStrategy
 */
public class PsychologicalProfile {

    /**
     * Mental conditions that can be triggered by accumulated trauma.
     * Each condition permanently affects strategy weight calculations.
     */
    public enum MentalCondition {
        /** Reduces trust in all relationships; increases betrayal detection rate */
        PARANOID,
        /** Reduces motivation for all actions; biases toward inaction */
        DEPRESSED,
        /** Boosts ideology-related actions; overrides rational cost-benefit analysis */
        FANATICAL,
        /** Single-target fixation; overrides strategy with pursuit behavior */
        OBSESSED
    }

    /**
     * A record of a traumatic event that permanently modifies personality traits.
     *
     * @param tick           the tick when the trauma occurred
     * @param eventType      the type of event that caused the trauma
     * @param description    human-readable description for the Chronicle
     * @param traitDeltas    the permanent shifts to Big Five values
     * @param relatedEntityId the entity involved in the traumatic event, if any
     */
    public record TraumaRecord(
            long tick,
            WorldEventType eventType,
            String description,
            Map<String, Double> traitDeltas,
            String relatedEntityId
    ) {}

    // Big Five personality traits (-1.0 to 1.0)
    private double openness;
    private double conscientiousness;
    private double extraversion;
    private double agreeableness;
    private double neuroticism;

    private final List<TraumaRecord> traumaEvents;
    private final Set<MentalCondition> mentalStateFlags;

    // Thresholds for triggering mental conditions
    private static final double PARANOID_THRESHOLD = -0.7; // low agreeableness + high neuroticism
    private static final double DEPRESSED_THRESHOLD = -0.8; // low extraversion
    private static final double FANATICAL_THRESHOLD = -0.8; // low openness + high conscientiousness
    private static final int TRAUMA_COUNT_THRESHOLD = 3;

    /**
     * Constructs a new psychological profile with specified Big Five values.
     *
     * @param openness          openness to experience (-1.0 to 1.0)
     * @param conscientiousness conscientiousness (-1.0 to 1.0)
     * @param extraversion      extraversion (-1.0 to 1.0)
     * @param agreeableness     agreeableness (-1.0 to 1.0)
     * @param neuroticism       neuroticism (-1.0 to 1.0)
     */
    public PsychologicalProfile(double openness, double conscientiousness,
                                 double extraversion, double agreeableness,
                                 double neuroticism) {
        this.openness = clamp(openness);
        this.conscientiousness = clamp(conscientiousness);
        this.extraversion = clamp(extraversion);
        this.agreeableness = clamp(agreeableness);
        this.neuroticism = clamp(neuroticism);
        this.traumaEvents = new ArrayList<>();
        this.mentalStateFlags = EnumSet.noneOf(MentalCondition.class);
    }

    /**
     * Randomizes the Big Five personality traits using a Gaussian distribution.
     * Mean = 0, StdDev = 0.5, clamped to [-1.0, 1.0].
     *
     * @param rng the random number generator to use
     */
    public void initializeRandom(java.util.Random rng) {
        this.openness = clamp(rng.nextGaussian() * 0.5);
        this.conscientiousness = clamp(rng.nextGaussian() * 0.5);
        this.extraversion = clamp(rng.nextGaussian() * 0.5);
        this.agreeableness = clamp(rng.nextGaussian() * 0.5);
        this.neuroticism = clamp(rng.nextGaussian() * 0.5);
    }

    /**
     * Processes a critical event as a potential trauma source.
     *
     * <p>Only specific critical event types (ENTITY_DEATH of loved one, BETRAYAL,
     * etc.) produce TraumaRecords that permanently shift Big Five values.</p>
     *
     * @param event           the traumatic event
     * @param relatedEntityId the ID of the entity related to the trauma
     */
    public void processTrauma(WorldEvent event, String relatedEntityId) {
        Map<String, Double> deltas = computeTraumaDeltas(event.getType());
        if (deltas.isEmpty()) {
            return;
        }

        String description = switch (event.getType()) {
            case ENTITY_DEATH -> "Witnessed/experienced death of " + relatedEntityId;
            case BETRAYAL -> "Betrayed by " + relatedEntityId;
            case COMBAT_RESOLVED -> "Survived lethal combat";
            case FAMINE_STARTED -> "Experienced onset of famine";
            case PLAGUE_OUTBREAK -> "Experienced plague outbreak";
            case AMBITION_FAILED -> "Failed life ambition";
            case FACTION_SCHISM -> "Experienced faction betrayal";
            default -> "Traumatic event: " + event.getType();
        };

        TraumaRecord trauma = new TraumaRecord(
                event.getTick(), event.getType(), description, deltas, relatedEntityId
        );
        traumaEvents.add(trauma);

        // Apply permanent Big Five shifts
        for (Map.Entry<String, Double> entry : deltas.entrySet()) {
            applyTraitDelta(entry.getKey(), entry.getValue());
        }

        // Check if accumulated trauma triggers mental conditions
        evaluateMentalConditions();
    }

    /**
     * Computes the Big Five trait deltas caused by a specific event type.
     */
    private Map<String, Double> computeTraumaDeltas(WorldEventType eventType) {
        Map<String, Double> deltas = new HashMap<>();
        switch (eventType) {
            case ENTITY_DEATH -> {
                deltas.put("neuroticism", 0.15);
                deltas.put("extraversion", -0.1);
                deltas.put("agreeableness", -0.05);
            }
            case BETRAYAL -> {
                deltas.put("agreeableness", -0.2);
                deltas.put("neuroticism", 0.15);
                deltas.put("openness", -0.1);
            }
            case COMBAT_RESOLVED -> {
                deltas.put("neuroticism", 0.1);
                deltas.put("conscientiousness", 0.05);
            }
            case FAMINE_STARTED, PLAGUE_OUTBREAK -> {
                deltas.put("neuroticism", 0.1);
                deltas.put("openness", -0.05);
            }
            case AMBITION_FAILED -> {
                deltas.put("extraversion", -0.15);
                deltas.put("conscientiousness", -0.1);
                deltas.put("neuroticism", 0.2);
            }
            case FACTION_SCHISM -> {
                deltas.put("agreeableness", -0.1);
                deltas.put("conscientiousness", 0.05);
            }
            default -> {
                // Not a trauma-producing event type
            }
        }
        return deltas;
    }

    private void applyTraitDelta(String traitName, double delta) {
        switch (traitName) {
            case "openness" -> openness = clamp(openness + delta);
            case "conscientiousness" -> conscientiousness = clamp(conscientiousness + delta);
            case "extraversion" -> extraversion = clamp(extraversion + delta);
            case "agreeableness" -> agreeableness = clamp(agreeableness + delta);
            case "neuroticism" -> neuroticism = clamp(neuroticism + delta);
        }
    }

    /**
     * Evaluates whether accumulated trauma should trigger mental conditions.
     */
    private void evaluateMentalConditions() {
        if (agreeableness < PARANOID_THRESHOLD && neuroticism > 0.5) {
            mentalStateFlags.add(MentalCondition.PARANOID);
        }
        if (extraversion < DEPRESSED_THRESHOLD && traumaEvents.size() >= TRAUMA_COUNT_THRESHOLD) {
            mentalStateFlags.add(MentalCondition.DEPRESSED);
        }
        if (openness < FANATICAL_THRESHOLD && conscientiousness > 0.5) {
            mentalStateFlags.add(MentalCondition.FANATICAL);
        }
        // OBSESSED is set externally by specific game logic (e.g., VendettaStrategy adoption)
    }

    /**
     * Returns strategy weight overrides caused by active mental conditions.
     *
     * @return a map of strategy modifier names to override multipliers
     */
    public Map<String, Double> getMentalConditionModifiers() {
        Map<String, Double> modifiers = new HashMap<>();
        for (MentalCondition condition : mentalStateFlags) {
            switch (condition) {
                case PARANOID -> {
                    modifiers.merge("trust_modifier", -0.5, Double::sum);
                    modifiers.merge("betrayal_detection", 0.4, Double::sum);
                    modifiers.merge("diplomacy", -0.3, Double::sum);
                }
                case DEPRESSED -> {
                    modifiers.merge("action_motivation", -0.4, Double::sum);
                    modifiers.merge("combat", -0.3, Double::sum);
                    modifiers.merge("trade", -0.2, Double::sum);
                }
                case FANATICAL -> {
                    modifiers.merge("ideology_actions", 0.8, Double::sum);
                    modifiers.merge("diplomacy", -0.4, Double::sum);
                    modifiers.merge("recruit", 0.5, Double::sum);
                }
                case OBSESSED -> {
                    modifiers.merge("pursue_target", 1.0, Double::sum);
                    modifiers.merge("flee", -0.8, Double::sum);
                }
            }
        }
        return modifiers;
    }

    /**
     * Adds a mental condition flag to this entity.
     *
     * @param condition the mental condition to add
     */
    public void addMentalCondition(MentalCondition condition) {
        mentalStateFlags.add(condition);
    }

    /**
     * Creates a deep copy of this profile.
     *
     * @return a new PsychologicalProfile with identical values
     */
    public PsychologicalProfile copy() {
        PsychologicalProfile copy = new PsychologicalProfile(
                openness, conscientiousness, extraversion, agreeableness, neuroticism
        );
        copy.traumaEvents.addAll(this.traumaEvents);
        copy.mentalStateFlags.addAll(this.mentalStateFlags);
        return copy;
    }

    private static double clamp(double value) {
        return Math.max(-1.0, Math.min(1.0, value));
    }

    // --- Getters ---

    public double getOpenness() { return openness; }
    public double getConscientiousness() { return conscientiousness; }
    public double getExtraversion() { return extraversion; }
    public double getAgreeableness() { return agreeableness; }
    public double getNeuroticism() { return neuroticism; }
    public List<TraumaRecord> getTraumaEvents() { return Collections.unmodifiableList(traumaEvents); }
    public Set<MentalCondition> getMentalStateFlags() { return Collections.unmodifiableSet(mentalStateFlags); }

    @Override
    public String toString() {
        return "PsychProfile{O=%.2f, C=%.2f, E=%.2f, A=%.2f, N=%.2f, traumas=%d, conditions=%s}"
                .formatted(openness, conscientiousness, extraversion, agreeableness,
                        neuroticism, traumaEvents.size(), mentalStateFlags);
    }
}
