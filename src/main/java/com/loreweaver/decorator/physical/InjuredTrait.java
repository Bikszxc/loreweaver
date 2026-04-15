package com.loreweaver.decorator.physical;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.AbstractTrait;
import com.loreweaver.entity.Entity;

import java.util.Map;

/**
 * InjuredTrait — represents a physical injury that reduces relevant attribute stats
 * and heals over N ticks.
 *
 * <p><strong>Design (Decorator Pattern):</strong> Constructor takes injury type and severity.
 * Each pre-tick, the injury heals slightly. Once healed, the trait should be removed
 * by the entity's trait management system.</p>
 */
public class InjuredTrait extends AbstractTrait {

    private final String injuryType;
    private double severity; // 0.0 (healed) to 1.0 (critical)
    private static final double HEAL_RATE = 0.02; // heals ~2% per tick

    public InjuredTrait() {
        this("wound", 0.5);
    }

    public InjuredTrait(String injuryType, double severity) {
        super("injured", "Injured",
                "Bearing wounds that slow every step — time alone will mend what battle has broken",
                "PHYSICAL");
        this.injuryType = injuryType;
        this.severity = Math.max(0.0, Math.min(1.0, severity));
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        double penalty = -severity * 15.0;
        return Map.of("speed", penalty, "endurance", penalty * 0.7, "strength", penalty * 0.5);
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) {
        // Heal over time
        severity = Math.max(0.0, severity - HEAL_RATE);
        // Pain causes slow fatigue buildup proportional to severity
        entity.modifyPersonalMetric("fatigue", 0.3 * severity);
    }

    /** Returns the current severity (0.0 = healed, 1.0 = critical). */
    public double getSeverity() { return severity; }

    /** Returns the injury type. */
    public String getInjuryType() { return injuryType; }

    /** Returns true if the injury has fully healed. */
    public boolean isHealed() { return severity <= 0.01; }
}
