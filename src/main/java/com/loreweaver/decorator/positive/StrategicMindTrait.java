package com.loreweaver.decorator.positive;

import com.loreweaver.decorator.AbstractTrait;

import java.util.Map;

/**
 * StrategicMindTrait — boosts effectiveness of all strategy decisions by an
 * intelligence modifier.
 *
 * <p><strong>Design (Decorator Pattern):</strong> Pure passive stat boost focusing
 * on intelligence and perception, which are used by {@code AbstractStrategy.computeWeightFull()}
 * when evaluating action weights. Entities with this trait make consistently better
 * strategic choices.</p>
 */
public class StrategicMindTrait extends AbstractTrait {

    public StrategicMindTrait() {
        super("strategic_mind", "Strategic Mind",
                "A mind like a blade — every move calculated, every outcome foreseen",
                "POSITIVE");
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of("intelligence", 12.0, "perception", 8.0);
    }
}
