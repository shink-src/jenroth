package org.jenroth.library.geometry;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class VecTest {
    @Test
    void IntegerLengthOverflow() {
        // The length of an integer vector was computed from an int sum of squares. It overflowed above about 46000
        // units, and the resulting NaN converted to a different int on x86 and on ARM.
        assertEquals(50000, new Vec2i(50000, 0).length());
        assertEquals(50000, new Vec3i(50000, 0, 0).length());
        assertEquals(50000, new Vec3i(30000, 0, 40000).length());
    }
}
