package org.jenroth.engine.components.deterministic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.random.RandomEngineType.RANDOM_ENGINE_MERSENNE_TWISTER;
import static org.jenroth.engine.random.RandomEngineType.RANDOM_ENGINE_SEQUENTIAL;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.engine.components.random.EngineRandomComponent;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.PlatformOpenGLOptions;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.library.platform.proxy.ProxyBase;
import org.jenroth.library.platform.proxy.ProxyPlatform;

public class EngineDeterministicComponentTest {
    /** Stands in for the system clock, the null platform's one doesn't move. */
    private static class FixedClock implements ProxyPlatform {
        private final ProxyBase<Platform> _proxy = new ProxyBase<>();

        @Override
        public ProxyBase<Platform> platformProxy() {
            return _proxy;
        }

        @Override
        public long tickCount() {
            return 1000;
        }
    }

    private PlatformApplication _application;
    private EngineRandomComponent _random;
    private EngineDeterministicComponent _deterministic;

    @BeforeEach
    public void setUp() {
        _application = new PlatformApplication(new NullPlatform(new NullPlatformOptions()));
        _application.initializeOpenGLContext(new PlatformOpenGLOptions());
        _application.installComponent(new FixedClock());
        _random = _application.installComponent(new EngineRandomComponent());
        _deterministic = _application.installComponent(new EngineDeterministicComponent());
    }

    @AfterEach
    public void tearDown() {
        _application.close();
    }

    @Test
    public void fakeClock() {
        assertEquals(1000, _application.platform().tickCount());

        _deterministic.restart(16, RANDOM_ENGINE_SEQUENTIAL);
        assertTrue(_deterministic.isActive());
        assertEquals(0, _application.platform().tickCount());
        _application.openGLContext().swapBuffers();
        _application.openGLContext().swapBuffers();
        assertEquals(32, _application.platform().tickCount());

        _deterministic.finish();
        assertFalse(_deterministic.isActive());
        assertEquals(1000, _application.platform().tickCount());
    }

    @Test
    public void restartSelectsAndSeedsRandomEngine() {
        _deterministic.restart(16, RANDOM_ENGINE_SEQUENTIAL);
        assertEquals(RANDOM_ENGINE_SEQUENTIAL, _random.type());
        assertEquals(1, EngineRandom.grng.random(100));
        assertEquals(1, EngineRandom.vrng.random(100));
        assertEquals(2, EngineRandom.grng.random(100));

        _deterministic.restart(16, RANDOM_ENGINE_SEQUENTIAL);
        assertEquals(1, EngineRandom.grng.random(100));

        _deterministic.finish();
        assertEquals(RANDOM_ENGINE_MERSENNE_TWISTER, _random.type());
    }

    @Test
    public void tracing() {
        _random.setType(RANDOM_ENGINE_SEQUENTIAL);
        _random.setTracing(true);

        PrintStream stderr = System.err;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            System.setErr(new PrintStream(output));
            assertEquals(1, EngineRandom.grng.random(100));
            assertEquals(1, EngineRandom.vrng.random(100));
        } finally {
            System.setErr(stderr);
        }

        String trace = output.toString();
        assertTrue(trace.startsWith("TracingRandomEngine::random called at 1000ms, returning 1, stacktrace:"), trace);
        assertEquals(1, trace.split("TracingRandomEngine::random called", -1).length - 1); // vrng isn't traced.
    }

    @Test
    public void globalsFollowInstallation() {
        assertNotNull(EngineRandom.grng);
        assertNotNull(EngineRandom.vrng);

        _application.removeComponent(EngineRandomComponent.class).close();
        assertNull(EngineRandom.grng);
        assertNull(EngineRandom.vrng);
    }
}
