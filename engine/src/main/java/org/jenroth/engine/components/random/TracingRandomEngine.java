package org.jenroth.engine.components.random;

import static org.jenroth.library.stacktrace.StackTrace.printStackTrace;

import org.jenroth.library.platform.Platform;
import org.jenroth.library.random.RandomEngine;

/**
 * Wraps a random engine, printing every draw and the stack trace it was made from to standard error.
 */
public class TracingRandomEngine extends RandomEngine {
    private final Platform platform;
    private final RandomEngine base;

    public TracingRandomEngine(Platform platform, RandomEngine base) {
        assert platform != null;
        assert base != null;

        this.platform = platform;
        this.base = base;
    }

    @Override
    public float randomFloat() {
        float result = base.randomFloat();
        printTrace("randomFloat", result);
        return result;
    }

    @Override
    public int random(int hi) {
        int result = base.random(hi);
        printTrace("random", result);
        return result;
    }

    @Override
    public int peek(int hi) {
        return base.peek(hi);
    }

    @Override
    public void seed(int seed) {
        base.seed(seed);
    }

    private void printTrace(String function, Object value) {
        System.err.println("TracingRandomEngine::" + function + " called at " + platform.tickCount()
                + "ms, returning " + value + ", stacktrace:");
        printStackTrace(System.err);
    }
}
