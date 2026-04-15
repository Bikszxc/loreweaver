package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;

import java.util.Optional;

/**
 * Layered goal architecture for entities, managing immediate, short-term, and long-term goals.
 *
 * <p>The planning module detects internal conflicts between immediate strategy decisions
 * and long-term ambitions — these conflicts are high-value Chronicle metadata.</p>
 *
 * @see DecisionStrategy
 */
public class PlanningModule {

    /**
     * Lifetime ambition types drawn from the entity's configuration.
     */
    public enum LongTermAmbition {
        BECOME_RULER,
        AVENGE_DEATH,
        ACCUMULATE_WEALTH,
        FOUND_DYNASTY,
        ACHIEVE_ENLIGHTENMENT,
        DESTROY_FACTION,
        FULFILL_PROPHECY,
        SURVIVE_TO_OLD_AGE
    }

    /**
     * Records an internal conflict between immediate actions and long-term ambition.
     *
     * @param immediateAction  the action the strategy wants to take now
     * @param ambition         the long-term ambition that conflicts
     * @param description      human-readable description for the Chronicle
     * @param conflictSeverity how severe the conflict is (0.0–1.0)
     */
    public record ConflictRecord(
            ActionType immediateAction,
            LongTermAmbition ambition,
            String description,
            double conflictSeverity
    ) {}

    private StrategyAction immediateGoal;
    private String shortTermPlan;
    private int shortTermTargetTicks;
    private double shortTermProgress;
    private LongTermAmbition longTermAmbition;
    private double ambitionProgress;

    /**
     * Constructs a new PlanningModule with the specified lifetime ambition.
     *
     * @param ambition the entity's lifetime goal
     */
    public PlanningModule(LongTermAmbition ambition) {
        this.longTermAmbition = ambition;
        this.ambitionProgress = 0.0;
        this.shortTermProgress = 0.0;
        this.shortTermTargetTicks = 10;
    }

    /** Default constructor with SURVIVE_TO_OLD_AGE ambition. */
    public PlanningModule() {
        this(LongTermAmbition.SURVIVE_TO_OLD_AGE);
    }

    /**
     * Evaluates whether progress has been made on the life ambition.
     *
     * @param world the current world state view
     * @param self  the entity
     */
    public void evaluateAmbition(WorldStateView world, Entity self) {
        double progressDelta = switch (longTermAmbition) {
            case BECOME_RULER -> {
                // Check if entity has gained leadership position
                String faction = self.getFactionId();
                yield faction != null ? 0.01 : 0.0;
            }
            case ACCUMULATE_WEALTH -> {
                double wealth = self.getPersonalMetric("wealth");
                yield wealth > 50.0 ? 0.02 : 0.005;
            }
            case SURVIVE_TO_OLD_AGE -> {
                yield self.getPersonalMetric("health") > 30 ? 0.01 : -0.01;
            }
            case AVENGE_DEATH, DESTROY_FACTION -> {
                yield 0.0; // Progress tracked via specific events
            }
            default -> 0.005;
        };
        ambitionProgress = Math.max(0.0, Math.min(1.0, ambitionProgress + progressDelta));
    }

    /**
     * Returns a Chronicle string describing the current ambition state.
     *
     * @return ambition metadata for narrative generation
     */
    public String getAmbitionMetadata() {
        return "%s (%.0f%% progress)".formatted(longTermAmbition, ambitionProgress * 100);
    }

    /**
     * Detects if the immediate goal contradicts the long-term ambition.
     *
     * @return an Optional ConflictRecord if a conflict exists
     */
    public Optional<ConflictRecord> detectInternalConflict() {
        if (immediateGoal == null) return Optional.empty();

        ActionType action = immediateGoal.getType();

        return switch (longTermAmbition) {
            case AVENGE_DEATH -> {
                if (action == ActionType.FLEE) {
                    yield Optional.of(new ConflictRecord(
                            action, longTermAmbition,
                            "Survival instinct conflicts with desire for revenge — choosing to flee despite vendetta",
                            0.8
                    ));
                }
                yield Optional.empty();
            }
            case ACCUMULATE_WEALTH -> {
                if (action == ActionType.ATTACK) {
                    yield Optional.of(new ConflictRecord(
                            action, longTermAmbition,
                            "Greed-driven caution conflicts with aggressive action — risking wealth for combat",
                            0.5
                    ));
                }
                yield Optional.empty();
            }
            case BECOME_RULER -> {
                if (action == ActionType.FLEE || action == ActionType.MIGRATE) {
                    yield Optional.of(new ConflictRecord(
                            action, longTermAmbition,
                            "Ambition for power conflicts with desire to abandon current position",
                            0.7
                    ));
                }
                yield Optional.empty();
            }
            default -> Optional.empty();
        };
    }

    /**
     * Sets the immediate goal from strategy output.
     *
     * @param goal the current tick's primary action
     */
    public void setImmediateGoal(StrategyAction goal) {
        this.immediateGoal = goal;
    }

    /**
     * Sets a short-term plan (5–10 tick objective).
     *
     * @param plan        description of the short-term goal
     * @param targetTicks how many ticks to achieve it
     */
    public void setShortTermPlan(String plan, int targetTicks) {
        this.shortTermPlan = plan;
        this.shortTermTargetTicks = targetTicks;
        this.shortTermProgress = 0.0;
    }

    /** Creates a deep copy. */
    public PlanningModule copy() {
        PlanningModule copy = new PlanningModule(longTermAmbition);
        copy.immediateGoal = this.immediateGoal;
        copy.shortTermPlan = this.shortTermPlan;
        copy.shortTermTargetTicks = this.shortTermTargetTicks;
        copy.shortTermProgress = this.shortTermProgress;
        copy.ambitionProgress = this.ambitionProgress;
        return copy;
    }

    // --- Getters ---
    public StrategyAction getImmediateGoal() { return immediateGoal; }
    public String getShortTermPlan() { return shortTermPlan; }
    public LongTermAmbition getLongTermAmbition() { return longTermAmbition; }
    public double getAmbitionProgress() { return ambitionProgress; }
    public void setLongTermAmbition(LongTermAmbition ambition) { this.longTermAmbition = ambition; }
    public void setAmbitionProgress(double progress) { this.ambitionProgress = progress; }
}
