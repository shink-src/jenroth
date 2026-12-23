package org.jenroth.utility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FlagsTest {
    private enum Flag implements IntEnum {
        ONE(0x1), TWO(0x2), HIGH(0x80000000);

        private final int value;

        Flag(int value) {
            this.value = value;
        }

        @Override
        public int value() {
            return value;
        }
    }

    @Test
    void operations() {
        Flags<Flag> none = Flags.none();
        assertTrue(none.isEmpty());
        assertEquals(0, none.value());

        Flags<Flag> flags = Flags.of(Flag.ONE, Flag.HIGH);
        assertEquals(0x80000001, flags.value());
        assertTrue(flags.has(Flag.ONE));
        assertFalse(flags.has(Flag.TWO));
        assertTrue(flags.has(Flag.HIGH));
        assertTrue(flags.hasAny(Flags.of(Flag.TWO, Flag.HIGH)));
        assertFalse(flags.hasAny(Flags.of(Flag.TWO)));

        assertEquals(0x80000003, flags.with(Flag.TWO).value());
        assertEquals(0x80000003, flags.with(Flags.of(Flag.TWO)).value());
        assertEquals(0x80000001, flags.with(Flag.TWO, false).value());
        assertEquals(0x80000000, flags.without(Flag.ONE).value());
        assertEquals(0, flags.without(flags).value());
        assertEquals(0x1, flags.and(Flag.ONE).value());
        assertEquals(0x80000000, flags.and(Flags.of(Flag.HIGH, Flag.TWO)).value());
        assertEquals(0x7FFFFFFE, flags.inverted().value());

        assertEquals(Flags.of(Flag.HIGH, Flag.ONE), flags);
        assertEquals(flags, Flags.<Flag>fromValue(0x80000001));
    }
}
