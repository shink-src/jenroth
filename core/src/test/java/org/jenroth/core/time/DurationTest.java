package org.jenroth.core.time;

import java.util.TreeSet;

import org.junit.jupiter.api.Test;
import org.jenroth.library.random.SequentialRandomEngine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DurationTest {
    private static Duration ticks(long ticks) {
        return Duration.fromTicks(ticks);
    }

    @Test
    void gameUnits() {
        // Game time should run 30 times faster than real time, with four-week months and twelve-month years.
        assertEquals(Duration.fromSeconds(30), Duration.fromRealtimeSeconds(1));
        assertEquals(Duration.fromMinutes(1), ticks(256));
        assertEquals(Duration.fromHours(1), Duration.fromMinutes(60));
        assertEquals(Duration.fromDays(1), Duration.fromHours(24));
        assertEquals(new Duration(0, 0, 0, 0, 1, 0, 0), Duration.fromDays(7));
        assertEquals(Duration.fromMonths(1), Duration.fromDays(28));
        assertEquals(Duration.fromYears(1), Duration.fromMonths(12));
    }

    @Test
    void accessors() {
        // Accessors should return whole units, dropping the remainder.
        Duration duration = new Duration(15, 4, 3, 2, 0, 0, 0);
        assertEquals(2, duration.days());
        assertEquals(2 * 24 + 3, duration.hours());
        assertEquals((2 * 24 + 3) * 60 + 4, duration.minutes());
        assertEquals(((2 * 24 + 3) * 60 + 4) * 60 + 15, duration.seconds());

        Duration almostHour = Duration.fromHours(1).minus(ticks(1));
        assertEquals(0, almostHour.hours());
        assertEquals(59, almostHour.minutes());

        Duration longDuration = Duration.fromYears(2).plus(Duration.fromMonths(3));
        assertEquals(2, longDuration.years());
        assertEquals(2 * 12 + 3, longDuration.months());
        assertEquals((2 * 12 + 3) * 4, longDuration.weeks());
    }

    @Test
    void civilDuration() {
        // Civil durations should split a duration into calendar units, and only long ones should count months and years.
        CivilDuration civil = new Duration(15, 4, 3, 30, 0, 0, 0).toCivilDuration();
        assertEquals(new CivilDuration(30, 3, 4, 15), civil);

        LongCivilDuration longCivil = new Duration(15, 4, 3, 2, 1, 5, 1).toLongCivilDuration();
        assertEquals(new LongCivilDuration(1, 5, 9, 3, 4, 15), longCivil);

        LongCivilDuration monthAndTwoDays = Duration.fromDays(30).toLongCivilDuration();
        assertEquals(1, monthAndTwoDays.months());
        assertEquals(2, monthAndTwoDays.days());
    }

    @Test
    void rounding() {
        // Rounding should snap to a multiple of the period, and leave multiples alone.
        Duration hour = Duration.fromHours(1);
        assertEquals(Duration.fromHours(2), Duration.fromMinutes(61).roundedUp(hour));
        assertEquals(hour, Duration.fromMinutes(61).roundedDown(hour));
        assertEquals(Duration.fromHours(2), Duration.fromHours(2).roundedUp(hour));
        assertEquals(Duration.fromHours(2), Duration.fromHours(2).roundedDown(hour));
        assertEquals(new Duration(), new Duration().roundedUp(hour));
    }

    @Test
    void arithmetic() {
        // Durations should add, subtract, scale and compare like numbers, and divide into a whole count and a remainder.
        assertEquals(ticks(7), ticks(3).plus(ticks(4)));
        assertEquals(ticks(-1), ticks(3).minus(ticks(4)));
        assertEquals(ticks(6), ticks(3).times(2));
        assertEquals(ticks(4), ticks(8).times(0.5f));
        assertEquals(ticks(4), ticks(8).dividedBy(2));
        assertEquals(3, ticks(7).dividedBy(ticks(2)));
        assertEquals(ticks(1), ticks(7).mod(ticks(2)));
        assertTrue(ticks(3).compareTo(ticks(4)) < 0);
    }

    @Test
    void validity() {
        // A zero duration should be false, and any other duration true, negative ones included.
        assertFalse(new Duration().isNonZero());
        assertTrue(ticks(1).isNonZero());
        assertTrue(ticks(-1).isNonZero());
    }

    @Test
    void realtime() {
        // Realtime conversions should run at 128 ticks a second, and the integer accessors should drop the remainder.
        assertEquals(ticks(128), Duration.fromRealtimeSeconds(1));
        assertEquals(ticks(16), Duration.fromRealtimeMilliseconds(125));
        assertEquals(125, ticks(16).realtimeMilliseconds());
        assertEquals(7, ticks(1).realtimeMilliseconds());
        assertEquals(1, ticks(255).realtimeSeconds());
        assertEquals(0.5f, ticks(64).realtimeSecondsFloat());
    }

    @Test
    void betweenTicks() {
        // Conversions and arithmetic that land between two ticks should drop the fraction of a tick.
        assertEquals(12, Duration.fromRealtimeMilliseconds(100).ticks());
        assertEquals(8, Duration.fromSeconds(2).ticks());
        assertEquals(3, ticks(7).dividedBy(2).ticks());
        assertEquals(1, ticks(3).times(0.5f).ticks());
    }

    @Test
    void random() {
        // Random durations should hit every whole tick in [lo, hi).
        SequentialRandomEngine rng = new SequentialRandomEngine();

        TreeSet<Duration> secondDraws = new TreeSet<>();
        for (int i = 0; i < 1000; i++)
            secondDraws.add(Duration.randomRealtimeSeconds(rng, 1, 2));
        assertEquals(128, secondDraws.size());
        assertEquals(Duration.fromRealtimeSeconds(1), secondDraws.first());
        assertEquals(Duration.fromRealtimeSeconds(2).minus(ticks(1)), secondDraws.last());

        TreeSet<Duration> millisecondDraws = new TreeSet<>();
        for (int i = 0; i < 1000; i++)
            millisecondDraws.add(Duration.randomRealtimeMilliseconds(rng, 500));
        assertEquals(64, millisecondDraws.size());
        assertEquals(new Duration(), millisecondDraws.first());
        assertEquals(Duration.fromRealtimeMilliseconds(500).minus(ticks(1)), millisecondDraws.last());
    }
}
