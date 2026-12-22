package org.jenroth.library.geometry;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SizeTest {
    @Test
    void IsEmpty() {
        assertTrue(new Sizei().isEmpty());
        assertTrue(new Sizei(0, 10).isEmpty());
        assertTrue(new Sizei(10, -1).isEmpty());
        assertFalse(new Sizei(1, 1).isEmpty());
    }

    @Test
    void Bool() {
        assertTrue(new Sizei().isEmpty());
        assertTrue(new Sizei(0, 10).isEmpty());
        assertTrue(new Sizei(10, -1).isEmpty());
        assertFalse(new Sizei(1, 1).isEmpty());
        assertFalse(new Sizef(0.5f, 0.5f).isEmpty());
    }
}
