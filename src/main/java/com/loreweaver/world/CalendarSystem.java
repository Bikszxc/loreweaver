package com.loreweaver.world;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Calendar system that tracks in-world time, seasons, rituals, and anniversaries.
 *
 * <p>Converts simulation ticks to days, seasons, and years. Provides season modifiers
 * that affect fertility, trade, and disease. Tracks scheduled rituals and
 * anniversary events for Chronicle hooks.</p>
 */
public class CalendarSystem {

    public enum Season {
        SPRING(Map.of("fertility", 1.3, "trade", 1.1, "disease", 0.8)),
        SUMMER(Map.of("fertility", 1.0, "trade", 1.0, "disease", 1.2)),
        AUTUMN(Map.of("fertility", 0.8, "trade", 1.2, "disease", 1.0)),
        WINTER(Map.of("fertility", 0.3, "trade", 0.7, "disease", 0.6));

        private final Map<String, Double> modifiers;

        Season(Map<String, Double> modifiers) {
            this.modifiers = modifiers;
        }

        public Map<String, Double> getModifiers() { return modifiers; }
    }

    /**
     * A scheduled ritual or anniversary event.
     */
    public record ScheduledEvent(int dayOfYear, String name, String description,
                                  String eventType, boolean recurring) {}

    private final int ticksPerDay;
    private final int daysPerSeason;
    private final int seasonsPerYear;
    private final List<ScheduledEvent> scheduledEvents;

    /**
     * Constructs a new CalendarSystem.
     *
     * @param ticksPerDay   number of simulation ticks per in-world day
     * @param daysPerSeason number of days per season
     */
    public CalendarSystem(int ticksPerDay, int daysPerSeason) {
        this.ticksPerDay = ticksPerDay;
        this.daysPerSeason = daysPerSeason;
        this.seasonsPerYear = 4; // Spring, Summer, Autumn, Winter
        this.scheduledEvents = new ArrayList<>();
    }

    /** Default: 10 ticks/day, 30 days/season → 120 days/year. */
    public CalendarSystem() {
        this(10, 30);
    }

    /** Converts a tick to the current day (0-indexed). */
    public int tickToDay(long tick) {
        return (int)(tick / ticksPerDay);
    }

    /** Converts a tick to the current year (0-indexed). */
    public int tickToYear(long tick) {
        int day = tickToDay(tick);
        int daysPerYear = daysPerSeason * seasonsPerYear;
        return day / daysPerYear;
    }

    /** Returns the day of the year (0-indexed). */
    public int getDayOfYear(long tick) {
        int day = tickToDay(tick);
        int daysPerYear = daysPerSeason * seasonsPerYear;
        return day % daysPerYear;
    }

    /** Returns the current season for the given tick. */
    public Season getSeason(long tick) {
        int dayOfYear = getDayOfYear(tick);
        int seasonIndex = dayOfYear / daysPerSeason;
        return Season.values()[seasonIndex % seasonsPerYear];
    }

    /** Returns season modifiers for the current tick. */
    public Map<String, Double> getSeasonModifiers(long tick) {
        return getSeason(tick).getModifiers();
    }

    /** Adds a scheduled event (ritual, festival, etc.). */
    public void addScheduledEvent(ScheduledEvent event) {
        scheduledEvents.add(event);
    }

    /**
     * Returns events scheduled for the current day of year.
     *
     * @param tick the current simulation tick
     * @return list of events that trigger today
     */
    public List<ScheduledEvent> getEventsForTick(long tick) {
        int dayOfYear = getDayOfYear(tick);
        return scheduledEvents.stream()
                .filter(e -> e.dayOfYear() == dayOfYear)
                .toList();
    }

    /**
     * Creates an immutable calendar view for WorldStateView.
     *
     * @param tick the current tick
     * @return a CalendarView snapshot
     */
    public com.loreweaver.core.WorldStateView.CalendarView toView(long tick) {
        return new com.loreweaver.core.WorldStateView.CalendarView(
                tick,
                tickToDay(tick),
                tickToYear(tick),
                getSeason(tick).name(),
                new HashMap<>(getSeasonModifiers(tick))
        );
    }

    // --- Getters ---
    public int getTicksPerDay() { return ticksPerDay; }
    public int getDaysPerSeason() { return daysPerSeason; }
    public int getDaysPerYear() { return daysPerSeason * seasonsPerYear; }
}
