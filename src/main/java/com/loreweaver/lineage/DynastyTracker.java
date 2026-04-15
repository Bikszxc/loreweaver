package com.loreweaver.lineage;

import com.loreweaver.event.EventHandler;
import com.loreweaver.event.EventPriority;
import com.loreweaver.event.WorldEvent;
import com.loreweaver.event.WorldEventType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * EventHandler that tracks dynasties and succession crises.
 */
public class DynastyTracker implements EventHandler {

    /** A dynasty record. */
    public record Dynasty(String dynastyId, String founderEntityId, String founderName,
                           long foundedTick, List<String> memberIds, boolean active) {}

    private final Map<String, Dynasty> dynasties;
    private final Map<String, LineageRecord> lineageRecords;
    private int nextDynastyId;

    public DynastyTracker() {
        this.dynasties = new HashMap<>();
        this.lineageRecords = new HashMap<>();
        this.nextDynastyId = 0;
    }

    @Override public String getHandlerId() { return "dynasty-tracker"; }

    @Override public Set<WorldEventType> getSubscribedTypes() {
        return Set.of(WorldEventType.ENTITY_BORN, WorldEventType.ENTITY_DEATH,
                WorldEventType.DYNASTY_FOUNDED, WorldEventType.DYNASTY_ENDED,
                WorldEventType.CORONATION, WorldEventType.SUCCESSION_CRISIS);
    }

    @Override public EventPriority getHandlerPriority() { return EventPriority.NORMAL; }

    @Override
    public void onEvent(WorldEvent event) {
        switch (event.getType()) {
            case DYNASTY_FOUNDED -> {
                String dynastyId = "dynasty_" + (nextDynastyId++);
                String founderId = event.getSourceEntityId();
                dynasties.put(dynastyId, new Dynasty(
                        dynastyId, founderId, founderId, event.getTick(),
                        new ArrayList<>(List.of(founderId)), true));
            }
            case ENTITY_BORN -> {
                String entityId = event.getSourceEntityId();
                if (entityId != null) {
                    lineageRecords.putIfAbsent(entityId, new LineageRecord(entityId, entityId));
                }
            }
            case ENTITY_DEATH -> {
                // Could trigger succession crisis if entity was a ruler
            }
            default -> { /* tracked for history */ }
        }
    }

    public void registerLineage(LineageRecord record) {
        lineageRecords.put(record.getEntityId(), record);
    }
    
    public Optional<LineageRecord> getLineage(String entityId) {
        return Optional.ofNullable(lineageRecords.get(entityId));
    }

    public List<Dynasty> getActiveDynasties() {
        return dynasties.values().stream().filter(Dynasty::active).toList();
    }

    public Map<String, Dynasty> getAllDynasties() { return Map.copyOf(dynasties); }
}
