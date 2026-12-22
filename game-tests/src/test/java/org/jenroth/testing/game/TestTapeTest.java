package org.jenroth.testing.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.jenroth.testing.game.TestTape.tape;

import org.junit.jupiter.api.Test;

final class TestTapeTest {
    @Test
    void recordsChangesOnly() {
        int[] value = {1};
        TestTape.State<Integer> state = new TestTape.State<>(() -> value[0]);
        TestTape<Integer> recorded = new TestTape<>(state);

        state.tick();
        state.tick();
        value[0] = 5;
        state.tick();
        value[0] = 1;
        state.tick();

        assertEquals(tape(1, 5, 1), recorded);
        assertEquals(0, recorded.delta());
        assertEquals(tape(4, -4), recorded.adjacentDeltas());
        assertEquals(tape(1, 5), recorded.minMax());
    }

    @Test
    void comparesAndSubtractsPerCharacterValues() {
        AccessibleVector<AccessibleVector<Integer>> values = tape(tape(100, 200), tape(90, 250));

        assertEquals(tape(-10, 50), values.delta());
        assertEquals(tape(200, 250), values.slice(1));
        assertEquals(tape(100, 200, 90, 250), values.flatten());
    }
}
