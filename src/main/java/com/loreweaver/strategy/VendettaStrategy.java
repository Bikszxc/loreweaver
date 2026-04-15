package com.loreweaver.strategy;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Single-target obsessive pursuit (revenge). All decisions bias toward harming the target.
 */
public class VendettaStrategy extends AbstractStrategy {

    private final String targetEntityId;

    /**
     * No-arg constructor for factory instantiation. Target must be set later.
     */
    public VendettaStrategy() {
        super("vendetta", 8);
        this.targetEntityId = null;
    }

    /**
     * Constructs a vendetta strategy fixated on a specific target.
     *
     * @param targetEntityId the entity to pursue and harm
     */
    public VendettaStrategy(String targetEntityId) {
        super("vendetta", 8);
        this.targetEntityId = targetEntityId;
    }

    @Override
    public List<StrategyAction> decideActions(Entity self, WorldStateView world) {
        List<StrategyAction> actions = new ArrayList<>();

        // No target set — fallback to basic survival
        if (targetEntityId == null) {
            actions.add(StrategyAction.simple(ActionType.COMMUNICATE, null,
                    computeWeightFull(self, "combat", 0.3, ActionType.COMMUNICATE, world),
                    "No vendetta target — biding time"));
            return actions;
        }

        // Priority 1: Attack target if in same region
        world.getEntity(targetEntityId).ifPresent(target -> {
            if (target.regionId().equals(self.getRegionId())) {
                actions.add(StrategyAction.simple(
                        ActionType.ATTACK, targetEntityId,
                        computeWeightFull(self, "combat", 0.99, ActionType.ATTACK, world),
                        "Vengeance — attacking hated enemy " + target.name()
                ));
            }
        });

        // Priority 2: Track target — migrate toward their region
        world.getEntity(targetEntityId).ifPresent(target -> {
            if (!target.regionId().equals(self.getRegionId())) {
                actions.add(StrategyAction.toRegion(
                        ActionType.MIGRATE, target.regionId(),
                        computeWeightFull(self, "combat", 0.9, ActionType.MIGRATE, world),
                        "Tracking " + target.name() + " to exact revenge"
                ));
            }
        });

        // Priority 3: Gather intelligence on target
        actions.add(StrategyAction.simple(ActionType.COMMUNICATE, null,
                computeWeightFull(self, "diplomacy", 0.5, ActionType.COMMUNICATE, world),
                "Seeking information about target's whereabouts"
        ));

        // Note: vendetta strategy deliberately resists flee even at low health
        // This creates high-value Chronicle internal conflict events

        return actions;
    }

    /**
     * Returns the target of the vendetta.
     *
     * @return the target entity ID
     */
    public String getTargetEntityId() { return targetEntityId; }

    @Override
    public void onStrategyAdopted(Entity entity) {
        if (entity.getPsychProfile() != null) {
            entity.getPsychProfile().addMentalCondition(
                    com.loreweaver.entity.PsychologicalProfile.MentalCondition.OBSESSED
            );
        }
    }
}
