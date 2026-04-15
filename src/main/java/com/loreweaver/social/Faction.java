package com.loreweaver.social;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Represents a faction with hierarchy, diplomacy, and succession rules.
 */
public class Faction {

    public enum HierarchyStructure { MONARCHY, COUNCIL, THEOCRACY, MILITARY, ANARCHIST }
    public enum DiplomacyState { PEACE, WAR, ALLIANCE, COLD_WAR, TRADE_EMBARGO }
    public enum SuccessionRule { HEREDITARY, ELECTIVE, STRONGEST, DIVINE_APPOINTMENT, MERITOCRATIC }

    private final String factionId;
    private final String name;
    private HierarchyStructure hierarchy;
    private SuccessionRule successionRule;
    private String leaderId;
    private final List<String> memberIds;
    private final Map<String, DiplomacyState> diplomacy; // factionId → state
    private final Ideology ideology;
    private double stability; // 0.0 (civil war) to 1.0 (stable)
    private double treasury;

    /**
     * Constructs a new Faction.
     */
    public Faction(String factionId, String name, HierarchyStructure hierarchy,
                    SuccessionRule successionRule, Ideology ideology) {
        this.factionId = factionId;
        this.name = name;
        this.hierarchy = hierarchy;
        this.successionRule = successionRule;
        this.ideology = ideology;
        this.memberIds = new ArrayList<>();
        this.diplomacy = new HashMap<>();
        this.stability = 0.8;
        this.treasury = 100.0;
    }

    /** Adds a member to the faction. */
    public void addMember(String entityId) {
        if (!memberIds.contains(entityId)) {
            memberIds.add(entityId);
        }
    }

    /** Removes a member from the faction. */
    public void removeMember(String entityId) {
        memberIds.remove(entityId);
    }

    /** Sets diplomatic state with another faction. */
    public void setDiplomacy(String otherFactionId, DiplomacyState state) {
        diplomacy.put(otherFactionId, state);
    }

    /** Gets diplomatic state with another faction. */
    public DiplomacyState getDiplomacy(String otherFactionId) {
        return diplomacy.getOrDefault(otherFactionId, DiplomacyState.PEACE);
    }

    /** Checks if at war with another faction. */
    public boolean isAtWarWith(String otherFactionId) {
        return getDiplomacy(otherFactionId) == DiplomacyState.WAR;
    }

    /** Checks ideological compatibility with another faction. */
    public double getCompatibility(Faction other) {
        return this.ideology.computeCompatibility(other.ideology);
    }

    /** Modifies faction stability. */
    public void modifyStability(double delta) {
        stability = Math.max(0.0, Math.min(1.0, stability + delta));
    }

    /** Modifies faction treasury. */
    public void modifyTreasury(double delta) {
        treasury = Math.max(0.0, treasury + delta);
    }

    /**
     * Determines the next leader based on succession rule.
     *
     * @param candidates available candidate entity IDs + strength scores
     * @return the chosen successor entity ID, if any
     */
    public Optional<String> determineSuccessor(Map<String, Double> candidates) {
        if (candidates.isEmpty()) return Optional.empty();
        return switch (successionRule) {
            case HEREDITARY -> Optional.empty(); // Requires lineage lookup externally
            case STRONGEST -> candidates.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey);
            case ELECTIVE -> Optional.of(candidates.keySet().iterator().next()); // Placeholder
            case DIVINE_APPOINTMENT -> Optional.empty(); // Requires prophecy subsystem
            case MERITOCRATIC -> candidates.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey);
        };
    }

    // --- Getters ---
    public String getFactionId() { return factionId; }
    public String getName() { return name; }
    public HierarchyStructure getHierarchy() { return hierarchy; }
    public SuccessionRule getSuccessionRule() { return successionRule; }
    public String getLeaderId() { return leaderId; }
    public void setLeaderId(String leaderId) { this.leaderId = leaderId; }
    public List<String> getMemberIds() { return List.copyOf(memberIds); }
    public int getMemberCount() { return memberIds.size(); }
    public Map<String, DiplomacyState> getDiplomacyMap() { return Map.copyOf(diplomacy); }
    public Ideology getIdeology() { return ideology; }
    public double getStability() { return stability; }
    public double getTreasury() { return treasury; }
    public void setHierarchy(HierarchyStructure h) { this.hierarchy = h; }
    public void setSuccessionRule(SuccessionRule s) { this.successionRule = s; }
}
