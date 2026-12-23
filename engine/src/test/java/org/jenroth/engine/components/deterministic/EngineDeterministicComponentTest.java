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
        private final ProxyBase<Platform> proxy = new ProxyBase<>();

        @Override
        public ProxyBase<Platform> platformProxy() {
            return proxy;
        }

        @Override
        public long tickCount() {
            return 1000;
        }
    }

    private PlatformApplication application;
    private EngineRandomComponent random;
    private EngineDeterministicComponent deterministic;

    @BeforeEach
    public void setUp() {
        application = new PlatformApplication(new NullPlatform(new NullPlatformOptions()));
        application.initializeOpenGLContext(new PlatformOpenGLOptions());
        application.installComponent(new FixedClock());
        random = application.installComponent(new EngineRandomComponent());
        deterministic = application.installComponent(new EngineDeterministicComponent());
    }

    @AfterEach
    public void tearDown() {
        application.close();
    }

    @Test
    public void fakeClock() {
        assertEquals(1000, application.platform().tickCount());

        deterministic.restart(16, RANDOM_ENGINE_SEQUENTIAL);
        assertTrue(deterministic.isActive());
        assertEquals(0, application.platform().tickCount());
        application.openGLContext().swapBuffers();
        application.openGLContext().swapBuffers();
        assertEquals(32, application.platform().tickCount());

        deterministic.finish();
        assertFalse(deterministic.isActive());
        assertEquals(1000, application.platform().tickCount());
    }

    @Test
    public void restartSelectsAndSeedsRandomEngine() {
        deterministic.restart(16, RANDOM_ENGINE_SEQUENTIAL);
        assertEquals(RANDOM_ENGINE_SEQUENTIAL, random.type());
        assertEquals(1, EngineRandom.grng.random(100));
        assertEquals(1, EngineRandom.vrng.random(100));
        assertEquals(2, EngineRandom.grng.random(100));

        deterministic.restart(16, RANDOM_ENGINE_SEQUENTIAL);
        assertEquals(1, EngineRandom.grng.random(100));

        deterministic.finish();
        assertEquals(RANDOM_ENGINE_MERSENNE_TWISTER, random.type());
    }

    @Test
    public void tracing() {
        random.setType(RANDOM_ENGINE_SEQUENTIAL);
        random.setTracing(true);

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

        application.removeComponent(EngineRandomComponent.class).close();
        assertNull(EngineRandom.grng);
        assertNull(EngineRandom.vrng);
    }
}
