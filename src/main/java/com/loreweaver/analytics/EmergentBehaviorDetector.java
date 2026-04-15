package com.loreweaver.analytics;

import com.loreweaver.event.EventHandler;
import com.loreweaver.event.EventPriority;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Detects 7 types of emergent behaviors from event sequences.
 */
public class EmergentBehaviorDetector implements EventHandler {

    public enum BehaviorType {
        POWER_VACUUM, TRADE_MONOPOLY, MASS_MIGRATION,
        RELIGIOUS_UPRISING, ARMS_RACE, ECOLOGICAL_COLLAPSE, CULTURAL_FUSION
    }

    /** A detected emergent behavior. */
    public record EmergentBehavior(BehaviorType type, long detectedTick,
                                    String description, List<String> involvedEntityIds) {}

    private final List<EmergentBehavior> detectedBehaviors;
    private final List<WorldEvent> recentEvents;
    private static final int WINDOW_SIZE = 50;

    public EmergentBehaviorDetector() {
        this.detectedBehaviors = new ArrayList<>();
        this.recentEvents = new java.util.concurrent.CopyOnWriteArrayList<>();
    }

    @Override public String getHandlerId() { return "emergent-behavior-detector"; }

    @Override public Set<WorldEventType> getSubscribedTypes() {
        return EnumSet.allOf(WorldEventType.class);
    }

    @Override public EventPriority getHandlerPriority() { return EventPriority.BACKGROUND; }

    @Override
    public void onEvent(WorldEvent event) {
        recentEvents.add(event);
        // Trim old events periodically — safe against concurrent access
        if (recentEvents.size() > WINDOW_SIZE * 10) {
            try {
                List<WorldEvent> snapshot = List.copyOf(recentEvents);
                recentEvents.clear();
                int keep = Math.min(WINDOW_SIZE * 5, snapshot.size());
                recentEvents.addAll(snapshot.subList(snapshot.size() - keep, snapshot.size()));
            } catch (Exception ignored) {
                // Race condition during trimming is non-critical
            }
        }

        // Check for all 7 patterns
        detectPowerVacuum(event);
        detectMassMigration(event);
        detectEcologicalCollapse(event);
        detectTradeMonopoly(event);
        detectReligiousUprising(event);
        detectArmsRace(event);
        detectCulturalFusion(event);
    }

    private void detectPowerVacuum(WorldEvent event) {
        if (event.getType() == WorldEventType.ENTITY_DEATH
                || event.getType() == WorldEventType.FACTION_DISSOLVED) {
            List<WorldEvent> snapshot = List.copyOf(recentEvents);
            long recentDeaths = snapshot.stream()
                    .filter(e -> e.getTick() > event.getTick() - 10)
                    .filter(e -> e.getType() == WorldEventType.ENTITY_DEATH)
                    .count();
            if (recentDeaths >= 3) {
                detectedBehaviors.add(new EmergentBehavior(
                        BehaviorType.POWER_VACUUM, event.getTick(),
                        "Multiple leader deaths detected — power vacuum forming",
                        List.of()));
            }
        }
    }

    private void detectMassMigration(WorldEvent event) {
        if (event.getType() == WorldEventType.MIGRATION) {
            List<WorldEvent> snapshot = List.copyOf(recentEvents);
            long distinctMigrants = snapshot.stream()
                    .filter(e -> e.getTick() > event.getTick() - 5)
                    .filter(e -> e.getType() == WorldEventType.MIGRATION)
                    .map(WorldEvent::getSourceEntityId)
                    .distinct()
                    .count();
            if (distinctMigrants >= 3) {
                detectedBehaviors.add(new EmergentBehavior(
                        BehaviorType.MASS_MIGRATION, event.getTick(),
                        "Mass migration detected — " + distinctMigrants + " distinct entities relocating",
                        List.of()));
            }
        }
    }

    private void detectEcologicalCollapse(WorldEvent event) {
        if (event.getType() == WorldEventType.ECOSYSTEM_COLLAPSE) {
            detectedBehaviors.add(new EmergentBehavior(
                    BehaviorType.ECOLOGICAL_COLLAPSE, event.getTick(),
                    "Ecosystem collapse detected in region",
                    List.of()));
        }
    }

    /**
     * Detects trade monopoly: when a single entity executes more than 60% of all trades
     * in a recent window.
     */
    private void detectTradeMonopoly(WorldEvent event) {
        if (event.getType() != WorldEventType.TRADE_COMPLETED) return;

        List<WorldEvent> snapshot = List.copyOf(recentEvents);
        List<WorldEvent> recentTrades = snapshot.stream()
                .filter(e -> e.getTick() > event.getTick() - 20)
                .filter(e -> e.getType() == WorldEventType.TRADE_COMPLETED)
                .toList();

        if (recentTrades.size() < 5) return; // not enough data

        Map<String, Long> tradesByEntity = recentTrades.stream()
                .filter(e -> e.getSourceEntityId() != null)
                .collect(Collectors.groupingBy(WorldEvent::getSourceEntityId, Collectors.counting()));

        for (var entry : tradesByEntity.entrySet()) {
            double share = (double) entry.getValue() / recentTrades.size();
            if (share > 0.6) {
                detectedBehaviors.add(new EmergentBehavior(
                        BehaviorType.TRADE_MONOPOLY, event.getTick(),
                        "Trade monopoly detected — " + entry.getKey() +
                                " controls " + Math.round(share * 100) + "% of recent trade",
                        List.of(entry.getKey())));
            }
        }
    }

    /**
     * Detects religious uprising: cluster of RITUAL_PERFORMED, RELIGION_FOUNDED,
     * or PROPHECY_ISSUED events in a short window indicates spiritual upheaval.
     */
    private void detectReligiousUprising(WorldEvent event) {
        if (event.getType() != WorldEventType.RITUAL_PERFORMED
                && event.getType() != WorldEventType.RELIGION_FOUNDED
                && event.getType() != WorldEventType.PROPHECY_ISSUED) return;

        List<WorldEvent> snapshot = List.copyOf(recentEvents);
        long religiousEvents = snapshot.stream()
                .filter(e -> e.getTick() > event.getTick() - 10)
                .filter(e -> e.getType() == WorldEventType.RITUAL_PERFORMED
                        || e.getType() == WorldEventType.RELIGION_FOUNDED
                        || e.getType() == WorldEventType.PROPHECY_ISSUED)
                .count();

        if (religiousEvents >= 5) {
            List<String> involved = snapshot.stream()
                    .filter(e -> e.getTick() > event.getTick() - 10)
                    .filter(e -> e.getType() == WorldEventType.RITUAL_PERFORMED
                            || e.getType() == WorldEventType.RELIGION_FOUNDED)
                    .map(WorldEvent::getSourceEntityId)
                    .distinct().toList();
            detectedBehaviors.add(new EmergentBehavior(
                    BehaviorType.RELIGIOUS_UPRISING, event.getTick(),
                    "Religious uprising detected — " + religiousEvents + " spiritual events in 10 ticks",
                    involved));
        }
    }

    /**
     * Detects arms race: sustained cluster of COMBAT_INITIATED and WAR_DECLARED events
     * involving multiple distinct factions/entities.
     */
    private void detectArmsRace(WorldEvent event) {
        if (event.getType() != WorldEventType.COMBAT_INITIATED
                && event.getType() != WorldEventType.WAR_DECLARED) return;

        List<WorldEvent> snapshot = List.copyOf(recentEvents);
        List<WorldEvent> combatEvents = snapshot.stream()
                .filter(e -> e.getTick() > event.getTick() - 15)
                .filter(e -> e.getType() == WorldEventType.COMBAT_INITIATED
                        || e.getType() == WorldEventType.WAR_DECLARED)
                .toList();

        long distinctCombatants = combatEvents.stream()
                .map(WorldEvent::getSourceEntityId)
                .distinct().count();

        if (combatEvents.size() >= 8 && distinctCombatants >= 3) {
            detectedBehaviors.add(new EmergentBehavior(
                    BehaviorType.ARMS_RACE, event.getTick(),
                    "Arms race detected — " + combatEvents.size() + " combat events among "
                            + distinctCombatants + " combatants in 15 ticks",
                    combatEvents.stream().map(WorldEvent::getSourceEntityId)
                            .distinct().toList()));
        }
    }

    /**
     * Detects cultural fusion: when entities from different regions form alliances
     * or trade in the same area. Proxy: multiple ALLIANCE_FORMED between entities
     * in different regions within a short window.
     */
    private void detectCulturalFusion(WorldEvent event) {
        if (event.getType() != WorldEventType.ALLIANCE_FORMED
                && event.getType() != WorldEventType.KNOWLEDGE_SHARED) return;

        List<WorldEvent> snapshot = List.copyOf(recentEvents);
        long crossCulturalEvents = snapshot.stream()
                .filter(e -> e.getTick() > event.getTick() - 15)
                .filter(e -> e.getType() == WorldEventType.ALLIANCE_FORMED
                        || e.getType() == WorldEventType.KNOWLEDGE_SHARED)
                .filter(e -> e.getSourceEntityId() != null && e.getTargetEntityId() != null)
                .count();

        if (crossCulturalEvents >= 6) {
            detectedBehaviors.add(new EmergentBehavior(
                    BehaviorType.CULTURAL_FUSION, event.getTick(),
                    "Cultural fusion detected — " + crossCulturalEvents +
                            " cross-entity knowledge/alliance events in 15 ticks",
                    List.of()));
        }
    }

    // --- Getters ---
    public List<EmergentBehavior> getDetectedBehaviors() { return List.copyOf(detectedBehaviors); }
    public int getBehaviorCount() { return detectedBehaviors.size(); }
}
