package org.jenroth.core.time;

import org.jenroth.library.random.RandomEngine;

/**
 * Game duration, in ticks. There are 128 ticks in a realtime second, and game time runs 30 times faster than real time.
 */
public record Duration(long ticks) implements Comparable<Duration> {
    public static final long TICKS_PER_REALTIME_SECOND = 128;
    public static final long GAME_SECONDS_IN_REALTIME_SECOND = 30; // Game time runs 30x faster than real time.

    public Duration() {
        this(0);
    }

    public Duration(int seconds, int minutes, int hours, int days, int weeks, int months, int years) {
        this(gameSecondsToTicks(seconds, minutes, hours, days, weeks, months, years));
    }

    static long gameSecondsToTicks(int seconds, int minutes, int hours, int days, int weeks, int months, int years) {
        long gameSeconds = seconds + 60L * minutes + 3600L * hours + 86400L * days + 604800L * weeks
                + 2419200L * months + 29030400L * years;
        return gameSeconds * TICKS_PER_REALTIME_SECOND / GAME_SECONDS_IN_REALTIME_SECOND;
    }

    public static Duration fromTicks(long ticks) {
        return new Duration(ticks);
    }

    public static Duration fromSeconds(int seconds) {
        return new Duration(seconds, 0, 0, 0, 0, 0, 0);
    }

    public static Duration fromMinutes(int minutes) {
        return new Duration(0, minutes, 0, 0, 0, 0, 0);
    }

    public static Duration fromHours(int hours) {
        return new Duration(0, 0, hours, 0, 0, 0, 0);
    }

    public static Duration fromDays(int days) {
        return new Duration(0, 0, 0, days, 0, 0, 0);
    }

    public static Duration fromMonths(int months) {
        return new Duration(0, 0, 0, 0, 0, months, 0);
    }

    public static Duration fromYears(int years) {
        return new Duration(0, 0, 0, 0, 0, 0, years);
    }

    public long seconds() {
        return ticks * GAME_SECONDS_IN_REALTIME_SECOND / TICKS_PER_REALTIME_SECOND;
    }

    public long minutes() {
        return seconds() / 60;
    }

    public long hours() {
        return minutes() / 60;
    }

    public int days() {
        return (int) (hours() / 24);
    }

    public int weeks() {
        return days() / 7;
    }

    public int months() {
        return weeks() / 4;
    }

    public int years() {
        return months() / 12;
    }

    public static Duration fromRealtimeSeconds(long seconds) {
        return fromTicks(seconds * TICKS_PER_REALTIME_SECOND);
    }

    public static Duration fromRealtimeMilliseconds(long msec) {
        return fromTicks(msec * TICKS_PER_REALTIME_SECOND / 1000);
    }

    public long realtimeSeconds() {
        return ticks / TICKS_PER_REALTIME_SECOND;
    }

    public long realtimeMilliseconds() {
        return ticks * 1000 / TICKS_PER_REALTIME_SECOND;
    }

    public float realtimeSecondsFloat() {
        return ticks / (float) TICKS_PER_REALTIME_SECOND;
    }

    // Unlike with RandomEngine.randomInSegment, two-arg functions below generate a duration in [lo, hi) open interval,
    // not in [lo, hi] segment.

    public static Duration random(RandomEngine rng, Duration hi) {
        return fromTicks(rng.random((int) hi.ticks));
    }

    public static Duration randomRealtimeMilliseconds(RandomEngine rng, long hi) {
        return random(rng, fromRealtimeMilliseconds(hi));
    }

    public static Duration randomRealtimeMilliseconds(RandomEngine rng, long lo, long hi) {
        return fromRealtimeMilliseconds(lo).plus(randomRealtimeMilliseconds(rng, hi - lo));
    }

    public static Duration randomRealtimeSeconds(RandomEngine rng, long hi) {
        return random(rng, fromRealtimeSeconds(hi));
    }

    public static Duration randomRealtimeSeconds(RandomEngine rng, long lo, long hi) {
        return fromRealtimeSeconds(lo).plus(randomRealtimeSeconds(rng, hi - lo));
    }

    public CivilDuration toCivilDuration() {
        return new CivilDuration(days(), (int) (hours() % 24), (int) (minutes() % 60), (int) (seconds() % 60));
    }

    public LongCivilDuration toLongCivilDuration() {
        return new LongCivilDuration(years(), months() % 12, days() % 28, (int) (hours() % 24),
                (int) (minutes() % 60), (int) (seconds() % 60));
    }

    public Duration roundedUp(Duration period) {
        assert period.ticks > 0;
        long p = period.ticks;
        return fromTicks((ticks + p - 1) / p * p);
    }

    public Duration roundedDown(Duration period) {
        assert period.ticks > 0;
        long p = period.ticks;
        return fromTicks(ticks / p * p);
    }

    public Duration plus(Duration r) {
        return fromTicks(ticks + r.ticks);
    }

    public Duration minus(Duration r) {
        return fromTicks(ticks - r.ticks);
    }

    public Duration times(long r) {
        return fromTicks(ticks * r);
    }

    public Duration times(float r) {
        return fromTicks((long) (ticks * r));
    }

    public Duration times(double r) {
        return fromTicks((long) (ticks * r));
    }

    public Duration dividedBy(long r) {
        return fromTicks(ticks / r);
    }

    public Duration dividedBy(float r) {
        return fromTicks((long) (ticks / r));
    }

    public long dividedBy(Duration r) {
        return ticks / r.ticks;
    }

    public Duration mod(Duration r) {
        return fromTicks(ticks % r.ticks);
    }

    public boolean isNonZero() {
        return ticks != 0;
    }

    @Override
    public int compareTo(Duration r) {
        return Long.compare(ticks, r.ticks);
    }
}
