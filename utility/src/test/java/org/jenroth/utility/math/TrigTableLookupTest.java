package org.jenroth.utility.math;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TrigTableLookupTest {
    private static final TrigTableLookup LUT = TrigTableLookup.TrigLUT;

    @Test
    void CosSin() {
        assertEquals(1.0f, LUT.cos(0));
        assertEquals(0.0f, LUT.cos(512), 1e-7f);
        assertEquals(-1.0f, LUT.cos(1024));
        assertEquals(0.0f, LUT.cos(1536), 1e-7f);
        assertEquals(0.0f, LUT.sin(0), 1e-7f);
        assertEquals(1.0f, LUT.sin(512));
        assertEquals(-1.0f, LUT.sin(1536));

        for (int angle = -4096; angle < 4096; angle++) {
            assertEquals((float) Math.cos(angle * Math.PI / 1024), LUT.cos(angle), 1e-6f);
            assertEquals((float) Math.sin(angle * Math.PI / 1024), LUT.sin(angle), 1e-6f);
        }
    }

    @Test
    void Atan2() {
        assertEquals(0, LUT.atan2(1, 0));
        assertEquals(512, LUT.atan2(0, 1));
        assertEquals(1024, LUT.atan2(-1, 0));
        assertEquals(1536, LUT.atan2(0, -1));
        assertEquals(256, LUT.atan2(100, 100));

        for (int x = 1; x < 100; x++)
            for (int y = 1; y < 100; y++)
                assertEquals(TrigTableLookup.uIntegerHalfPi, LUT.atan2(x, y) + LUT.atan2(y, x), x + " " + y);
    }

    @Test
    void RoundHalfAwayFromZero() {
        assertEquals(3.0, MathUtils.round(2.5));
        assertEquals(-3.0, MathUtils.round(-2.5));
        assertEquals(0.0, MathUtils.round(0.49999999999999994));
        assertEquals(-2.0f, MathUtils.round(-1.5f));
    }
}
