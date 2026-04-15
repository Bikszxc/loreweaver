package com.loreweaver.entity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * An entity's private world model — what they believe to be true about the world.
 *
 * <p>The knowledge base is built from witnessed events and rumors, tracking facts and
 * beliefs about other entities, regions, and resources. Entities with higher intelligence
 * are better at filtering unreliable information.</p>
 *
 * @see MemoryMap
 */
public class KnowledgeBase {

    /** Known facts about other entities (entityId → set of known fact keys). */
    private final Map<String, Set<String>> entityKnowledge;

    /** Known resource locations (regionId → resource types known to exist). */
    private final Map<String, Set<String>> resourceKnowledge;

    /** Known faction allegiances (entityId → factionId they believe the entity belongs to). */
    private final Map<String, String> factionKnowledge;

    /** General world facts (key → value). */
    private final Map<String, Object> worldFacts;

    /**
     * Constructs an empty KnowledgeBase.
     */
    public KnowledgeBase() {
        this.entityKnowledge = new HashMap<>();
        this.resourceKnowledge = new HashMap<>();
        this.factionKnowledge = new HashMap<>();
        this.worldFacts = new HashMap<>();
    }

    /** Records knowledge about an entity. */
    public void learnAboutEntity(String entityId, String factKey) {
        entityKnowledge.computeIfAbsent(entityId, k -> new HashSet<>()).add(factKey);
    }

    /** Records knowledge about resources in a region. */
    public void learnAboutResource(String regionId, String resourceType) {
        resourceKnowledge.computeIfAbsent(regionId, k -> new HashSet<>()).add(resourceType);
    }

    /** Records an entity's faction allegiance. */
    public void learnFactionAllegiance(String entityId, String factionId) {
        factionKnowledge.put(entityId, factionId);
    }

    /** Records a general world fact. */
    public void learnWorldFact(String key, Object value) {
        worldFacts.put(key, value);
    }

    /** Checks if this entity knows something about the given entity. */
    public boolean knowsAboutEntity(String entityId) {
        return entityKnowledge.containsKey(entityId);
    }

    /** Returns known facts about an entity. */
    public Set<String> getEntityFacts(String entityId) {
        return entityKnowledge.getOrDefault(entityId, Set.of());
    }

    /** Returns known resource types in a region. */
    public Set<String> getKnownResources(String regionId) {
        return resourceKnowledge.getOrDefault(regionId, Set.of());
    }

    /** Returns the believed faction of an entity. */
    public String getKnownFaction(String entityId) {
        return factionKnowledge.get(entityId);
    }

    /** Creates a deep copy. */
    public KnowledgeBase copy() {
        KnowledgeBase copy = new KnowledgeBase();
        entityKnowledge.forEach((k, v) -> copy.entityKnowledge.put(k, new HashSet<>(v)));
        resourceKnowledge.forEach((k, v) -> copy.resourceKnowledge.put(k, new HashSet<>(v)));
        copy.factionKnowledge.putAll(this.factionKnowledge);
        copy.worldFacts.putAll(this.worldFacts);
        return copy;
    }
}
