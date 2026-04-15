package com.loreweaver.entity;

import java.util.HashMap;
import java.util.Map;

/**
 * Tracks an entity's reputation across seven axes, each ranging from 0.0 to 100.0.
 *
 * <p>Reputation is updated by actions taken, events witnessed by other entities, and
 * mythologization events. When the overall legend score exceeds a threshold, the entity
 * gains Legend status and the Chronicle annotates their events with mythic metadata.</p>
 *
 * @see Entity
 * @see com.loreweaver.chronicle.MythologizationEngine
 */
public class ReputationVector {

    private static final double MIN_VALUE = 0.0;
    private static final double MAX_VALUE = 100.0;
    private static final double LEGEND_THRESHOLD = 80.0;

    private double feared;
    private double respected;
    private double loved;
    private double notorious;
    private double mysterious;
    private double trusted;
    private double despised;

    /**
     * Constructs a new ReputationVector with all values at zero.
     */
    public ReputationVector() {
        this(0, 0, 0, 0, 0, 0, 0);
    }

    /**
     * Constructs a ReputationVector with specified initial values.
     */
    public ReputationVector(double feared, double respected, double loved,
                             double notorious, double mysterious, double trusted,
                             double despised) {
        this.feared = clamp(feared);
        this.respected = clamp(respected);
        this.loved = clamp(loved);
        this.notorious = clamp(notorious);
        this.mysterious = clamp(mysterious);
        this.trusted = clamp(trusted);
        this.despised = clamp(despised);
    }

    /**
     * Modifies a reputation axis by the given delta.
     *
     * @param axis  the reputation axis name
     * @param delta the amount to add (can be negative)
     */
    public void modify(String axis, double delta) {
        switch (axis) {
            case "feared" -> feared = clamp(feared + delta);
            case "respected" -> respected = clamp(respected + delta);
            case "loved" -> loved = clamp(loved + delta);
            case "notorious" -> notorious = clamp(notorious + delta);
            case "mysterious" -> mysterious = clamp(mysterious + delta);
            case "trusted" -> trusted = clamp(trusted + delta);
            case "despised" -> despised = clamp(despised + delta);
        }
    }

    /**
     * Computes the overall legend score as a weighted sum of all reputation axes.
     *
     * <p>When this value exceeds {@code LEGEND_THRESHOLD} (80.0), the entity gains
     * Legend status and the Chronicle starts annotating their events with mythic metadata.</p>
     *
     * @return the computed legend score
     */
    public double getOverallLegendScore() {
        return (feared * 0.15 + respected * 0.2 + loved * 0.15 +
                notorious * 0.15 + mysterious * 0.1 + trusted * 0.15 +
                despised * 0.1);
    }

    /**
     * Returns whether this entity qualifies for Legend status.
     *
     * @return true if legend score exceeds threshold
     */
    public boolean isLegendary() {
        return getOverallLegendScore() >= LEGEND_THRESHOLD;
    }

    /**
     * Returns all reputation values as a map.
     *
     * @return unmodifiable map of axis names to values
     */
    public Map<String, Double> toMap() {
        Map<String, Double> map = new HashMap<>();
        map.put("feared", feared);
        map.put("respected", respected);
        map.put("loved", loved);
        map.put("notorious", notorious);
        map.put("mysterious", mysterious);
        map.put("trusted", trusted);
        map.put("despised", despised);
        return Map.copyOf(map);
    }

    /**
     * Creates a deep copy.
     *
     * @return a new ReputationVector with identical values
     */
    public ReputationVector copy() {
        return new ReputationVector(feared, respected, loved, notorious, mysterious, trusted, despised);
    }

    private static double clamp(double value) {
        return Math.max(MIN_VALUE, Math.min(MAX_VALUE, value));
    }

    // --- Getters ---
    public double getFeared() { return feared; }
    public double getRespected() { return respected; }
    public double getLoved() { return loved; }
    public double getNotorious() { return notorious; }
    public double getMysterious() { return mysterious; }
    public double getTrusted() { return trusted; }
    public double getDespised() { return despised; }

    @Override
    public String toString() {
        return "Rep{fear=%.0f, resp=%.0f, love=%.0f, notor=%.0f, myst=%.0f, trust=%.0f, desp=%.0f, legend=%.1f}"
                .formatted(feared, respected, loved, notorious, mysterious, trusted, despised,
                        getOverallLegendScore());
    }
}
