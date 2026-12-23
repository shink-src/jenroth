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

    private final GameStateDeps deps;
    private final Type type;
    private final String videoFileName;
    private IMovie movie;
    private ScreenType previousScreenType = ScreenType.SCREEN_GAME;
    private boolean skipVideo = false;

    public VideoState(GameStateDeps deps, Type type, String videoFileName) {
        this.deps = deps;
        this.type = type;
        this.videoFileName = videoFileName;
    }

    @Override
    public FsmAction enter() {
        skipVideo = false;
        previousScreenType = deps.currentScreenType();

        GameConfig config = engine.config;
        if (config.debug.NoVideo.value()
                || (config.debug.NoIntro.value() && type == Type.VIDEO_INTRO)
                || (config.debug.NoLogo.value() && type == Type.VIDEO_LOGO))
            return FsmAction.transition("videoEnd");

        movie = deps.loadFullScreenMovie(videoFileName);
        if (movie == null)
            return FsmAction.transition("videoEnd");

        // Stop the game timer and audio before playing a video
        gameTimer.setPaused(true);
        pAudioPlayer.pauseLooping();
        pAudioPlayer.musicPause();

        // Also hide the mouse cursor
        platform.setCursorShown(false);

        // Wish we could get rid of this type of screen states
        deps.setCurrentScreenType(ScreenType.SCREEN_VIDEO);

        // Actually, calling Play() does not play something but just setup some internal flags.
        movie.play();
        return FsmAction.none();
    }

    @Override
    public FsmAction update() {
        if (movie == null || skipVideo)
            return FsmAction.transition("videoEnd");

        boolean isOver = movie.renderFrame();
        if (isOver)
            return FsmAction.transition("videoEnd");

        return FsmAction.none();
    }

    @Override
    public void exit() {
        close();
        // restore the screen type that was set before the video started
        deps.setCurrentScreenType(previousScreenType);
        platform.setCursorShown(true);
    }

    @Override
    public void close() {
        if (movie != null) {
            movie.close();
            movie = null;
        }
    }

    @Override
    public boolean mousePressEvent(PlatformMouseEvent event) {
        // We skip the video if we press any mouse button
        skipVideo = true;
        return true;
    }

    @Override
    public boolean keyPressEvent(PlatformKeyEvent event) {
        // We skip the video if we press any key button
        if (!event.isAutoRepeat) {
            skipVideo = true;
            return true;
        }
        return false;
    }
}
