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

    private PlatformApplication _application;
    private EngineControlComponent _control;
    private final EventLog _events = new EventLog();
    private final List<String> _log = _events.log;

    @BeforeEach
    public void setUp() {
        _application = new PlatformApplication(new NullPlatform(new NullPlatformOptions()));
        _application.initializeOpenGLContext(new PlatformOpenGLOptions());
        _control = _application.installComponent(new EngineControlComponent());
        _application.installComponent(_events);
        EngineGlobals.application = _application;
    }

    @AfterEach
    public void tearDown() {
        _application.close();
        EngineGlobals.application = null;
    }

    private void frame() {
        _log.add("frame");
        _application.processMessages();
        _application.openGLContext().swapBuffers();
    }

    private void runRoutines() {
        while (_control.hasControlRoutine())
            frame();
    }

    @Test
    public void routineRunsBetweenFrames() {
        _control.runControlRoutine(controller -> {
            controller.pressKey(PlatformKey.KEY_A);
            _log.add("posted");
            controller.tick();
            _log.add("ticked");
        });
        runRoutines();

        assertEquals(List.of("frame", "posted", "frame", "press KEY_A", "ticked"), _log);
    }

    @Test
    public void trailingEventsAreConsumed() {
        _control.runControlRoutine(controller -> controller.pressAndReleaseKey(PlatformKey.KEY_A));
        _control.runControlRoutine(controller -> _log.add("second"));
        runRoutines();

        assertEquals(List.of("frame", "frame", "press KEY_A", "release KEY_A", "second"), _log);
    }

    @Test
    public void tickCount() {
        _control.runControlRoutine(controller -> {
            controller.tick(3);
            _log.add("done");
        });
        runRoutines();

        assertEquals(List.of("frame", "frame", "frame", "frame", "done"), _log);
    }

    @Test
    public void gameRoutineRunsOnGameThread() {
        Thread gameThread = Thread.currentThread();
        List<Thread> threads = new ArrayList<>();
        _control.runControlRoutine(controller -> {
            threads.add(Thread.currentThread());
            controller.runGameRoutine(() -> threads.add(Thread.currentThread()));
            _log.add("returned");
        });
        runRoutines();

        assertNotSame(gameThread, threads.get(0));
        assertSame(gameThread, threads.get(1));
        assertEquals(List.of("frame", "returned"), _log);
    }

    @Test
    public void exceptionsReachGameThread() {
        IllegalStateException exception = new IllegalStateException("routine failed");
        _control.runControlRoutine(controller -> {
            throw exception;
        });
        _control.runControlRoutine(controller -> _log.add("second"));

        assertSame(exception, assertThrows(IllegalStateException.class, this::frame));
        runRoutines();
        assertEquals(List.of("frame", "frame", "second"), _log);
    }

    @Test
    public void resizeWindow() {
        _control.runControlRoutine(controller -> controller.resizeWindow(320, 200));
        runRoutines();

        assertEquals(new Sizei(320, 200), _application.window().size());
        assertTrue(_log.contains("resize 320x200"));
    }

    @Test
    public void removalTerminatesRoutine() {
        _control.runControlRoutine(controller -> {
            try {
                while (true)
                    controller.tick();
            } catch (Exception e) {
                _log.add("swallowed");
            } finally {
                _log.add("terminated");
            }
        });
        frame();
        frame();
        _application.removeComponent(EngineControlComponent.class).close();

        assertEquals(List.of("frame", "frame", "terminated"), _log);
    }
}
