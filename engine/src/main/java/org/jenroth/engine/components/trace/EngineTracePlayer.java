package org.jenroth.engine.components.trace;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.components.trace.EngineTracePlaybackFlag.TRACE_PLAYBACK_SKIP_RANDOM_CHECKS;
import static org.jenroth.engine.components.trace.EngineTracePlaybackFlag.TRACE_PLAYBACK_SKIP_STATE_CHECKS;
import static org.jenroth.engine.random.EngineRandom.grng;

import java.util.List;

import org.jenroth.core.trace.EventTrace;
import org.jenroth.core.trace.EventTraceCharacterState;
import org.jenroth.core.trace.EventTraceGameState;
import org.jenroth.engine.components.control.EngineController;
import org.jenroth.engine.components.deterministic.EngineDeterministicComponent;
import org.jenroth.engine.random.RandomEngineType;
import org.jenroth.io.KeyboardController;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.platform.application.PlatformApplicationAware;
import org.jenroth.utility.Flags;
import org.jenroth.utility.OeException;
import org.jenroth.utility.string.Format;

/**
 * Component that exposes a trace playback interface.
 *
 * <p>Depends on {@link EngineDeterministicComponent} and {@link EngineTraceSimplePlayer}, install them into
 * {@code PlatformApplication} first.
 *
 * @see EngineTraceRecorder
 */
public class EngineTracePlayer implements PlatformApplicationAware {
    private final Installation _installation = new Installation();
    private Flags<EngineTracePlaybackFlag> _flags = Flags.none();
    private EventTrace _trace;

    /**
     * Plays a previously recorded trace. Can be called only from a control thread of {@code EngineControlComponent}.
     *
     * @param game                          Engine controller.
     * @param recording                     Recorded trace.
     * @param flags                         Playback flags.
     * @param postLoadCallback              Callback to call once the saved game is loaded, can be null.
     * @throws OeException                  If the game desynchronizes from the trace.
     */
    public void playTrace(EngineController game, EngineTraceRecording recording,
                          Flags<EngineTracePlaybackFlag> flags, Runnable postLoadCallback) {
        assert !isPlaying();

        _flags = flags;
        _trace = EventTrace.fromJsonBlob(recording.trace(), application().window());

        try {
            checkSaveFileSize(recording, _trace.header.saveFileSize);

            game.resizeWindow(640, 480);
            game.tick();

            EngineTraceStateAccessor.prepareForPlayback(engine.config, _trace.header.config);
            int frameTimeMs = engine.config.debug.TraceFrameTimeMs.value();
            RandomEngineType rngType = engine.config.debug.TraceRandomEngine.value();

            game.goToMainMenu(); // This might call into a random engine.
            component(EngineDeterministicComponent.class).restart(frameTimeMs, rngType);
            game.loadGame(recording.save());
            checkAfterLoadRng(recording, _trace.header.afterLoadRandomState);
            component(EngineDeterministicComponent.class).restart(frameTimeMs, rngType);
            component(KeyboardController.class).reset(); // Reset all pressed buttons.

            if (postLoadCallback != null)
                postLoadCallback.run();

            // Place the save game in /saves while the trace is playing - we might want to load the save again from
            // inside the trace.
            MemoryFileSystem ramFs = new MemoryFileSystem("ramfs");
            ramFs.write("saves/!!!save.mm7", recording.save());
            Runnable rollback = EngineTraceRecorder.swapUserFileSystem(ramFs);
            try {
                checkState(recording, _trace.header.startState, true);
                component(EngineTraceSimplePlayer.class).playTrace(game, _trace.events,
                        recording.trace().displayPath(), _flags);
                checkState(recording, _trace.header.endState, false);
            } finally {
                rollback.run();
            }
        } finally {
            _flags = Flags.none();
            _trace = null;
            component(EngineDeterministicComponent.class).finish();
        }
    }

    public boolean isPlaying() {
        return _trace != null;
    }

    @Override
    public Installation platformInstallation() {
        return _installation;
    }

    private void checkSaveFileSize(EngineTraceRecording recording, int expectedSaveFileSize) {
        if (expectedSaveFileSize != recording.save().size()) {
            throw new OeException("Trace '{}' expected a savegame of size {} bytes, but the size of '{}' is {} bytes",
                    recording.trace().displayPath(), expectedSaveFileSize, recording.save().displayPath(),
                    recording.save().size());
        }
    }

    private void checkAfterLoadRng(EngineTraceRecording recording, int expectedRandomState) {
        if (_flags.has(TRACE_PLAYBACK_SKIP_RANDOM_CHECKS))
            return;

        int randomState = grng.peek(1024 * 1024);
        if (randomState != expectedRandomState) {
            throw new OeException("Random state desynchronized after loading a save for trace '{}': expected {}, "
                    + "got {}", recording.trace().displayPath(), expectedRandomState, randomState);
        }
    }

    private void checkState(EngineTraceRecording recording, EventTraceGameState expectedState, boolean isStart) {
        if (_flags.has(TRACE_PLAYBACK_SKIP_STATE_CHECKS))
            return;

        compareState(recording.trace().displayPath(), expectedState, EngineTraceStateAccessor.makeGameState(),
                isStart ? "start" : "end");
    }

    static void compareState(String tracePath, EventTraceGameState expectedState, EventTraceGameState state,
                             String where) {
        // TODO(captainurist): this really should be just a JSON diff.

        if (!state.locationName.equals(expectedState.locationName)) {
            throw new OeException("Unexpected location name at the {} of trace '{}': expected '{}', got '{}'",
                    where, tracePath, expectedState.locationName, state.locationName);
        }
        if (!state.partyPosition.equals(expectedState.partyPosition)) {
            throw new OeException("Unexpected party position at the {} of trace '{}': expected ({}, {}, {}), "
                    + "got ({}, {}, {})", where, tracePath,
                    expectedState.partyPosition.x(), expectedState.partyPosition.y(), expectedState.partyPosition.z(),
                    state.partyPosition.x(), state.partyPosition.y(), state.partyPosition.z());
        }
        if (state.characters.size() != expectedState.characters.size()) {
            throw new OeException("Unexpected number of characters at the {} of trace '{}': expected {}, got {}",
                    where, tracePath, expectedState.characters.size(), state.characters.size());
        }
        for (int i = 0; i < state.characters.size(); i++) {
            EventTraceCharacterState expected = expectedState.characters.get(i);
            EventTraceCharacterState actual = state.characters.get(i);
            String context = Format.format("character #{} at the {} of trace '{}'", i, where, tracePath);

            checkAttribute("hp", context, expected.hp, actual.hp);
            checkAttribute("mp", context, expected.mp, actual.mp);
            checkAttribute("might", context, expected.might, actual.might);
            checkAttribute("intelligence", context, expected.intelligence, actual.intelligence);
            checkAttribute("personality", context, expected.personality, actual.personality);
            checkAttribute("endurance", context, expected.endurance, actual.endurance);
            checkAttribute("accuracy", context, expected.accuracy, actual.accuracy);
            checkAttribute("speed", context, expected.speed, actual.speed);
            checkAttribute("luck", context, expected.luck, actual.luck);

            checkZone("equipment", context, expected.equipment, actual.equipment);
            checkZone("backpack", context, expected.backpack, actual.backpack);
        }
    }

    private static void checkAttribute(String name, String context, int expected, int actual) {
        if (expected != actual)
            throw new OeException("Unexpected {} of {}: expected {}, got {}", name, context, expected, actual);
    }

    private static void checkZone(String name, String context, List<String> expected, List<String> actual) {
        if (expected.size() != actual.size()) {
            throw new OeException("Unexpected number of items in {} of {}: expected '{}', got '{}'",
                    name, context, expected.size(), actual.size());
        }
        for (int pos = 0; pos < expected.size(); pos++) {
            if (!expected.get(pos).equals(actual.get(pos))) {
                throw new OeException("Unexpected item in position {} in {} of {}: expected '{}', got '{}'",
                        pos, name, context, expected.get(pos), actual.get(pos));
            }
        }
    }
}
