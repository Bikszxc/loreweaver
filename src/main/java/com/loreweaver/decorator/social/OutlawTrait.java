package com.loreweaver.decorator.social;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.AbstractTrait;
import com.loreweaver.entity.Entity;

import java.util.Map;

/**
 * OutlawTrait — marks an entity as an outlaw with a bounty value. Other entities
 * with law enforcement roles are compelled to pursue outlaws.
 *
 * <p><strong>Design (Decorator Pattern):</strong> Constructor takes a bounty value.
 * Pre-tick increases notorious and feared reputation. The bounty value is readable
 * by law enforcement strategies to prioritize pursuit targets.</p>
 */
public class OutlawTrait extends AbstractTrait {

    private double bountyValue;

    public OutlawTrait() {
        this(50.0);
    }

    public OutlawTrait(double bountyValue) {
        super("outlaw", "Outlaw",
                "Wanted dead or alive — every shadow hides a hunter, every road leads to danger",
                "SOCIAL");
        this.bountyValue = bountyValue;
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of("charisma", -12.0, "perception", 8.0, "speed", 5.0, "endurance", 5.0);
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) {
        // Outlaws build notorious and feared reputation
        entity.getReputation().modify("notorious", 0.2);
        entity.getReputation().modify("feared", 0.1);
        entity.getReputation().modify("despised", 0.1);
    }

    /** Returns the current bounty value on this outlaw. */
    public double getBountyValue() { return bountyValue; }

    /** Increases the bounty (e.g., after committing more crimes). */
    public void increaseBounty(double amount) { this.bountyValue += amount; }
}
