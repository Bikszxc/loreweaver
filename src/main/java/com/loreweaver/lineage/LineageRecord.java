package com.loreweaver.lineage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Tracks lineage records (parents, children, inheritance).
 */
public class LineageRecord {

    private final String entityId;
    private final String entityName;
    private String parent1Id;
    private String parent2Id;
    private final List<String> childrenIds;
    private final Map<String, Object> inheritedTraits;
    private String dynastyId;

    public LineageRecord(String entityId, String entityName) {
        this.entityId = entityId;
        this.entityName = entityName;
        this.childrenIds = new ArrayList<>();
        this.inheritedTraits = new HashMap<>();
    }

    public void setParents(String p1, String p2) { this.parent1Id = p1; this.parent2Id = p2; }
    public void addChild(String childId) { childrenIds.add(childId); }
    public void addInheritedTrait(String traitId, Object value) { inheritedTraits.put(traitId, value); }

    // --- Getters ---
    public String getEntityId() { return entityId; }
    public String getEntityName() { return entityName; }
    public Optional<String> getParent1Id() { return Optional.ofNullable(parent1Id); }
    public Optional<String> getParent2Id() { return Optional.ofNullable(parent2Id); }
    public List<String> getChildrenIds() { return List.copyOf(childrenIds); }
    public Map<String, Object> getInheritedTraits() { return Map.copyOf(inheritedTraits); }
    public String getDynastyId() { return dynastyId; }
    public void setDynastyId(String id) { this.dynastyId = id; }
}
