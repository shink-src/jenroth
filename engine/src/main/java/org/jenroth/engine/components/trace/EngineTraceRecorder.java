package org.jenroth.engine.components.trace;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.resources.EngineFileSystem.ufs;
import static org.jenroth.library.logger.Logger.MM_INFO;

import org.jenroth.core.trace.EventTrace;
import org.jenroth.engine.components.control.EngineController;
import org.jenroth.engine.components.deterministic.EngineDeterministicComponent;
import org.jenroth.engine.random.RandomEngineType;
import org.jenroth.io.KeyboardController;
import org.jenroth.library.config.ConfigPatch;
import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.platform.application.PlatformApplicationAware;
import org.jenroth.utility.memory.Blob;

/**
 * Component that exposes a trace recording interface. Doesn't have a {@code Component} in its name because who likes
 * class names half a screen long.
 *
 * <p>Depends on {@link EngineDeterministicComponent} and {@link EngineTraceSimpleRecorder}, install them into
 * {@code PlatformApplication} first.
 *
 * <p>Note that the difference from {@link EngineTraceSimpleRecorder} is that this component isn't dumb and offers a
 * complete solution to trace recording. Traces that were recorded with {@code startRecording} /
 * {@code finishRecording} can then be played back with {@link EngineTracePlayer}.
 *
 * <p>Some notes on how this works. When starting trace recording:
 * <ul>
 * <li>The game is saved.
 * <li>Then it is loaded right away. Loading is managed from the control thread.
 * <li>Then deterministic mode is entered, and actual event recording is started.
 * </ul>
 *
 * <p>Why do we need to start trace recording with loading the game? Loading the game updates the states of all actors
 * on the map, and since trace recording and playback must start in the same state, the only option that we have is to
 * start both trace playback and trace recording by loading the same save.
 */
public class EngineTraceRecorder implements PlatformApplicationAware {
    private final Installation _installation = new Installation();
    private Blob _savedGame = new Blob();
    private EventTrace _trace;
    private ConfigPatch _configSnapshot;
    private Runnable _fsRollback;

    /**
     * Starts trace recording. This method needs to be called from the control thread, see
     * {@code EngineControlComponent}.
     *
     * @param game                          Engine controller.
     * @param savedGame                     Saved game to load instead of starting recording from the current game
     *                                      state, can be empty.
     */
    public void startRecording(EngineController game, Blob savedGame) {
        assert !isRecording();

        _savedGame = Blob.share(savedGame);
        _trace = new EventTrace();
        _configSnapshot = ConfigPatch.fromConfig(engine.config);

        game.resizeWindow(640, 480);
        game.tick();

        int frameTimeMs = engine.config.debug.TraceFrameTimeMs.value();
        RandomEngineType rngType = engine.config.debug.TraceRandomEngine.value();

        if (_savedGame.isEmpty())
            _savedGame = game.saveGame();
        _trace.header.saveFileSize = _savedGame.size();

        // Reset all pressed buttons. It's important to do this before loading the game b/c game loading peeks into
        // pressed buttons and does all kinds of weird stuff.
        component(KeyboardController.class).reset();

        engine.config.graphics.FPSLimit.setValue(0);
        game.goToMainMenu(); // This might call into a random engine.
        component(EngineDeterministicComponent.class).restart(frameTimeMs, rngType);
        game.loadGame(_savedGame);
        _trace.header.afterLoadRandomState = grng.peek(1024 * 1024);
        component(EngineDeterministicComponent.class).restart(frameTimeMs, rngType);

        _trace.header.startState = EngineTraceStateAccessor.makeGameState();
        _trace.header.config = EngineTraceStateAccessor.prepareForRecording(engine.config);

        // Same as in EngineTracePlayer - replace user fs with a filesystem that only has the current save.
        MemoryFileSystem ramFs = new MemoryFileSystem("ramfs");
        ramFs.write("saves/!!!save.mm7", _savedGame);
        _fsRollback = swapUserFileSystem(ramFs);

        component(EngineTraceSimpleRecorder.class).startRecording();

        MM_INFO("Tracing started.");
    }

    /**
     * Finishes trace recording. This method needs to be called from the control thread, see
     * {@code EngineControlComponent}.
     *
     * @param game                          Engine controller.
     * @return                              Resulting recording.
     */
    public EngineTraceRecording finishRecording(EngineController game) {
        assert isRecording();

        try {
            _trace.events = component(EngineTraceSimpleRecorder.class).finishRecording();
            _trace.header.endState = EngineTraceStateAccessor.makeGameState();
            return new EngineTraceRecording(_savedGame, EventTrace.toJsonBlob(_trace));
        } finally {
            if (_fsRollback != null)
                _fsRollback.run();
            _fsRollback = null;
            _savedGame = new Blob();
            _trace = null;
            component(EngineDeterministicComponent.class).finish();
            _configSnapshot.apply(engine.config); // Roll back all config changes.
            _configSnapshot = null;
        }
    }

    /**
     * @return                              Whether recording is in progress. Make sure to call this method only from
     *                                      the control thread, otherwise you basically can't reason about the current
     *                                      recording state.
     */
    public boolean isRecording() {
        return _trace != null;
    }

    @Override
    public Installation platformInstallation() {
        return _installation;
    }

    static Runnable swapUserFileSystem(FileSystem fs) {
        FileSystem previous = ufs;
        ufs = fs;
        return () -> ufs = previous;
    }
}
