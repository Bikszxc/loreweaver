package com.loreweaver.decorator;

import com.loreweaver.core.WorldStateView;
import com.loreweaver.entity.Entity;
import com.loreweaver.event.WorldEvent;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Abstract base for all Trait implementations. Provides default no-op hooks
 * and metadata, so concrete traits only override what they need.
 */
public abstract class AbstractTrait implements Trait {

    private final String traitId;
    private final String name;
    private final String description;
    private final String category;
    private final boolean stackable;

    protected AbstractTrait(String traitId, String name, String description, String category) {
        this(traitId, name, description, category, false);
    }

    protected AbstractTrait(String traitId, String name, String description,
                             String category, boolean stackable) {
        this.traitId = traitId;
        this.name = name;
        this.description = description;
        this.category = category;
        this.stackable = stackable;
    }

    @Override
    public void preTickModify(Entity entity, WorldStateView world) { /* no-op by default */ }

    @Override
    public void postTickModify(Entity entity, List<WorldEvent> generatedEvents) { /* no-op by default */ }

    @Override
    public String getTraitId() { return traitId; }

    @Override
    public String getTraitCategory() { return category; }

    @Override
    public boolean isStackable() { return stackable; }

    @Override
    public Map<String, Double> getPassiveStatModifiers() { return Collections.emptyMap(); }

    @Override
    public TraitMetadata getMetadata() {
        return new TraitMetadata(traitId, name, description, category);
    }
}
