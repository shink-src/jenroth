package org.jenroth.engine.components.trace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.random.RandomEngineType.RANDOM_ENGINE_MERSENNE_TWISTER;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.components.control.EngineControlComponent;
import org.jenroth.engine.components.control.EngineController;
import org.jenroth.engine.components.deterministic.EngineDeterministicComponent;
import org.jenroth.engine.components.random.EngineRandomComponent;
import org.jenroth.library.platform.PlatformEvent;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.PlatformOpenGLOptions;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.library.platform.filters.PlatformEventFilter;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.utility.Flags;
import org.jenroth.utility.OeException;

@Timeout(30)
public class EngineTraceSimpleComponentsTest {
    /** Stands in for game logic that consumes random numbers in response to input. */
    private static class Game implements PlatformEventFilter {
        final List<PlatformKey> keys = new ArrayList<>();
        int rolls = 1;

        @Override
        public boolean keyPressEvent(PlatformKeyEvent event) {
            keys.add(event.key);
            for (int i = 0; i < rolls; i++)
                grng.random(100);
            return false;
        }
    }

    private interface Routine {
        void run(EngineController controller);
    }

    private PlatformApplication application;
    private EngineControlComponent control;
    private EngineDeterministicComponent deterministic;
    private EngineTraceSimpleRecorder recorder;
    private EngineTraceSimplePlayer player;
    private final Game game = new Game();

    @BeforeEach
    public void setUp() {
        application = new PlatformApplication(new NullPlatform(new NullPlatformOptions()));
        application.initializeOpenGLContext(new PlatformOpenGLOptions());
        control = application.installComponent(new EngineControlComponent());
        recorder = application.installComponent(new EngineTraceSimpleRecorder());
        player = application.installComponent(new EngineTraceSimplePlayer());
        deterministic = application.installComponent(new EngineDeterministicComponent());
        application.installComponent(new EngineRandomComponent());
        application.installComponent(game);
        EngineGlobals.application = application;
    }

    @AfterEach
    public void tearDown() {
        application.close();
        EngineGlobals.application = null;
    }

    private void run(Routine routine) {
        control.runControlRoutine(controller -> {
            deterministic.restart(10, RANDOM_ENGINE_MERSENNE_TWISTER);
            try {
                routine.run(controller);
            } finally {
                deterministic.finish();
            }
        });
        while (control.hasControlRoutine()) {
            application.processMessages();
            application.openGLContext().swapBuffers();
        }
    }

    private List<PlatformEvent> record() {
        List<PlatformEvent> events = new ArrayList<>();
        run(controller -> {
            recorder.startRecording();
            controller.tick();
            controller.pressAndReleaseKey(PlatformKey.KEY_A);
            controller.tick(2);
            events.addAll(recorder.finishRecording());
        });
        return events;
    }

    private void play(List<PlatformEvent> events) {
        run(controller -> player.playTrace(controller, events, "test.json", Flags.none()));
    }

    @Test
    public void playbackReproducesRecordedEvents() {
        List<PlatformEvent> events = record();
        game.keys.clear();

        play(events);

        assertEquals(List.of(PlatformKey.KEY_A), game.keys);
    }

    @Test
    public void playbackDetectsDesynchronizedRandomState() {
        List<PlatformEvent> events = record();
        game.rolls = 2;

        OeException exception = assertThrows(OeException.class, () -> play(events));

        String message = exception.getMessage();
        assertEquals("Random state desynchronized when playing back trace 'test.json' at 20ms",
                message.substring(0, message.indexOf(':')));
    }
}
