package org.jenroth.arcomage;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;

import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.graphics.FrameLimiter;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.ui.UIHouses;
import org.jenroth.io.InputAction;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.platform.PlatformKey;

/**
 * The parts of the engine that Arcomage calls into and that tests replace.
 */
interface ArcomageDeps {
    FrameLimiter FRAME_LIMITER = new FrameLimiter();

    /**
     * @return                              Width of {@code text} in the comic font.
     */
    default int GetLineWidth(String text) {
        return assets.pFontComic.GetLineWidth(text);
    }

    /**
     * @return                              Line height of the comic font.
     */
    default int GetHeight() {
        return assets.pFontComic.GetHeight();
    }

    /**
     * Draws {@code text} in the comic font into the primary window.
     */
    default void DrawText(Vec2i position, Color color, String text) {
        GUIWindow.DrawText(assets.pFontComic, position, color, text, GUIWindow.pPrimaryWindow.frameRect);
    }

    default void processMessages() {
        EngineGlobals.eventLoop.processMessages(EngineGlobals.eventHandler);
    }

    default boolean isBound(InputAction action, PlatformKey key) {
        return engine.keyboardActionMapping.isBound(action, key);
    }

    default int FPSLimit() {
        return engine.config.graphics.FPSLimit.value();
    }

    default void frameLimiterReset() {
        FRAME_LIMITER.reset();
    }

    default void frameLimiterTick(int targetFPS) {
        FRAME_LIMITER.tick(targetFPS);
    }

    /**
     * @return                              House of the open house window.
     */
    default HouseId speakingHouse() {
        return GUIWindow.window_SpeakInHouse.houseId();
    }

    /**
     * Goes back to the tavern menu if its movie is still playing.
     */
    default void BackToHouseMenu() {
        UIHouses.BackToHouseMenu();
    }
}
