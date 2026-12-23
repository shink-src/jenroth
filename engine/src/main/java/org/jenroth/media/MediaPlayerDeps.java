package org.jenroth.media;

import static org.jenroth.engine.Engine.engine;

import org.jenroth.application.GameConfig;
import org.jenroth.engine.EngineCall;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.ScreenType;
import org.jenroth.library.geometry.Sizei;

/**
 * The parts of the engine that the media player calls into and that tests replace.
 */
interface MediaPlayerDeps {
    default GameConfig config() {
        return engine.config;
    }

    default void notifyPlayMovie(String movieName) {
        if (engine.callObserver != null)
            engine.callObserver.notify(EngineCall.CALL_PLAY_MOVIE, movieName);
    }

    default Sizei windowSize() {
        return EngineGlobals.window.size();
    }

    /**
     * @return                              Whether the application is inactive.
     */
    default boolean messageLoopWithWait() {
        return EngineGlobals.messageLoopWithWait();
    }

    default void setCurrentScreenType(ScreenType type) {
        GUIWindow.current_screen_type = type;
    }

    default void clearMessageQueue() {
        engine._messageQueue.clear();
    }
}
