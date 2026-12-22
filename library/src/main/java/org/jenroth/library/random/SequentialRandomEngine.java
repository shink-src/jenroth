package org.jenroth.library.random;

public class SequentialRandomEngine extends RandomEngine {
    private int _state = 0; // Unsigned, so that it wraps around.

    @Override
    public float randomFloat() {
        return random(256) / 256.0f;
    }

    @Override
    public int random(int hi) {
        assert hi > 0;

        return Integer.remainderUnsigned(++_state, hi);
    }

    @Override
    public int peek(int hi) {
        assert hi > 0;

        return Integer.remainderUnsigned(_state + 1, hi);
    }

    @Override
    public void seed(int seed) {
        _state = seed;
    }
}
