package org.jenroth.engine.random;

import org.jenroth.library.random.RandomEngine;

/**
 * Global random number engines. Traces need deterministic random numbers, so gameplay and visuals draw from separate
 * engines. Both are set up by {@code EngineRandomComponent}, which has to exist before either is used.
 */
public final class EngineRandom {
    /**
     * Game random number generator, for everything that affects gameplay.
     */
    public static RandomEngine grng;

    /**
     * View random number generator, for visual and audio effects that don't affect gameplay, like particle trails or
     * party members shouting "got him!" after a kill.
     */
    public static RandomEngine vrng;

    private EngineRandom() {}
}
