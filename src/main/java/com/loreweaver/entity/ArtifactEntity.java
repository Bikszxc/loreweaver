package com.loreweaver.entity;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.decorator.Trait;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;
import com.loreweaver.event.EventPriority;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * An artifact entity — sentient/magical objects that grant traits to their holders.
 *
 * <p>Artifacts can be cursed or legendary, grant traits to their current holder,
 * and generate events when activated, transferred, or destroyed.</p>
 */
public class ArtifactEntity extends Entity {

    private final String artifactClass; // "weapon", "armor", "tome", "relic"
    private String currentHolderId;
    private final List<Trait> grantedTraits;
    private boolean cursed;
    private boolean legendary;
    private boolean activated;
    private int ticksHeld;

    /**
     * Constructs a new Artifact entity.
     *
     * @param name           the artifact name (e.g., "Blade of the Fallen King")
     * @param regionId       the location region
     * @param artifactClass  the artifact classification
     * @param cursed         whether this artifact bears a curse
     * @param legendary      whether this artifact is legendary-grade
     */
    public ArtifactEntity(String name, String regionId, String artifactClass,
                           boolean cursed, boolean legendary) {
        super(name, "artifact", regionId,
                new EntityAttributes(0, 0, 0, 0, 0, 100, 50),
                new BeliefSystem());
        this.artifactClass = artifactClass;
        this.grantedTraits = new ArrayList<>();
        this.cursed = cursed;
        this.legendary = legendary;
        this.activated = false;
        this.ticksHeld = 0;
        setPersonalMetric("health", 100.0); // Artifacts don't degrade normally
    }

    @Override
    public String getEntityClass() {
        return "Artifact";
    }

    @Override
    protected void onTick(WorldStateView world) {
        if (currentHolderId != null) {
            ticksHeld++;

            // Cursed artifacts slowly drain their holder (communicated via events)
            if (cursed && ticksHeld % 5 == 0) {
                addPendingEvent(WorldEvent.builder(WorldEventType.ARTIFACT_ACTIVATED, world.getCurrentTick())
                        .regionId(getRegionId())
                        .sourceEntityId(getId())
                        .targetEntityId(currentHolderId)
                        .priority(EventPriority.NORMAL)
                        .chronicleAnnotation(getName() + " pulses with dark energy, draining its holder")
                        .payload(Map.of("effect", "curse_tick", "cursed", true))
                        .build());
            }

            // Legendary artifacts grant reputation to holder
            if (legendary && ticksHeld % 10 == 0) {
                addPendingEvent(WorldEvent.builder(WorldEventType.LEGEND_BORN, world.getCurrentTick())
                        .regionId(getRegionId())
                        .sourceEntityId(currentHolderId)
                        .priority(EventPriority.BACKGROUND)
                        .chronicleAnnotation("Tales spread of " + currentHolderId + " wielding " + getName())
                        .build());
            }
        }
    }

    /**
     * Transfers this artifact to a new holder, applying/removing granted traits.
     *
     * @param newHolderId the new holder's entity ID (null to drop)
     * @param oldHolder   the previous holder entity (for trait removal)
     * @param newHolder   the new holder entity (for trait application)
     */
    public void transferTo(String newHolderId, Entity oldHolder, Entity newHolder) {
        // Remove traits from old holder
        if (oldHolder != null) {
            for (Trait trait : grantedTraits) {
                oldHolder.removeTrait(trait.getTraitId());
            }
        }

        this.currentHolderId = newHolderId;
        this.ticksHeld = 0;

        // Apply traits to new holder
        if (newHolder != null) {
            for (Trait trait : grantedTraits) {
                newHolder.addTrait(trait);
            }
        }
    }

    /**
     * Adds a trait that this artifact grants to its holder.
     *
     * @param trait the trait to add
     */
    public void addGrantedTrait(Trait trait) {
        grantedTraits.add(trait);
    }

    // --- Getters ---
    public String getArtifactClass() { return artifactClass; }
    public String getCurrentHolderId() { return currentHolderId; }
    public List<Trait> getGrantedTraits() { return List.copyOf(grantedTraits); }
    public boolean isCursed() { return cursed; }
    public boolean isLegendary() { return legendary; }
    public boolean isActivated() { return activated; }
    public void setActivated(boolean activated) { this.activated = activated; }
    public int getTicksHeld() { return ticksHeld; }
}
