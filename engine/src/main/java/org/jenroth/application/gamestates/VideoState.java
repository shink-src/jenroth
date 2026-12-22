package org.jenroth.application.gamestates;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import org.jenroth.application.GameConfig;
import org.jenroth.gui.ScreenType;
import org.jenroth.library.fsm.FsmAction;
import org.jenroth.library.fsm.FsmState;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.PlatformMouseEvent;
import org.jenroth.media.IMovie;

public final class VideoState implements FsmState, AutoCloseable {
    public enum Type {
        VIDEO_LOGO,
        VIDEO_INTRO
    }

    private final GameStateDeps _deps;
    private final Type _type;
    private final String _videoFileName;
    private IMovie _movie;
    private ScreenType _previousScreenType = ScreenType.SCREEN_GAME;
    private boolean _skipVideo = false;

    public VideoState(GameStateDeps deps, Type type, String videoFileName) {
        _deps = deps;
        _type = type;
        _videoFileName = videoFileName;
    }

    @Override
    public FsmAction enter() {
        _skipVideo = false;
        _previousScreenType = _deps.currentScreenType();

        GameConfig config = engine.config;
        if (config.debug.NoVideo.value()
                || (config.debug.NoIntro.value() && _type == Type.VIDEO_INTRO)
                || (config.debug.NoLogo.value() && _type == Type.VIDEO_LOGO))
            return FsmAction.transition("videoEnd");

        _movie = _deps.loadFullScreenMovie(_videoFileName);
        if (_movie == null)
            return FsmAction.transition("videoEnd");

        // Stop the game timer and audio before playing a video
        gameTimer.setPaused(true);
        pAudioPlayer.pauseLooping();
        pAudioPlayer.MusicPause();

        // Also hide the mouse cursor
        platform.setCursorShown(false);

        // Wish we could get rid of this type of screen states
        _deps.setCurrentScreenType(ScreenType.SCREEN_VIDEO);

        // Actually, calling Play() does not play something but just setup some internal flags.
        _movie.Play();
        return FsmAction.none();
    }

    @Override
    public FsmAction update() {
        if (_movie == null || _skipVideo)
            return FsmAction.transition("videoEnd");

        boolean isOver = _movie.renderFrame();
        if (isOver)
            return FsmAction.transition("videoEnd");

        return FsmAction.none();
    }

    @Override
    public void exit() {
        close();
        // restore the screen type that was set before the video started
        _deps.setCurrentScreenType(_previousScreenType);
        platform.setCursorShown(true);
    }

    @Override
    public void close() {
        if (_movie != null) {
            _movie.close();
            _movie = null;
        }
    }

    @Override
    public boolean mousePressEvent(PlatformMouseEvent event) {
        // We skip the video if we press any mouse button
        _skipVideo = true;
        return true;
    }

    @Override
    public boolean keyPressEvent(PlatformKeyEvent event) {
        // We skip the video if we press any key button
        if (!event.isAutoRepeat) {
            _skipVideo = true;
            return true;
        }
        return false;
    }
}
