package org.jenroth.testing.game;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.EngineGlobals.application;
import static org.jenroth.engine.resources.EngineFileSystem.ufs;
import static org.jenroth.io.Mouse.mouse;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.jenroth.engine.EngineCall;
import org.jenroth.engine.components.control.EngineController;
import org.jenroth.engine.components.deterministic.EngineDeterministicComponent;
import org.jenroth.engine.components.trace.EngineTracePlaybackFlag;
import org.jenroth.engine.components.trace.EngineTracePlayer;
import org.jenroth.engine.components.trace.EngineTraceRecording;
import org.jenroth.engine.components.trace.EngineTraceStateAccessor;
import org.jenroth.engine.random.RandomEngineType;
import org.jenroth.io.KeyboardController;
import org.jenroth.io.Mouse;
import org.jenroth.library.config.ConfigPatch;
import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.platform.PlatformOpenGLContext;
import org.jenroth.library.platform.proxy.ProxyBase;
import org.jenroth.library.platform.proxy.ProxyOpenGLContext;
import org.jenroth.utility.Flags;
import org.jenroth.utility.system.DirectoryEntry;

/**
 * Drives the game on behalf of the tests, and ticks the tapes on every frame while taping.
 */
public final class TestController implements AutoCloseable {
    private final class TickCallback implements ProxyOpenGLContext {
        private final ProxyBase<PlatformOpenGLContext> _proxy = new ProxyBase<>();

        @Override
        public ProxyBase<PlatformOpenGLContext> openGLContextProxy() {
            return _proxy;
        }

        @Override
        public void swapBuffers() {
            // This code goes first because we FIRST write the tapes, THEN jump into the control thread, and return
            // from EngineController.tick().
            if (isTaping())
                for (Runnable callback : _tapeCallbacks)
                    callback.run();

            ProxyOpenGLContext.super.swapBuffers();
        }
    }

    private final EngineController _controller;
    private final FileSystem _tfs;
    private final float _playbackSpeed;
    private final TestCallObserver _callObserver = new TestCallObserver();
    private final List<Runnable> _tapeCallbacks = new ArrayList<>();

    public TestController(EngineController controller, FileSystem tfs, float playbackSpeed) {
        assert controller != null;
        assert tfs != null;

        _controller = controller;
        _tfs = tfs;
        _playbackSpeed = playbackSpeed;

        assert engine.callObserver == null;
        engine.callObserver = _callObserver;

        application.installComponent(TickCallback.class, new TickCallback());
    }

    @Override
    public void close() {
        _callObserver.reset();
        assert engine.callObserver == _callObserver;
        engine.callObserver = null;

        application.removeComponent(TickCallback.class);
    }

    public void loadGameFromTestData(String name) {
        _controller.loadGame(_tfs.read(name));
    }

    public void playTraceFromTestData(String saveName, String traceName) {
        playTraceFromTestData(saveName, traceName, Flags.none(), () -> {});
    }

    public void playTraceFromTestData(String saveName, String traceName, Runnable postLoadCallback) {
        playTraceFromTestData(saveName, traceName, Flags.none(), postLoadCallback);
    }

    public void playTraceFromTestData(String saveName, String traceName, Flags<EngineTracePlaybackFlag> flags) {
        playTraceFromTestData(saveName, traceName, flags, () -> {});
    }

    public void playTraceFromTestData(String saveName, String traceName, Flags<EngineTracePlaybackFlag> flags,
            Runnable postLoadCallback) {
        EngineTraceRecording recording = new EngineTraceRecording(_tfs.read(saveName), _tfs.read(traceName));

        application.component(EngineTracePlayer.class).playTrace(_controller, recording, flags, () -> {
            postLoadCallback.run();
            adjustMaxFps();
            startTaping();
        });
        stopTaping();
    }

    public void prepareForNextTest() {
        // Use frame time & rng from config defaults. However, if calling playTraceFromTestData next, these will be
        // overridden by whatever is saved in the trace file.
        EngineTraceStateAccessor.prepareForPlayback(engine.config, new ConfigPatch());
        prepareForNextTestInternal();
    }

    public void prepareForNextTest(int frameTimeMs, RandomEngineType rngType) {
        EngineTraceStateAccessor.prepareForPlayback(engine.config, new ConfigPatch());
        engine.config.debug.TraceFrameTimeMs.setValue(frameTimeMs);
        engine.config.debug.TraceRandomEngine.setValue(rngType);
        prepareForNextTestInternal();
    }

    public boolean isTaping() {
        return _callObserver.isEnabled();
    }

    public void startTaping() {
        assert !isTaping();
        _callObserver.setEnabled(true);
    }

    public void stopTaping() {
        assert isTaping();
        _callObserver.setEnabled(false);
    }

    <T> TestTape<T> recordTape(Supplier<? extends T> callback) {
        TestTape.State<T> state = new TestTape.State<>(callback);
        _tapeCallbacks.add(state::tick);
        return new TestTape<>(state);
    }

    <T> TestTape<AccessibleVector<T>> recordFunctionTape(EngineCall call) {
        return recordTape(_callObserver.<T>record(call));
    }

    private void prepareForNextTestInternal() {
        int frameTimeMs = engine.config.debug.TraceFrameTimeMs.value();
        RandomEngineType rngType = engine.config.debug.TraceRandomEngine.value();

        for (DirectoryEntry entry : ufs.ls(""))
            ufs.remove(entry.name());

        _callObserver.reset();
        _tapeCallbacks.clear();
        mouse.SetMouseLook(Mouse.MouseLookState.Disabled);
        application.component(KeyboardController.class).reset();

        // Clear the message queue, otherwise spells can roll over between test runs.
        // TODO(captainurist): this should really happen somewhere in the main loop. When new game is started, or a
        // save is loaded.
        engine._messageQueue.clear();

        _controller.goToMainMenu();
        adjustMaxFps(); // Set max fps AFTER going to the main menu, so that the latter one is done quickly.

        // Menu transition might depend on the previous test's state and consume rng calls. We don't want that, so
        // restart the deterministic component last.
        application.component(EngineDeterministicComponent.class).restart(frameTimeMs, rngType);
    }

    private void adjustMaxFps() {
        // FPS are unlimited by default, and speed over x1000 isn't really distinguishable from unlimited FPS.
        if (_playbackSpeed < 1000.0f) {
            int fps = (int) (_playbackSpeed * 1000 / engine.config.debug.TraceFrameTimeMs.value());
            engine.config.graphics.FPSLimit.setValue(Math.max(1, fps));
        }
    }
}
