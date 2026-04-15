package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Abstract base class providing common strategy infrastructure.
 *
 * <p>Reduces boilerplate across the 15 strategy implementations by providing
 * shared effectiveness tracking, JSON parameter injection, and utility methods.</p>
 *
 * <p>All strategies now incorporate:
 * <ul>
 *   <li>Emotional state modifiers (from EmotionalState FSM)</li>
 *   <li>Psychological profile modifiers (from PsychologicalProfile mental conditions)</li>
 *   <li>Action cooldown penalties (diminishing returns for repeated actions)</li>
 *   <li>World state modifiers (from WorldStateContext FSM — WAR, FAMINE, etc.)</li>
 *   <li>Survival needs override (REST/EAT when critical)</li>
 * </ul></p>
 */
public abstract class AbstractStrategy implements DecisionStrategy {

    private final String strategyId;
    private final int priority;
    private final StrategyEffectivenessRecord effectivenessRecord;
    protected Map<String, Object> params;

    /**
     * Constructs an AbstractStrategy.
     *
     * @param strategyId the unique strategy identifier
     * @param priority   the strategy priority (higher = preferred)
     */
    protected AbstractStrategy(String strategyId, int priority) {
        this.strategyId = strategyId;
        this.priority = priority;
        this.effectivenessRecord = new StrategyEffectivenessRecord();
        this.params = Map.of();
    }

    @Override
    public String getStrategyId() { return strategyId; }

    @Override
    public int getPriority() { return priority; }

    @Override
    public StrategyEffectivenessRecord getEffectivenessRecord() { return effectivenessRecord; }

    @Override
    public void onStrategyAdopted(Entity entity) {
        // Default: no-op. Override if needed.
    }

    @Override
    public void onStrategyAbandoned(Entity entity) {
        // Default: no-op. Override if needed.
    }

    /**
     * Sets configurable parameters from JSON config.
     *
     * @param params the parameter map
     */
    public void setParams(Map<String, Object> params) {
        this.params = params != null ? params : Map.of();
    }

    /**
     * Gets a double parameter with a default value.
     */
    protected double getParam(String key, double defaultValue) {
        Object val = params.get(key);
        if (val instanceof Number n) return n.doubleValue();
        return defaultValue;
    }

    /**
     * Utility: computes an action weight modified by entity attributes, emotional state,
     * psychological profile, action cooldowns, and world state modifiers.
     *
     * @param self       the entity making the decision
     * @param category   the strategy category (e.g., "combat", "trade", "diplomacy", "flee")
     * @param baseWeight the base weight before modifiers
     * @return the computed weight after all modifiers
     */
    protected double computeWeight(Entity self, String category, double baseWeight) {
        // Emotional state modifiers
        Map<String, Double> emotionalMods = self.getEmotionalState().getStrategyModifiers();
        double emotionalFactor = emotionalMods.getOrDefault(category, 1.0);

        // Psychological profile modifiers
        Map<String, Double> mentalMods = self.getPsychProfile().getMentalConditionModifiers();
        double mentalFactor = 1.0 + mentalMods.getOrDefault(category, 0.0);

        // Consecutive repeat penalty
        double repeatPenalty = self.getConsecutiveRepeatPenalty();

        return baseWeight * emotionalFactor * mentalFactor * repeatPenalty;
    }

    /**
     * Enhanced computeWeight that also applies action-type-specific cooldown
     * and world-state modifiers.
     *
     * @param self       the entity making the decision
     * @param category   the strategy category
     * @param baseWeight the base weight
     * @param actionType the specific action type being weighted
     * @param world      the world state view for state modifiers
     * @return the computed weight after all modifiers
     */
    protected double computeWeightFull(Entity self, String category, double baseWeight,
                                        ActionType actionType, WorldStateView world) {
        double base = computeWeight(self, category, baseWeight);

        // Action-specific cooldown penalty
        double cooldown = self.getCooldownPenalty(actionType);

        // World state modifier (e.g., WAR boosts combat, FAMINE penalizes trade)
        Map<String, Double> worldMods = world.getWorldStateModifiers();
        String worldModKey = mapCategoryToWorldMod(category);
        double worldFactor = worldMods.getOrDefault(worldModKey, 1.0);

        return base * cooldown * worldFactor;
    }

    /**
     * Maps strategy categories to world state modifier keys.
     */
    private String mapCategoryToWorldMod(String category) {
        return switch (category) {
            case "combat" -> "combatMod";
            case "trade" -> "tradeMod";
            case "diplomacy" -> "tradeMod"; // diplomacy scales with trade activity
            case "flee" -> "combatMod"; // flee urgency scales with combat activity
            default -> "growthMod";
        };
    }

    /**
     * Override point: subclasses implement their strategy logic here.
     * The base {@link #decide} method handles survival needs before delegating.
     */
    public abstract List<StrategyAction> decideActions(Entity self, WorldStateView world);

    /**
     * Template method: checks survival needs first, then delegates to strategy.
     * If the entity is critically hungry or fatigued, survival overrides strategy.
     */
    @Override
    public List<StrategyAction> decide(Entity self, WorldStateView world) {
        // Survival needs override strategy decisions
        ActionType survivalNeed = self.needsSurvivalAction();
        if (survivalNeed != null) {
            List<StrategyAction> actions = new ArrayList<>();
            if (survivalNeed == ActionType.REST) {
                actions.add(StrategyAction.simple(ActionType.REST, null, 5.0,
                        self.getName() + " is exhausted and must rest"));
            } else if (survivalNeed == ActionType.EAT) {
                actions.add(StrategyAction.simple(ActionType.EAT, null, 5.0,
                        self.getName() + " is starving and must find food"));
            }
            return actions;
        }

        return decideActions(self, world);
    }
}
