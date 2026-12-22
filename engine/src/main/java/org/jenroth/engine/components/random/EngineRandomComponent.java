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

    private final Installation _installation = new Installation();
    private final IndexedArray<RandomEngineType, RandomEngine> _grngs = IndexedArray.filled(engineTypes, () -> null);
    private final IndexedArray<RandomEngineType, RandomEngine> _vrngs = IndexedArray.filled(engineTypes, () -> null);
    private final IndexedArray<RandomEngineType, RandomEngine> _tracingGrngs =
            IndexedArray.filled(engineTypes, () -> null);
    private boolean _tracing = false;
    private RandomEngineType _type = RANDOM_ENGINE_MERSENNE_TWISTER;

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
        return _tracing;
    }

    public void setTracing(boolean tracing) {
        if (_tracing == tracing)
            return;

        _tracing = tracing;
        swizzleGlobals();
    }

    public RandomEngineType type() {
        return _type;
    }

    public void setType(RandomEngineType type) {
        if (_type == type)
            return;

        _type = type;
        swizzleGlobals();
    }

    /**
     * Seeds all random engines.
     *
     * @param seed                          Seed to pass to {@link RandomEngine#seed}.
     */
    public void seed(int seed) {
        for (RandomEngineType type : _grngs.indices()) {
            _vrngs.get(type).seed(seed);
            _grngs.get(type).seed(seed);
        }
    }

    @Override
    public Installation platformInstallation() {
        return _installation;
    }

    @Override
    public void installNotify() {
        for (RandomEngineType type : _grngs.indices()) {
            _vrngs.set(type, createRandomEngine(type));
            _grngs.set(type, createRandomEngine(type));
            _tracingGrngs.set(type, new TracingRandomEngine(application().platform(), _grngs.get(type)));
        }
        swizzleGlobals();
    }

    @Override
    public void removeNotify() {
        for (RandomEngineType type : _grngs.indices()) {
            _vrngs.set(type, null);
            _grngs.set(type, null);
            _tracingGrngs.set(type, null);
        }
        swizzleGlobals(); // Set globals to null.
    }

    private void swizzleGlobals() {
        EngineRandom.vrng = _vrngs.get(_type);
        EngineRandom.grng = (_tracing ? _tracingGrngs : _grngs).get(_type);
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
