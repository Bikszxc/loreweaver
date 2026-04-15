package com.loreweaver.social;

import java.util.ArrayList;
import java.util.List;

/**
 * Legal system with laws, crime tracking, and punishment mechanics.
 */
public class LegalSystem {

    /**
     * Represents a law with severity and punishment type.
     */
    public record Law(String lawId, String name, String crimeType,
                       double severity, String punishment) {}

    /**
     * A crime record logged against an entity.
     */
    public record CrimeRecord(String criminalId, String crimeType, long tick,
                                boolean detected, boolean punished, String punishment) {}

    private final String regionId;
    private final List<Law> laws;
    private final List<CrimeRecord> crimeRecords;
    private double enforcementStrength; // 0.0–1.0, higher = more detection

    /**
     * Constructs a new LegalSystem for a region.
     */
    public LegalSystem(String regionId) {
        this.regionId = regionId;
        this.laws = new ArrayList<>();
        this.crimeRecords = new ArrayList<>();
        this.enforcementStrength = 0.5;

        // Default laws
        laws.add(new Law("law_theft", "Anti-Theft", "STEAL", 0.5, "IMPRISONMENT"));
        laws.add(new Law("law_murder", "Anti-Murder", "KILL", 1.0, "EXECUTION"));
        laws.add(new Law("law_betrayal", "Anti-Betrayal", "BETRAY", 0.7, "EXILE"));
        laws.add(new Law("law_heresy", "Anti-Heresy", "HERESY", 0.6, "EXCOMMUNICATION"));
    }

    /** Adds a custom law. */
    public void addLaw(Law law) { laws.add(law); }

    /**
     * Checks if an action type constitutes a crime and records it.
     *
     * @param criminalId  the entity committing the act
     * @param actionType  the type of action
     * @param tick        the current tick
     * @return the crime record if a crime was committed, empty otherwise
     */
    public java.util.Optional<CrimeRecord> checkAndRecord(String criminalId, String actionType, long tick) {
        for (Law law : laws) {
            if (law.crimeType().equalsIgnoreCase(actionType)) {
                boolean detected = Math.random() < enforcementStrength;
                CrimeRecord record = new CrimeRecord(
                        criminalId, law.crimeType(), tick,
                        detected, false, law.punishment()
                );
                crimeRecords.add(record);
                return java.util.Optional.of(record);
            }
        }
        return java.util.Optional.empty();
    }

    /** Returns all crimes by a specific entity. */
    public List<CrimeRecord> getCrimesBy(String entityId) {
        return crimeRecords.stream()
                .filter(r -> r.criminalId().equals(entityId))
                .toList();
    }

    /** Returns all undetected crimes. */
    public List<CrimeRecord> getUndetectedCrimes() {
        return crimeRecords.stream()
                .filter(r -> !r.detected())
                .toList();
    }

    // --- Getters ---
    public String getRegionId() { return regionId; }
    public List<Law> getLaws() { return List.copyOf(laws); }
    public List<CrimeRecord> getCrimeRecords() { return List.copyOf(crimeRecords); }
    public double getEnforcementStrength() { return enforcementStrength; }
    public void setEnforcementStrength(double s) { this.enforcementStrength = Math.max(0, Math.min(1, s)); }
}
