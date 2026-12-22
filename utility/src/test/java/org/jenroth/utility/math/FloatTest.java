package org.jenroth.utility.math;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FloatTest {
    @Test
    void Fuzzy() {
        assertTrue(FloatUtils.fuzzyIsNull(0.000001f));
        assertFalse(FloatUtils.fuzzyIsNull(0.0001f));

        assertTrue(FloatUtils.fuzzyIsNull(0.0000000000001));
        assertFalse(FloatUtils.fuzzyIsNull(0.00000000001));

        assertTrue(FloatUtils.fuzzyEquals(1.0f, 1.0000001f));
        assertFalse(FloatUtils.fuzzyEquals(10000.0f, 10001.0f));

        assertTrue(FloatUtils.fuzzyEquals(1.0f, 1.0f));
        assertTrue(FloatUtils.fuzzyEquals(1.0, 1.0));
        assertFalse(FloatUtils.fuzzyEquals(1.0f, 2.0f));
        assertFalse(FloatUtils.fuzzyEquals(1.0, 2.0));
    }
}
