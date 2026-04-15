package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;

import java.util.List;

/**
 * Interface for entity decision-making strategies.
 *
 * <p><strong>Design Pattern</strong>: Strategy Pattern — this interface decouples the
 * decision-making algorithm from the entity itself, allowing strategies to be swapped
 * at runtime. This was chosen because entities need fundamentally different behavioral
 * models (merchant vs. warrior vs. spy) that can change during gameplay.</p>
 *
 * <p>Each strategy implementation uses the entity's attributes, emotional state,
 * psychological profile, memory, and the current world state when computing decisions.</p>
 *
 * @see StrategyAction
 * @see Entity
 */
public interface DecisionStrategy {

    /**
     * Evaluates the current situation and returns a prioritized list of actions.
     *
     * @param self  the entity making the decision
     * @param world the read-only world state view
     * @return a list of actions, ordered by priority
     */
    List<StrategyAction> decide(Entity self, WorldStateView world);

    /**
     * Returns the unique identifier for this strategy.
     *
     * @return the strategy ID
     */
    String getStrategyId();

    /**
     * Returns the priority of this strategy when multiple valid strategies exist.
     * Higher values indicate preferred strategies.
     *
     * @return the strategy priority
     */
    int getPriority();

    /**
     * Returns the effectiveness record for evaluating this strategy's performance.
     *
     * @return the effectiveness record
     */
    StrategyEffectivenessRecord getEffectivenessRecord();

    /**
     * Called when this strategy is adopted by an entity.
     *
     * @param entity the entity adopting this strategy
     */
    void onStrategyAdopted(Entity entity);

    /**
     * Called when this strategy is abandoned by an entity.
     *
     * @param entity the entity abandoning this strategy
     */
    void onStrategyAbandoned(Entity entity);
}
