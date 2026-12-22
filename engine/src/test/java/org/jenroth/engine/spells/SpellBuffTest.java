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
        assertFalse(buff.Active());

        assertTrue(buff.Apply(Time.fromHours(2), Mastery.MASTERY_NOVICE, 1, 0, 0));
        assertFalse(buff.Apply(Time.fromHours(1), Mastery.MASTERY_EXPERT, 2, 0, 1));
        assertEquals(1, buff.power);
        assertTrue(buff.Apply(Time.fromHours(2), Mastery.MASTERY_EXPERT, 3, 0, 1));
        assertEquals(3, buff.power);
    }

    @Test
    void expiredBuffStaysActiveUntilReset() {
        SpellBuff buff = new SpellBuff();
        buff.Apply(Time.fromHours(1), Mastery.MASTERY_NOVICE, 1, 0, -1);

        assertFalse(buff.isExpired(Time.fromHours(1)));
        assertTrue(buff.isExpired(Time.fromHours(2)));
        assertTrue(buff.Active());

        buff.Reset();
        assertFalse(buff.Active());
        assertFalse(buff.isExpired(Time.fromHours(2)));
    }
}
