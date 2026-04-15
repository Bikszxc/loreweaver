package com.loreweaver.entity;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Immutable snapshot of an entity for use in {@link com.loreweaver.core.WorldStateView}.
 *
 * <p>EntityView is a read-only record created by {@link Entity#toView()}. It captures
 * the entity's current state at the time of creation and cannot be used to modify
 * the source entity.</p>
 *
 * @param id              the entity ID
 * @param name            the entity's display name
 * @param entityType      the entity type identifier
 * @param entityClass     the entity class (NPC, Settlement, etc.)
 * @param regionId        the current region ID
 * @param attributes      a copy of the entity's attributes
 * @param emotionalState  the current emotional state name
 * @param personalMetrics a copy of personal metrics
 * @param legendScore     the entity's reputation legend score
 * @param factionId       the entity's faction (nullable)
 * @param activeTraitIds  IDs of all active traits
 * @param strategyId      the current strategy ID
 */
public record EntityView(
        String id,
        String name,
        String entityType,
        String entityClass,
        String regionId,
        Map<String, Double> attributes,
        String emotionalState,
        Map<String, Double> personalMetrics,
        double legendScore,
        String factionId,
        List<String> activeTraitIds,
        String strategyId
) {
    /**
     * Compact constructor that ensures immutability of collections.
     */
    public EntityView {
        attributes = attributes != null ? Map.copyOf(attributes) : Collections.emptyMap();
        personalMetrics = personalMetrics != null ? Map.copyOf(personalMetrics) : Collections.emptyMap();
        activeTraitIds = activeTraitIds != null ? List.copyOf(activeTraitIds) : Collections.emptyList();
    }
}
