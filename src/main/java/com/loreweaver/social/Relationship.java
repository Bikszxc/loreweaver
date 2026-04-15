package com.loreweaver.social;

import java.util.Map;

/**
 * Represents a relationship between two entities across 6 axes.
 *
 * <p>Axes: trust, respect, fear, love, rivalry, debt.
 * Each axis ranges from -1.0 (extreme negative) to 1.0 (extreme positive).
 * Relationships decay toward neutral over time if not reinforced.</p>
 */
public class Relationship {

    private final String entityIdA;
    private final String entityIdB;
    private double trust;
    private double respect;
    private double fear;
    private double love;
    private double rivalry;
    private double debt; // positive = B owes A

    /**
     * Constructs a new neutral relationship.
     */
    public Relationship(String entityIdA, String entityIdB) {
        this.entityIdA = entityIdA;
        this.entityIdB = entityIdB;
        this.trust = 0.0;
        this.respect = 0.0;
        this.fear = 0.0;
        this.love = 0.0;
        this.rivalry = 0.0;
        this.debt = 0.0;
    }

    /**
     * Applies an event's effect to the relationship.
     */
    public void applyEvent(String eventType, double magnitude) {
        switch (eventType) {
            case "TRADE_COMPLETED" -> {
                modify("trust", magnitude * 0.1);
                modify("respect", magnitude * 0.05);
            }
            case "BETRAYAL" -> {
                modify("trust", -magnitude * 0.5);
                modify("rivalry", magnitude * 0.3);
                modify("respect", -magnitude * 0.2);
            }
            case "ALLIANCE_FORMED" -> {
                modify("trust", magnitude * 0.3);
                modify("respect", magnitude * 0.2);
            }
            case "COMBAT_INITIATED" -> {
                modify("trust", -magnitude * 0.3);
                modify("fear", magnitude * 0.2);
                modify("rivalry", magnitude * 0.3);
            }
            case "KNOWLEDGE_SHARED" -> {
                modify("trust", magnitude * 0.1);
                modify("respect", magnitude * 0.15);
            }
            case "CRIME_COMMITTED" -> {
                modify("trust", -magnitude * 0.4);
                modify("fear", magnitude * 0.2);
            }
        }
    }

    /**
     * Decay all relationship axes toward neutral.
     *
     * @param decayRate the rate of decay (0.0–1.0)
     */
    public void decay(double decayRate) {
        trust *= (1.0 - decayRate);
        respect *= (1.0 - decayRate);
        fear *= (1.0 - decayRate * 0.5); // Fear decays slower
        love *= (1.0 - decayRate * 0.3); // Love decays even slower
        rivalry *= (1.0 - decayRate * 0.2); // Grudges persist
        debt *= (1.0 - decayRate * 0.1); // Debts are remembered
    }

    /** Modifies a relationship axis. */
    public void modify(String axis, double delta) {
        switch (axis) {
            case "trust" -> trust = clamp(trust + delta);
            case "respect" -> respect = clamp(respect + delta);
            case "fear" -> fear = clamp(fear + delta);
            case "love" -> love = clamp(love + delta);
            case "rivalry" -> rivalry = clamp(rivalry + delta);
            case "debt" -> debt = clamp(debt + delta);
        }
    }

    /** Returns the overall relationship score (composite). */
    public double getOverallScore() {
        return (trust * 0.3 + respect * 0.2 + love * 0.3 - rivalry * 0.15 - fear * 0.05);
    }

    /** Returns whether this relationship is hostile. */
    public boolean isHostile() {
        return getOverallScore() < -0.3;
    }

    /** Returns whether this relationship is friendly. */
    public boolean isFriendly() {
        return getOverallScore() > 0.3;
    }

    /** Returns all axes as a map snapshot. */
    public Map<String, Double> toMap() {
        return Map.of(
                "trust", trust, "respect", respect, "fear", fear,
                "love", love, "rivalry", rivalry, "debt", debt
        );
    }

    private double clamp(double value) {
        return Math.max(-1.0, Math.min(1.0, value));
    }

    // --- Getters ---
    public String getEntityIdA() { return entityIdA; }
    public String getEntityIdB() { return entityIdB; }
    public double getTrust() { return trust; }
    public double getRespect() { return respect; }
    public double getFear() { return fear; }
    public double getLove() { return love; }
    public double getRivalry() { return rivalry; }
    public double getDebt() { return debt; }
}
