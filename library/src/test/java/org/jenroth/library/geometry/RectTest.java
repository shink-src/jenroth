package org.jenroth.library.geometry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RectTest {
    @Test
    void ContainsPoint() {
        assertFalse(new Recti().contains(new Vec2i())); // Empty rect contains nothing.

        assertTrue(new Recti(0, 0, 1, 1).contains(new Vec2i(0, 0)));
        assertFalse(new Recti(0, 0, 1, 1).contains(new Vec2i(0, 1)));
        assertFalse(new Recti(0, 0, 1, 1).contains(new Vec2i(1, 0)));
        assertFalse(new Recti(0, 0, 1, 1).contains(new Vec2i(1, 1)));

        assertTrue(new Recti(0, 0, 10, 10).contains(new Vec2i(5, 5)));

        assertTrue(new Recti(0, 0, 10, 10).contains(new Vec2i(0, 5)));
        assertTrue(new Recti(0, 0, 10, 10).contains(new Vec2i(5, 0)));
        assertFalse(new Recti(0, 0, 10, 10).contains(new Vec2i(10, 5)));
        assertFalse(new Recti(0, 0, 10, 10).contains(new Vec2i(5, 10)));
    }

    @Test
    void ContainsRect() {
        assertTrue(new Recti().contains(new Recti())); // Empty rect contains itself.
        assertTrue(new Recti(0, 0, 10, 10).contains(new Recti(0, 0, 10, 10))); // Non-empty rect contains itself.

        assertTrue(new Recti(0, 0, 10, 10).contains(new Recti(2, 2, 4, 4))); // Rect fully inside.
        assertTrue(new Recti(0, 0, 10, 10).contains(new Recti(5, 5, 0, 0))); // Zero-side rect fully inside.

        assertFalse(new Recti(0, 0, 10, 10).contains(new Recti(11, 11, 5, 5))); // Rect outside.
        assertFalse(new Recti(0, 0, 10, 10).contains(new Recti(8, 8, 5, 5))); // Rects overlap.
    }

    @Test
    void Intersects() {
        assertFalse(new Recti().intersects(new Recti())); // Empty rect intersects nothing.

        assertTrue(new Recti(0, 0, 2, 2).intersects(new Recti(1, 1, 2, 2)));
        assertTrue(new Recti(1, 1, 2, 2).intersects(new Recti(0, 0, 2, 2)));
        assertTrue(new Recti(0, 1, 2, 2).intersects(new Recti(1, 0, 2, 2)));
        assertTrue(new Recti(1, 0, 2, 2).intersects(new Recti(0, 1, 2, 2)));

        // Touching rects don't intersect.
        assertFalse(new Recti(0, 0, 1, 1).intersects(new Recti(-1, -1, 1, 1)));
        assertFalse(new Recti(0, 0, 1, 1).intersects(new Recti(-1, 0, 1, 1)));
        assertFalse(new Recti(0, 0, 1, 1).intersects(new Recti(-1, 1, 1, 1)));
        assertFalse(new Recti(0, 0, 1, 1).intersects(new Recti(0, -1, 1, 1)));
        assertFalse(new Recti(0, 0, 1, 1).intersects(new Recti(0, 1, 1, 1)));
        assertFalse(new Recti(0, 0, 1, 1).intersects(new Recti(1, -1, 1, 1)));
        assertFalse(new Recti(0, 0, 1, 1).intersects(new Recti(1, 0, 1, 1)));
        assertFalse(new Recti(0, 0, 1, 1).intersects(new Recti(1, 1, 1, 1)));
    }

    @Test
    void Intersection() {
        assertTrue(new Recti(0, 0, 1, 1).and(new Recti(1, 1, 1, 1)).isEmpty());

        assertEquals(new Recti(1, 1, 1, 1), new Recti(0, 0, 2, 2).and(new Recti(1, 1, 2, 2)));
        assertEquals(new Recti(1, 1, 1, 1), new Recti(1, 1, 2, 2).and(new Recti(0, 0, 2, 2)));
        assertEquals(new Recti(1, 1, 1, 1), new Recti(0, 1, 2, 2).and(new Recti(1, 0, 2, 2)));
        assertEquals(new Recti(1, 1, 1, 1), new Recti(1, 0, 2, 2).and(new Recti(0, 1, 2, 2)));
    }

    @Test
    void IntersectsCrossType() {
        // Recti with Rectf
        assertFalse(new Recti().intersects(new Rectf())); // Empty rect intersects nothing.
        assertFalse(new Rectf().intersects(new Recti()));

        assertTrue(new Recti(0, 0, 10, 10).intersects(new Rectf(5.5f, 5.5f, 2.0f, 2.0f)));
        assertTrue(new Rectf(5.5f, 5.5f, 2.0f, 2.0f).intersects(new Recti(0, 0, 10, 10)));

        // Partial overlap with fractional coordinates.
        assertTrue(new Recti(0, 0, 10, 10).intersects(new Rectf(9.5f, 9.5f, 2.0f, 2.0f)));
        assertTrue(new Recti(0, 0, 10, 10).intersects(new Rectf(-1.5f, -1.5f, 2.0f, 2.0f)));

        // No overlap - float rect just outside int rect.
        assertFalse(new Recti(0, 0, 10, 10).intersects(new Rectf(10.0f, 0.0f, 2.0f, 2.0f)));
        assertFalse(new Recti(0, 0, 10, 10).intersects(new Rectf(0.0f, 10.0f, 2.0f, 2.0f)));

        // Float rect entirely inside int rect.
        assertTrue(new Recti(0, 0, 100, 100).intersects(new Rectf(25.5f, 25.5f, 10.25f, 10.25f)));
    }

    @Test
    void Bool() {
        assertTrue(new Recti().isEmpty());
        assertTrue(new Recti(5, 5, 0, 10).isEmpty());
        assertTrue(new Recti(5, 5, 10, -1).isEmpty());
        assertFalse(new Recti(5, 5, 1, 1).isEmpty());
        assertFalse(new Recti(-5, -5, 1, 1).isEmpty());
    }
}
