package com.loreweaver.strategy;

import java.util.Collections;
import java.util.Map;

/**
 * Represents a single action decided by a {@link DecisionStrategy}.
 *
 * <p>Strategy actions carry the action type, optional target entity/region, urgency,
 * and motivation metadata for Chronicle recording.</p>
 *
 * @see DecisionStrategy
 * @see ActionType
 */
public class StrategyAction {

    private final ActionType type;
    private final String targetEntityId;
    private final String targetRegionId;
    private final Map<String, Object> parameters;
    private final double urgency;
    private final String motivationMetadata;

    /**
     * Constructs a new StrategyAction.
     *
     * @param type               the action type
     * @param targetEntityId     the target entity (nullable)
     * @param targetRegionId     the target region (nullable)
     * @param parameters         additional parameters for the action
     * @param urgency            how urgent this action is (0.0–1.0)
     * @param motivationMetadata why this action was chosen (for Chronicle)
     */
    public StrategyAction(ActionType type, String targetEntityId, String targetRegionId,
                           Map<String, Object> parameters, double urgency,
                           String motivationMetadata) {
        this.type = type;
        this.targetEntityId = targetEntityId;
        this.targetRegionId = targetRegionId;
        this.parameters = parameters != null ? Map.copyOf(parameters) : Collections.emptyMap();
        this.urgency = Math.max(0.0, Math.min(1.0, urgency));
        this.motivationMetadata = motivationMetadata;
    }

    /**
     * Convenience factory for a simple action with no parameters.
     */
    public static StrategyAction simple(ActionType type, String targetEntityId,
                                         double urgency, String motivation) {
        return new StrategyAction(type, targetEntityId, null, null, urgency, motivation);
    }

    /**
     * Convenience factory for a region-targeted action.
     */
    public static StrategyAction toRegion(ActionType type, String regionId,
                                           double urgency, String motivation) {
        return new StrategyAction(type, null, regionId, null, urgency, motivation);
    }

    // --- Getters ---
    public ActionType getType() { return type; }
    public String getTargetEntityId() { return targetEntityId; }
    public String getTargetRegionId() { return targetRegionId; }
    public Map<String, Object> getParameters() { return parameters; }
    public double getUrgency() { return urgency; }
    public String getMotivationMetadata() { return motivationMetadata; }

    @Override
    public String toString() {
        return "Action{%s target=%s urgency=%.2f reason='%s'}"
                .formatted(type, targetEntityId != null ? targetEntityId : targetRegionId,
                        urgency, motivationMetadata);
    }
}
