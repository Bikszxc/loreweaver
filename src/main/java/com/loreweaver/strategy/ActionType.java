package com.loreweaver.strategy;

/**
 * Enumeration of all possible entity action types returned by strategies.
 *
 * <p>Each action type maps to concrete world state changes that are resolved
 * during the write phase of the simulation tick.</p>
 *
 * @see StrategyAction
 * @see DecisionStrategy
 */
public enum ActionType {
    ATTACK,
    TRADE,
    MIGRATE,
    ALLY,
    BETRAY,
    HARVEST,
    BUILD,
    COMMUNICATE,
    STEAL,
    PRAY,
    RESEARCH,
    RECRUIT,
    FLEE,
    BROADCAST_RUMOR,
    CRAFT_ARTIFACT,
    DECLARE_WAR,
    SUE_FOR_PEACE,
    REST,
    EAT,
    /** Entity attempts to produce offspring; triggers {@code ENTITY_BORN} event and lineage inheritance. */
    REPRODUCE
}
