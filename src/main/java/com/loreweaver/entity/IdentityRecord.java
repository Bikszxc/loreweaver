package com.loreweaver.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Records an entity's identity information including titles, epithets, beliefs, and honor.
 *
 * <p>Titles and epithets are dynamically updated by the {@code ChronicleAggregator} when
 * reputation thresholds are crossed or landmark events occur.</p>
 *
 * @see com.loreweaver.chronicle.ChronicleAggregator
 */
public class IdentityRecord {

    private final String trueName;
    private String title;
    private String epithet;
    private final String culturalIdentity;
    private final BeliefSystem beliefs;
    private final HonorCode honorCode;
    private String secretIdentity;
    private final List<String> aliases;

    /**
     * Constructs a new IdentityRecord.
     *
     * @param trueName         the entity's birth name
     * @param culturalIdentity the regionId of birth
     * @param beliefs          the entity's belief system
     */
    public IdentityRecord(String trueName, String culturalIdentity, BeliefSystem beliefs) {
        this.trueName = trueName;
        this.title = null;
        this.epithet = null;
        this.culturalIdentity = culturalIdentity;
        this.beliefs = beliefs;
        this.honorCode = new HonorCode();
        this.secretIdentity = null;
        this.aliases = new ArrayList<>();
    }

    /** Sets a new dynamic title (e.g., "Lord of Valdris"). */
    public void setTitle(String title) { this.title = title; }

    /** Sets a new epithet generated from Chronicle events (e.g., "The Undying"). */
    public void setEpithet(String epithet) { this.epithet = epithet; }

    /** Sets a hidden role revealed under specific conditions. */
    public void setSecretIdentity(String secretIdentity) { this.secretIdentity = secretIdentity; }

    /** Adds an alias to this entity's identity. */
    public void addAlias(String alias) { aliases.add(alias); }

    /**
     * Returns the display name: title + trueName + epithet, if available.
     *
     * @return the formatted display name
     */
    public String getDisplayName() {
        StringBuilder sb = new StringBuilder();
        if (title != null) sb.append(title).append(" ");
        sb.append(trueName);
        if (epithet != null) sb.append(", ").append(epithet);
        return sb.toString();
    }

    /**
     * Creates a deep copy of this identity record.
     *
     * @return a new IdentityRecord with identical values
     */
    public IdentityRecord copy() {
        IdentityRecord copy = new IdentityRecord(trueName, culturalIdentity, beliefs.copy());
        copy.title = this.title;
        copy.epithet = this.epithet;
        copy.secretIdentity = this.secretIdentity;
        copy.aliases.addAll(this.aliases);
        return copy;
    }

    // --- Getters ---
    public String getTrueName() { return trueName; }
    public String getTitle() { return title; }
    public String getEpithet() { return epithet; }
    public String getCulturalIdentity() { return culturalIdentity; }
    public BeliefSystem getBeliefs() { return beliefs; }
    public HonorCode getHonorCode() { return honorCode; }
    public String getSecretIdentity() { return secretIdentity; }
    public List<String> getAliases() { return Collections.unmodifiableList(aliases); }

    @Override
    public String toString() {
        return getDisplayName();
    }
}
