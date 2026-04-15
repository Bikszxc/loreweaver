package com.loreweaver.strategy;

import java.util.HashMap;
import java.util.Map;

/**
 * Tracks the effectiveness of a strategy over time by recording success/failure
 * outcomes of actions taken.
 *
 * <p>Used by the {@code AdaptiveStrategy} to evaluate which strategy is performing
 * best and switch accordingly.</p>
 */
public class StrategyEffectivenessRecord {

    private int totalActions;
    private int successfulActions;
    private int failedActions;
    private final Map<ActionType, Integer> actionTypeCounts;
    private double cumulativeScore;

    /**
     * Constructs a new empty effectiveness record.
     */
    public StrategyEffectivenessRecord() {
        this.totalActions = 0;
        this.successfulActions = 0;
        this.failedActions = 0;
        this.actionTypeCounts = new HashMap<>();
        this.cumulativeScore = 0.0;
    }

    /** Records a successful action outcome. */
    public void recordSuccess(ActionType type, double score) {
        totalActions++;
        successfulActions++;
        actionTypeCounts.merge(type, 1, Integer::sum);
        cumulativeScore += score;
    }

    /** Records a failed action outcome. */
    public void recordFailure(ActionType type) {
        totalActions++;
        failedActions++;
        actionTypeCounts.merge(type, 1, Integer::sum);
    }

    /** Returns the success rate (0.0–1.0). */
    public double getSuccessRate() {
        return totalActions == 0 ? 0.5 : (double) successfulActions / totalActions;
    }

    /** Returns the average score per action. */
    public double getAverageScore() {
        return totalActions == 0 ? 0.0 : cumulativeScore / totalActions;
    }

    /** Returns an effectiveness score combining success rate and cumulative performance. */
    public double getEffectivenessScore() {
        return getSuccessRate() * 0.4 + getAverageScore() * 0.6;
    }

    // --- Getters ---
    public int getTotalActions() { return totalActions; }
    public int getSuccessfulActions() { return successfulActions; }
    public int getFailedActions() { return failedActions; }
    public Map<ActionType, Integer> getActionTypeCounts() { return Map.copyOf(actionTypeCounts); }
    public double getCumulativeScore() { return cumulativeScore; }
}
