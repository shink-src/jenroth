package org.jenroth.utility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class IntEnumTest {
    private enum Aliased implements IntEnum {
        FIRST(-1), SECOND(5), SECOND_ALIAS(5), LAST(100);

        private final int value;

        Aliased(int value) {
            this.value = value;
        }

        @Override
        public int value() {
            return value;
        }
    }

    @Test
    void lookup() {
        assertSame(Aliased.FIRST, IntEnum.of(Aliased.class, -1));
        assertSame(Aliased.LAST, IntEnum.of(Aliased.class, 100));
        assertSame(Aliased.SECOND, IntEnum.of(Aliased.class, 5)); // Aliases resolve to the first constant.
        assertSame(Aliased.LAST, IntEnum.ofOrNull(Aliased.class, 100));
        assertNull(IntEnum.ofOrNull(Aliased.class, 0));
        OeException e = assertThrows(OeException.class, () -> IntEnum.of(Aliased.class, 7));
        assertEquals("Invalid Aliased value 7", e.getMessage());
    }
}
