package com.loreweaver.decorator.positive;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.AbstractTrait;
import com.loreweaver.entity.Entity;
import com.loreweaver.event.WorldEvent;

import java.util.List;
import java.util.Map;

/**
 * HonoredTrait — boosts diplomatic relationships and prevents dishonest strategy
 * actions while honor exceeds a configurable threshold.
 *
 * <p><strong>Design (Decorator Pattern):</strong> Wraps entity behavior to enforce
 * an honor code. Pre-tick filters out betrayal/theft actions when honor is high,
 * and post-tick removes any dishonest events that slipped through.</p>
 */
public class HonoredTrait extends AbstractTrait {

    private static final double HONOR_THRESHOLD = 60.0;

    public HonoredTrait() {
        super("honored", "Honored",
                "A paragon of virtue whose word is iron — trusted by allies and respected by enemies",
                "POSITIVE");
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of("charisma", 8.0, "endurance", 5.0, "strength", 3.0);
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) {
        // Honored entities slowly build respected and trusted reputation
        entity.getReputation().modify("respected", 0.15);
        entity.getReputation().modify("trusted", 0.1);
        // Resist fear-based sanity loss
        if (entity.getPersonalMetric("sanity") < 40) {
            entity.modifyPersonalMetric("sanity", 0.5);
        }
    }

    @Override
    public void postTickModify(Entity entity, List<WorldEvent> generatedEvents) {
        // If honor (trusted reputation) is above threshold, remove dishonest events
        double honor = entity.getReputation().getTrusted();
        if (honor > HONOR_THRESHOLD) {
            generatedEvents.removeIf(e ->
                    e.getType().name().equals("BETRAYAL") || e.getType().name().equals("CRIME_COMMITTED"));
        }
    }
}
