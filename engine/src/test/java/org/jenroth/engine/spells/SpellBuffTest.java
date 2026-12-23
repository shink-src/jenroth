package org.jenroth.engine.spells;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.jenroth.core.time.Time;
import org.jenroth.engine.objects.Mastery;

class SpellBuffTest {
    @Test
    void shorterBuffDoesNotReplaceLongerOne() {
        SpellBuff buff = new SpellBuff();
        assertFalse(buff.active());

        assertTrue(buff.apply(Time.fromHours(2), Mastery.MASTERY_NOVICE, 1, 0, 0));
        assertFalse(buff.apply(Time.fromHours(1), Mastery.MASTERY_EXPERT, 2, 0, 1));
        assertEquals(1, buff.power);
        assertTrue(buff.apply(Time.fromHours(2), Mastery.MASTERY_EXPERT, 3, 0, 1));
        assertEquals(3, buff.power);
    }

    @Test
    void expiredBuffStaysActiveUntilReset() {
        SpellBuff buff = new SpellBuff();
        buff.apply(Time.fromHours(1), Mastery.MASTERY_NOVICE, 1, 0, -1);

        assertFalse(buff.isExpired(Time.fromHours(1)));
        assertTrue(buff.isExpired(Time.fromHours(2)));
        assertTrue(buff.active());

        buff.reset();
        assertFalse(buff.active());
        assertFalse(buff.isExpired(Time.fromHours(2)));
    }
}
