package org.jenroth.core.time;

/**
 * Game time, in ticks since the start of the year 1168.
 */
public record Time(long ticks) implements Comparable<Time> {
    public static final int gameStartingYear = 1168;
    public static final Time gameStartingTime = new Time(0, 0, 9); // Game starts at 9am.

    public Time() {
        this(0);
    }

    public Time(int seconds, int minutes, int hours) {
        this(seconds, minutes, hours, 0, 0, 0, 0);
    }

    public Time(int seconds, int minutes, int hours, int days, int weeks, int months, int years) {
        this(Duration.gameSecondsToTicks(seconds, minutes, hours, days, weeks, months, years));
    }

    public Duration toDurationSinceSilence() {
        return Duration.fromYears(gameStartingYear).plus(Duration.fromTicks(ticks));
    }

    public static Time fromDurationSinceSilence(Duration duration) {
        return fromTicks(duration.minus(Duration.fromYears(gameStartingYear)).ticks());
    }

    public static Time fromTicks(long ticks) {
        return new Time(ticks);
    }

    public static Time fromSeconds(int seconds) {
        return new Time(seconds, 0, 0, 0, 0, 0, 0);
    }

    public static Time fromMinutes(int minutes) {
        return new Time(0, minutes, 0, 0, 0, 0, 0);
    }

    public static Time fromHours(int hours) {
        return new Time(0, 0, hours, 0, 0, 0, 0);
    }

    public static Time fromDays(int days) {
        return new Time(0, 0, 0, days, 0, 0, 0);
    }

    public static Time fromMonths(int months) {
        return new Time(0, 0, 0, 0, 0, months, 0);
    }

    public static Time fromYears(int years) {
        return new Time(0, 0, 0, 0, 0, 0, years);
    }

    public long toSeconds() {
        return ticks * Duration.GAME_SECONDS_IN_REALTIME_SECOND / Duration.TICKS_PER_REALTIME_SECOND;
    }

    public long toMinutes() {
        return toSeconds() / 60;
    }

    public long toHours() {
        return toMinutes() / 60;
    }

    public int toDays() {
        return (int) (toHours() / 24);
    }

    public int toWeeks() {
        return toDays() / 7;
    }

    public int toMonths() {
        return toWeeks() / 4;
    }

    public int toYears() {
        return toMonths() / 12;
    }

    public CivilTime toCivilTime() {
        int hour = (int) (toHours() % 24);
        return new CivilTime(
                gameStartingYear + toYears(),
                1 + toMonths() % 12,
                1 + toWeeks() % 4,
                1 + toDays() % 28,
                1 + toDays() % 7,
                hour,
                hour > 12 ? hour - 12 : hour,
                hour >= 12, // 12:00 is 12pm.
                (int) (toMinutes() % 60),
                (int) (toSeconds() % 60));
    }

    public boolean isValid() {
        return ticks > 0;
    }

    public Time plus(Duration r) {
        return fromTicks(ticks + r.ticks());
    }

    public Time minus(Duration r) {
        return fromTicks(ticks - r.ticks());
    }

    public Duration minus(Time r) {
        return Duration.fromTicks(ticks - r.ticks);
    }

    @Override
    public int compareTo(Time r) {
        return Long.compare(ticks, r.ticks);
    }
}
