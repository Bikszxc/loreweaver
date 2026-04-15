package com.loreweaver.decorator.social;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.AbstractTrait;
import com.loreweaver.entity.Entity;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * ExiledTrait — locks an entity out of specific settlements and factions.
 * Trespassing into banned regions generates legal events.
 *
 * <p><strong>Design (Decorator Pattern):</strong> Maintains a set of banned region/faction IDs.
 * Pre-tick checks if the entity is in a banned region and applies penalties.
 * The entity accumulates mysterious reputation as a wandering exile.</p>
 */
public class ExiledTrait extends AbstractTrait {

    private final Set<String> bannedRegionIds;
    private final String exiledFromFactionId;

    public ExiledTrait() {
        this(Set.of(), null);
    }

    public ExiledTrait(Set<String> bannedRegionIds, String exiledFromFactionId) {
        super("exiled", "Exiled",
                "Cast out from hearth and home — a wanderer with no land to call their own",
                "SOCIAL");
        this.bannedRegionIds = new HashSet<>(bannedRegionIds);
        this.exiledFromFactionId = exiledFromFactionId;
    }

    @Override
    public Map<String, Double> getPassiveStatModifiers() {
        return Map.of("charisma", -8.0, "endurance", 5.0, "perception", 5.0);
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) {
        // Exiles gain mysterious and despised reputation
        entity.getReputation().modify("mysterious", 0.1);
        entity.getReputation().modify("despised", 0.05);

        // Penalty for being in a banned region (trespassing)
        if (bannedRegionIds.contains(entity.getRegionId())) {
            entity.modifyPersonalMetric("sanity", -0.5);
            entity.modifyPersonalMetric("health", -0.3);
        }
    }

    /** Checks if the entity is trespassing in a banned region. */
    public boolean isTrespassing(String regionId) { return bannedRegionIds.contains(regionId); }

    /** Returns the faction this entity was exiled from. */
    public String getExiledFromFactionId() { return exiledFromFactionId; }

    /** Adds a region to the ban list. */
    public void banFromRegion(String regionId) { bannedRegionIds.add(regionId); }
}
