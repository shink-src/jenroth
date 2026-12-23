package org.jenroth.library.random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class RandomEngineTest {
    @Test
    void mt19937() {
        Mt19937 rng = new Mt19937();
        long[] first = {3499211612L, 581869302L, 3890346734L, 3586334585L, 545404204L};
        for (long value : first)
            assertEquals(value, rng.next());

        for (int i = first.length; i < 9999; i++)
            rng.next();
        assertEquals(4123659995L, rng.next());
    }

    @Test
    void mersenneTwister() {
        MersenneTwisterRandomEngine engine = new MersenneTwisterRandomEngine();
        assertEquals((int) ((3499211612L * 1000) >>> 32), engine.peek(1000));
        assertEquals((int) ((3499211612L * 1000) >>> 32), engine.random(1000));
        assertEquals((581869302L >>> 8) * 0x1p-24f, engine.randomFloat());

        engine.seed(0);
        assertEquals((int) ((3499211612L * 100) >>> 32), engine.random(100));

        engine.seed(-1);
        assertEquals((int) ((new Mt19937(-1).next() * 100) >>> 32), engine.random(100));

        for (int i = 0; i < 1000; i++) {
            float f = engine.randomFloat();
            assertTrue(f >= 0.0f && f < 1.0f);
        }
    }

    @Test
    void sequential() {
        SequentialRandomEngine engine = new SequentialRandomEngine();
        assertEquals(1, engine.peek(10));
        assertEquals(1, engine.random(10));
        assertEquals(2, engine.random(10));
        assertEquals(3 / 256.0f, engine.randomFloat());

        engine.seed(-2);
        assertEquals((int) (0xFFFFFFFFL % 1000), engine.random(1000));
        assertEquals(0, engine.random(1000));

        engine.seed(0);
        assertEquals(8, engine.randomInSegment(7, 9));
        assertEquals((1 + 2) + (1 + 3), engine.randomDice(2, 6));
        assertEquals(0, engine.randomDice(0, 6));
        assertEquals("a", engine.randomSample(List.of("a", "b")));
        assertEquals(30, engine.randomSample(new int[] {10, 20, 30}));
        assertEquals("x", engine.randomSample("x", "y", "z"));
    }
}
