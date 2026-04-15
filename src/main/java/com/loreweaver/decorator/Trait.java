package com.loreweaver.decorator;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;
import com.loreweaver.event.WorldEvent;

import java.util.List;
import java.util.Map;

/**
 * Interface for entity traits that modify behavior before and after each tick.
 *
 * <p><strong>Design Pattern</strong>: Decorator Pattern — traits wrap entity behavior
 * by executing modification logic before and after the entity's core tick processing.
 * This was chosen because entities need composable, stackable behavioral modifiers
 * that can be added/removed dynamically (e.g., cursed sword grants GreedyTrait).</p>
 *
 * @see Entity
 */
public interface Trait {

    /**
     * Called before the entity's onTick() — modifies entity state or world perception.
     *
     * @param entity the entity being modified
     * @param world  the read-only world state view
     */
    void preTickModify(Entity entity, WorldStateView world);

    /**
     * Called after the entity's onTick() — can modify generated events or entity state.
     *
     * @param entity          the entity being modified
     * @param generatedEvents the events generated during this tick (mutable list)
     */
    void postTickModify(Entity entity, List<WorldEvent> generatedEvents);

    /**
     * Returns the unique identifier for this trait.
     *
     * @return the trait ID
     */
    String getTraitId();

    /**
     * Returns the category of this trait.
     *
     * @return one of: PHYSICAL, PSYCHOLOGICAL, MAGICAL, SOCIAL, CURSED
     */
    String getTraitCategory();

    /**
     * Returns whether multiple instances of this trait can exist on one entity.
     *
     * @return true if stackable
     */
    boolean isStackable();

    /**
     * Returns passive stat modifiers that are always applied while this trait is active.
     *
     * @return a map of attribute names to modifier values
     */
    Map<String, Double> getPassiveStatModifiers();

    /**
     * Returns metadata about this trait for Chronicle annotation.
     *
     * @return the trait metadata
     */
    TraitMetadata getMetadata();
}
