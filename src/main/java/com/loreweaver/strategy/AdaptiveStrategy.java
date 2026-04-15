package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Meta-strategy that evaluates effectiveness of all other strategies and switches
 * to the highest-scoring one every N ticks.
 *
 * <p>The Adaptive strategy maintains a portfolio of candidate strategies, runs
 * effectiveness comparisons, and switches to whichever strategy has the best
 * recent track record.</p>
 */
public class AdaptiveStrategy extends AbstractStrategy {

    private static final Logger LOG = LoggerFactory.getLogger("SIMULATION");

    private final List<DecisionStrategy> candidateStrategies;
    private DecisionStrategy currentDelegate;
    private int evaluationInterval;
    private int ticksSinceLastEvaluation;

    /**
     * Constructs an AdaptiveStrategy with a set of candidate strategies.
     *
     * @param candidates          the strategies to evaluate and choose from
     * @param evaluationInterval  how many ticks between strategy evaluations
     */
    public AdaptiveStrategy(List<DecisionStrategy> candidates, int evaluationInterval) {
        super("adaptive", 3);
        this.candidateStrategies = new ArrayList<>(candidates);
        this.evaluationInterval = evaluationInterval;
        this.ticksSinceLastEvaluation = 0;
        this.currentDelegate = candidates.isEmpty() ? null : candidates.get(0);
    }

    /** Default constructor with common strategies and 10-tick evaluation interval. */
    public AdaptiveStrategy() {
        this(List.of(
                new SurvivalistStrategy(),
                new GreedyMerchantStrategy(),
                new DiplomatStrategy(),
                new NomadStrategy()
        ), 10);
    }

    @Override
    public List<StrategyAction> decideActions(Entity self, WorldStateView world) {
        ticksSinceLastEvaluation++;

        // Evaluate and potentially switch strategies
        if (ticksSinceLastEvaluation >= evaluationInterval) {
            evaluateAndSwitch(self);
            ticksSinceLastEvaluation = 0;
        }

        // Delegate to current best strategy
        if (currentDelegate != null) {
            return currentDelegate.decide(self, world);
        }

        // Fallback: do nothing meaningful
        return List.of(StrategyAction.toRegion(ActionType.HARVEST, self.getRegionId(),
                0.3, "Adaptive strategy — no clear best action"));
    }

    /**
     * Evaluates all candidate strategies and switches to the best performer.
     */
    private void evaluateAndSwitch(Entity self) {
        DecisionStrategy best = candidateStrategies.stream()
                .max(Comparator.comparingDouble(s -> s.getEffectivenessRecord().getEffectivenessScore()))
                .orElse(currentDelegate);

        if (best != null && best != currentDelegate) {
            LOG.info("Entity {} adaptive switch: {} → {}",
                    self.getName(),
                    currentDelegate != null ? currentDelegate.getStrategyId() : "none",
                    best.getStrategyId());
            if (currentDelegate != null) {
                currentDelegate.onStrategyAbandoned(self);
            }
            currentDelegate = best;
            currentDelegate.onStrategyAdopted(self);
        }
    }

    /** Returns the currently active delegate strategy. */
    public DecisionStrategy getCurrentDelegate() { return currentDelegate; }

    /** Returns the list of candidate strategies. */
    public List<DecisionStrategy> getCandidateStrategies() { return List.copyOf(candidateStrategies); }
}
