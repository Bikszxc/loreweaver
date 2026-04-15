package com.loreweaver.decorator.positive;

import com.loreweaver.decorator.AbstractTrait;
import java.util.Map;

/**
 * CharismaticTrait — a natural magnetism that enhances diplomatic
 * relationships and trade negotiations.
 *
 * <p><strong>Design (Decorator Pattern):</strong> Provides a flat +15 charisma
 * modifier, improving trade profit, alliance success rates, and recruitment
 * effectiveness. Has no pre/post tick behaviors — purely passive.</p>
 *
 * @see com.loreweaver.decorator.AbstractTrait
 * @see HonoredTrait
 */
public class CharismaticTrait extends AbstractTrait {
    public CharismaticTrait() {
        super("charismatic", "Charismatic",
                "A natural magnetism that draws allies and disarms enemies", "POSITIVE");
    }
    @Override public Map<String, Double> getPassiveStatModifiers() {
        return Map.of("charisma", 15.0);
    }
}
