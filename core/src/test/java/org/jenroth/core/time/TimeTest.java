package org.jenroth.core.time;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimeTest {
    @Test
    void GameStart() {
        // A new game should start at 9am on the first day of 1168.
        CivilTime civil = Time.gameStartingTime.toCivilTime();
        assertEquals(1168, civil.year());
        assertEquals(1, civil.month());
        assertEquals(1, civil.day());
        assertEquals(9, civil.hour());
        assertEquals(0, civil.minute());
        assertEquals(0, civil.second());
    }

    @Test
    void AmPm() {
        // Noon should be 12pm, and the afternoon hours should count from 1pm.
        int[][] cases = {{11, 11, 0}, {12, 12, 1}, {13, 1, 1}, {23, 11, 1}};
        for (int[] c : cases) {
            CivilTime civil = Time.fromHours(c[0]).toCivilTime();
            assertEquals(c[0], civil.hour());
            assertEquals(c[1], civil.hourAmPm());
            assertEquals(c[2] == 1, civil.isPm());
        }
    }

    @Test
    void Calendar() {
        // Days should roll into seven-day weeks, four-week months and twelve-month years.
        CivilTime secondWeek = Time.fromDays(7).toCivilTime();
        assertEquals(2, secondWeek.week());
        assertEquals(8, secondWeek.day());
        assertEquals(1, secondWeek.dayOfWeek());

        CivilTime secondMonth = Time.fromDays(28).toCivilTime();
        assertEquals(2, secondMonth.month());
        assertEquals(1, secondMonth.week());
        assertEquals(1, secondMonth.day());

        CivilTime secondYear = Time.fromYears(1).toCivilTime();
        assertEquals(1169, secondYear.year());
        assertEquals(1, secondYear.month());
        assertEquals(1, secondYear.day());
    }

    @Test
    void Arithmetic() {
        // A duration should move a time later when added and back when subtracted, and the two times should differ by it.
        Time later = Time.gameStartingTime.plus(Duration.fromHours(2));
        assertEquals(Duration.fromHours(2), later.minus(Time.gameStartingTime));
        assertEquals(Time.gameStartingTime, later.minus(Duration.fromHours(2)));
        assertTrue(later.compareTo(Time.gameStartingTime) > 0);

        Time time = Time.gameStartingTime;
        time = time.plus(Duration.fromDays(3));
        time = time.minus(Duration.fromDays(1));
        assertEquals(Time.gameStartingTime.plus(Duration.fromDays(2)), time);
    }

    @Test
    void GameUnits() {
        // Times and durations should convert game units the same way.
        assertEquals(Duration.fromSeconds(1), Time.fromSeconds(1).minus(new Time()));
        assertEquals(Duration.fromMinutes(1), Time.fromMinutes(1).minus(new Time()));
        assertEquals(Duration.fromHours(1), Time.fromHours(1).minus(new Time()));
        assertEquals(Duration.fromDays(1), Time.fromDays(1).minus(new Time()));
        assertEquals(Duration.fromMonths(1), Time.fromMonths(1).minus(new Time()));
        assertEquals(Duration.fromYears(1), Time.fromYears(1).minus(new Time()));
    }

    @Test
    void DurationSinceSilence() {
        // Time counts from 1168, so a duration since the Silence should add 1168 years and convert back unchanged.
        assertEquals(1168, Time.gameStartingTime.toDurationSinceSilence().years());
        assertEquals(Time.gameStartingTime,
                Time.fromDurationSinceSilence(Time.gameStartingTime.toDurationSinceSilence()));
    }

    @Test
    void Validity() {
        // A default-constructed time should be invalid, and any later time valid.
        assertFalse(new Time().isValid());
        assertTrue(Time.fromTicks(1).isValid());
        assertTrue(Time.gameStartingTime.isValid());
    }
}
