package org.jenroth.engine.components.control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.PlatformOpenGLOptions;
import org.jenroth.library.platform.PlatformResizeEvent;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.library.platform.filters.PlatformEventFilter;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;

@Timeout(30)
public class EngineControlComponentTest {
    private static class EventLog implements PlatformEventFilter {
        final List<String> log = new ArrayList<>();

        @Override
        public boolean keyPressEvent(PlatformKeyEvent event) {
            log.add("press " + event.key);
            return false;
        }

        @Override
        public boolean keyReleaseEvent(PlatformKeyEvent event) {
            log.add("release " + event.key);
            return false;
        }

        @Override
        public boolean resizeEvent(PlatformResizeEvent event) {
            log.add("resize " + event.size.w() + "x" + event.size.h());
            return false;
        }
    }

    private PlatformApplication application;
    private EngineControlComponent control;
    private final EventLog events = new EventLog();
    private final List<String> log = events.log;

    @BeforeEach
    public void setUp() {
        application = new PlatformApplication(new NullPlatform(new NullPlatformOptions()));
        application.initializeOpenGLContext(new PlatformOpenGLOptions());
        control = application.installComponent(new EngineControlComponent());
        application.installComponent(events);
        EngineGlobals.application = application;
    }

    @AfterEach
    public void tearDown() {
        application.close();
        EngineGlobals.application = null;
    }

    private void frame() {
        log.add("frame");
        application.processMessages();
        application.openGLContext().swapBuffers();
    }

    private void runRoutines() {
        while (control.hasControlRoutine())
            frame();
    }

    @Test
    public void routineRunsBetweenFrames() {
        control.runControlRoutine(controller -> {
            controller.pressKey(PlatformKey.KEY_A);
            log.add("posted");
            controller.tick();
            log.add("ticked");
        });
        runRoutines();

        assertEquals(List.of("frame", "posted", "frame", "press KEY_A", "ticked"), log);
    }

    @Test
    public void trailingEventsAreConsumed() {
        control.runControlRoutine(controller -> controller.pressAndReleaseKey(PlatformKey.KEY_A));
        control.runControlRoutine(controller -> log.add("second"));
        runRoutines();

        assertEquals(List.of("frame", "frame", "press KEY_A", "release KEY_A", "second"), log);
    }

    @Test
    public void tickCount() {
        control.runControlRoutine(controller -> {
            controller.tick(3);
            log.add("done");
        });
        runRoutines();

        assertEquals(List.of("frame", "frame", "frame", "frame", "done"), log);
    }

    @Test
    public void gameRoutineRunsOnGameThread() {
        Thread gameThread = Thread.currentThread();
        List<Thread> threads = new ArrayList<>();
        control.runControlRoutine(controller -> {
            threads.add(Thread.currentThread());
            controller.runGameRoutine(() -> threads.add(Thread.currentThread()));
            log.add("returned");
        });
        runRoutines();

        assertNotSame(gameThread, threads.get(0));
        assertSame(gameThread, threads.get(1));
        assertEquals(List.of("frame", "returned"), log);
    }

    @Test
    public void exceptionsReachGameThread() {
        IllegalStateException exception = new IllegalStateException("routine failed");
        control.runControlRoutine(controller -> {
            throw exception;
        });
        control.runControlRoutine(controller -> log.add("second"));

        assertSame(exception, assertThrows(IllegalStateException.class, this::frame));
        runRoutines();
        assertEquals(List.of("frame", "frame", "second"), log);
    }

    @Test
    public void resizeWindow() {
        control.runControlRoutine(controller -> controller.resizeWindow(320, 200));
        runRoutines();

        assertEquals(new Sizei(320, 200), application.window().size());
        assertTrue(log.contains("resize 320x200"));
    }

    @Test
    public void removalTerminatesRoutine() {
        control.runControlRoutine(controller -> {
            try {
                while (true)
                    controller.tick();
            } catch (Exception e) {
                log.add("swallowed");
            } finally {
                log.add("terminated");
            }
        });
        frame();
        frame();
        application.removeComponent(EngineControlComponent.class).close();

        assertEquals(List.of("frame", "frame", "terminated"), log);
    }
}
