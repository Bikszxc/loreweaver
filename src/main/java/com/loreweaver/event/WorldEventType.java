package com.loreweaver.event;

/**
 * Enumeration of all world event types in the LoreWeaver simulation.
 *
 * <p>Each event type represents a distinct occurrence within the simulation world.
 * Events drive the Observer pattern — the {@link EventBus} dispatches events to
 * subscribed {@link EventHandler} instances based on their type.</p>
 *
 * <p><strong>Design Pattern</strong>: Part of the Observer pattern implementation.
 * Event types serve as the subscription key, enabling fine-grained handler filtering.</p>
 *
 * @see WorldEvent
 * @see EventBus
 */
public enum WorldEventType {

    // --- Entity Lifecycle ---
    /** An entity has died (NPC, wildlife, etc.) */
    ENTITY_DEATH,
    /** A new entity has been born or created */
    ENTITY_BORN,
    /** An entity has moved to a different region */
    ENTITY_MIGRATED,
    /** An entity has sustained an injury */
    ENTITY_INJURED,
    /** An entity has recovered from an injury */
    ENTITY_HEALED,

    // --- Strategy & Trait Changes ---
    /** An entity has switched its decision strategy */
    STRATEGY_CHANGED,
    /** A trait has been added to an entity */
    TRAIT_ADDED,
    /** A trait has been removed from an entity */
    TRAIT_REMOVED,

    // --- Combat ---
    /** Combat has been initiated between entities */
    COMBAT_INITIATED,
    /** A combat encounter has been resolved */
    COMBAT_RESOLVED,
    /** A siege on a settlement has started */
    SIEGE_STARTED,
    /** A siege on a settlement has ended */
    SIEGE_ENDED,

    // --- Diplomacy ---
    /** An alliance has been formed between entities or factions */
    ALLIANCE_FORMED,
    /** An existing alliance has been broken */
    ALLIANCE_BROKEN,
    /** An entity has betrayed an ally */
    BETRAYAL,
    /** A faction has declared war on another */
    WAR_DECLARED,
    /** A peace agreement has been signed */
    PEACE_SIGNED,

    // --- Trade & Economy ---
    /** A trade transaction has been completed */
    TRADE_COMPLETED,
    /** A new trade route has been established */
    TRADE_ROUTE_OPENED,
    /** A trade route has been cut or destroyed */
    TRADE_ROUTE_SEVERED,
    /** A market crash event has occurred */
    MARKET_CRASH,

    // --- Resources ---
    /** A resource node has been exhausted */
    RESOURCE_DEPLETED,
    /** A resource node has regenerated past threshold */
    RESOURCE_RESTORED,

    // --- Settlements ---
    /** A new settlement has been founded */
    SETTLEMENT_FOUNDED,
    /** A settlement has been destroyed */
    SETTLEMENT_DESTROYED,

    // --- Crises ---
    /** A famine has begun in the world */
    FAMINE_STARTED,
    /** A famine has ended */
    FAMINE_ENDED,
    /** A plague has broken out */
    PLAGUE_OUTBREAK,
    /** A plague has been cured or died out */
    PLAGUE_CURED,

    // --- World State ---
    /** The world has transitioned to a new state */
    WORLD_STATE_TRANSITION,
    /** A global metric has crossed a threshold */
    METRIC_THRESHOLD_CROSSED,

    // --- Factions & Politics ---
    /** A new faction has been formed */
    FACTION_FORMED,
    /** A faction has been dissolved */
    FACTION_DISSOLVED,
    /** A faction has split due to internal conflict */
    FACTION_SCHISM,
    /** A coup attempt has been made */
    COUP_ATTEMPTED,
    /** A coup has succeeded */
    COUP_SUCCEEDED,
    /** A succession crisis has been triggered */
    SUCCESSION_CRISIS,
    /** A new ruler has been crowned */
    CORONATION,
    /** An election has been held */
    ELECTION,

    // --- Artifacts ---
    /** A new artifact has been created */
    ARTIFACT_CREATED,
    /** An artifact has changed hands */
    ARTIFACT_TRANSFERRED,
    /** An artifact has been destroyed */
    ARTIFACT_DESTROYED,
    /** An artifact's special power has been activated */
    ARTIFACT_ACTIVATED,

    // --- Prophecy & Religion ---
    /** A prophecy has been issued by a prophet entity */
    PROPHECY_ISSUED,
    /** A prophecy has been fulfilled */
    PROPHECY_FULFILLED,
    /** A prophecy has been subverted or proven false */
    PROPHECY_SUBVERTED,

    // --- Information ---
    /** A rumor has been spread between entities */
    RUMOR_SPREAD,
    /** Misinformation has been detected by an entity */
    MISINFORMATION_DETECTED,
    /** Knowledge has been shared between entities */
    KNOWLEDGE_SHARED,

    // --- Law & Crime ---
    /** A crime has been committed */
    CRIME_COMMITTED,
    /** A trial has been held */
    TRIAL_HELD,
    /** A punishment has been executed */
    PUNISHMENT_EXECUTED,
    /** An entity has been declared an outlaw */
    OUTLAW_DECLARED,

    // --- Legend & Myth ---
    /** An entity has achieved legendary status */
    LEGEND_BORN,
    /** A new myth has been formed from events */
    MYTH_FORMED,
    /** A new religion has been founded */
    RELIGION_FOUNDED,
    /** A deity has been invoked */
    DEITY_INVOKED,

    // --- Environment ---
    /** An ecosystem has collapsed in a region */
    ECOSYSTEM_COLLAPSE,
    /** A natural disaster has struck */
    NATURAL_DISASTER,
    /** A weather event has occurred */
    WEATHER_EVENT,
    /** The season has changed */
    SEASONAL_CHANGE,

    // --- Ambition & Internal ---
    /** An entity has achieved their long-term ambition */
    AMBITION_ACHIEVED,
    /** An entity has failed their long-term ambition */
    AMBITION_FAILED,
    /** An internal conflict between goals has been detected */
    INTERNAL_CONFLICT_DETECTED,

    // --- Dynasty & Lineage ---
    /** A dynasty has been founded */
    DYNASTY_FOUNDED,
    /** A dynasty has ended */
    DYNASTY_ENDED,
    /** A lineage has been established */
    LINEAGE_ESTABLISHED,

    // --- External ---
    /** An event has been injected from an external source (API) */
    EXTERNAL_EVENT_INJECTED,

    // --- Additional Entity Actions ---
    /** An entity has migrated to a new region */
    MIGRATION,
    /** An entity has joined a faction */
    FACTION_MEMBER_JOINED,
    /** A construction project has been completed */
    CONSTRUCTION_COMPLETED,
    /** New knowledge has been discovered */
    KNOWLEDGE_DISCOVERED,
    /** A resource deposit has been discovered */
    RESOURCE_DISCOVERED,
    /** A ritual or religious ceremony has been performed */
    RITUAL_PERFORMED
}
