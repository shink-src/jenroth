package org.jenroth.engine.components.random;

import static org.jenroth.engine.random.RandomEngineType.RANDOM_ENGINE_FIRST;
import static org.jenroth.engine.random.RandomEngineType.RANDOM_ENGINE_LAST;
import static org.jenroth.engine.random.RandomEngineType.RANDOM_ENGINE_MERSENNE_TWISTER;
import static org.jenroth.engine.random.RandomEngineType.RANDOM_ENGINE_SEQUENTIAL;

import org.jenroth.engine.random.EngineRandom;
import org.jenroth.engine.random.RandomEngineType;
import org.jenroth.library.platform.application.PlatformApplicationAware;
import org.jenroth.library.random.MersenneTwisterRandomEngine;
import org.jenroth.library.random.RandomEngine;
import org.jenroth.library.random.SequentialRandomEngine;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

/**
 * Owns the engines behind {@link EngineRandom#grng} and {@link EngineRandom#vrng}, which are set while this component
 * is installed. Only one instance can exist at a time.
 */
public class EngineRandomComponent implements PlatformApplicationAware, AutoCloseable {
    private static final Segment<RandomEngineType> engineTypes = Segment.of(RANDOM_ENGINE_FIRST, RANDOM_ENGINE_LAST);
    private static EngineRandomComponent globalRandomComponent = null;

    private final Installation installation = new Installation();
    private final IndexedArray<RandomEngineType, RandomEngine> grngs = IndexedArray.filled(engineTypes, () -> null);
    private final IndexedArray<RandomEngineType, RandomEngine> vrngs = IndexedArray.filled(engineTypes, () -> null);
    private final IndexedArray<RandomEngineType, RandomEngine> tracingGrngs =
            IndexedArray.filled(engineTypes, () -> null);
    private boolean tracing = false;
    private RandomEngineType type = RANDOM_ENGINE_MERSENNE_TWISTER;

    public EngineRandomComponent() {
        assert globalRandomComponent == null;
        globalRandomComponent = this;
    }

    @Override
    public void close() {
        assert globalRandomComponent == this;
        globalRandomComponent = null;
    }

    public boolean isTracing() {
        return tracing;
    }

    public void setTracing(boolean tracing) {
        if (this.tracing == tracing)
            return;

        this.tracing = tracing;
        swizzleGlobals();
    }

    public RandomEngineType type() {
        return type;
    }

    public void setType(RandomEngineType type) {
        if (this.type == type)
            return;

        this.type = type;
        swizzleGlobals();
    }

    /**
     * Seeds all random engines.
     *
     * @param seed                          Seed to pass to {@link RandomEngine#seed}.
     */
    public void seed(int seed) {
        for (RandomEngineType type : grngs.indices()) {
            vrngs.get(type).seed(seed);
            grngs.get(type).seed(seed);
        }
    }

    @Override
    public Installation platformInstallation() {
        return installation;
    }

    @Override
    public void installNotify() {
        for (RandomEngineType type : grngs.indices()) {
            vrngs.set(type, createRandomEngine(type));
            grngs.set(type, createRandomEngine(type));
            tracingGrngs.set(type, new TracingRandomEngine(application().platform(), grngs.get(type)));
        }
        swizzleGlobals();
    }

    @Override
    public void removeNotify() {
        for (RandomEngineType type : grngs.indices()) {
            vrngs.set(type, null);
            grngs.set(type, null);
            tracingGrngs.set(type, null);
        }
        swizzleGlobals(); // Set globals to null.
    }

    private void swizzleGlobals() {
        EngineRandom.vrng = vrngs.get(type);
        EngineRandom.grng = (tracing ? tracingGrngs : grngs).get(type);
    }

    private static RandomEngine createRandomEngine(RandomEngineType type) {
        if (type == RANDOM_ENGINE_MERSENNE_TWISTER) {
            return new MersenneTwisterRandomEngine();
        } else {
            assert type == RANDOM_ENGINE_SEQUENTIAL;
            return new SequentialRandomEngine();
        }
    }
}
