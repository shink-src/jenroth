package org.jenroth.application;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.graphics.Camera3D.pCamera3D;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.media.MPlayer.pMediaPlayer;
import static org.jenroth.media.MPlayer.pMovie_Track;

import org.jenroth.engine.Engine;
import org.jenroth.engine.graphics.Vis;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.ui.UIGame;
import org.jenroth.gui.ui.UIPopup;
import org.jenroth.io.InputAction;
import org.jenroth.io.KeyboardInputHandler;
import org.jenroth.io.Mouse;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.platform.PlatformKey;

/**
 * The parts of the engine that {@link GameWindowHandler} calls into.
 */
interface GameWindowHandlerDeps {
    default Vec2i mapToRender(Vec2i position) {
        return render.mapToRender(position);
    }

    default void reinitializeRenderer() {
        render.reinitialize();
    }

    default RgbaImage makeFullScreenshot() {
        return render.makeFullScreenshot();
    }

    default boolean isMoviePlaying() {
        return pMovie_Track != null;
    }

    default void stopMovie() {
        pMediaPlayer.stopMovie();
    }

    default MenuType currentMenuId() {
        return GUIWindow.getCurrentMenuID();
    }

    default ScreenType currentScreenType() {
        return GUIWindow.current_screen_type;
    }

    /**
     * @return                              Whether a house window is open, C++ {@code window_SpeakInHouse != 0}.
     */
    default boolean isSpeakingInHouse() {
        return GUIWindow.window_SpeakInHouse != null;
    }

    default void addMessageCurrentFrame(UIMessageType message, int param, int param2) {
        engine._messageQueue.addMessageCurrentFrame(message, param, param2);
    }

    /**
     * @return                              Whether the options screen is waiting for a key to bind.
     */
    default boolean isSelectingKeyBinding() {
        return UIGame.currently_selected_action_for_binding != InputAction.INPUT_ACTION_INVALID;
    }

    default boolean hasKeyboardInputHandler() {
        return KeyboardInputHandler.keyboardInputHandler != null;
    }

    default boolean processTextInput(PlatformKey key, int c) {
        return KeyboardInputHandler.keyboardInputHandler.processTextInput(key, c);
    }

    default boolean guiHandleHotkey(PlatformKey key) {
        return GUIWindow.guiHandleHotkey(key) != null;
    }

    default void uiOnKeyDown(PlatformKey key) {
        Mouse.uiOnKeyDown(key);
    }

    default void backToGame() {
        Engine.backToGame();
    }

    default boolean isHoldingMouseRightButton() {
        return UIPopup.holdingMouseRightButton;
    }

    default void setHoldingMouseRightButton(boolean holding) {
        UIPopup.holdingMouseRightButton = holding;
    }

    default boolean tryUseItemOnPortrait(Vec2i position) {
        return UIPopup.tryUseItemOnPortrait(position);
    }

    /**
     * Picks what a left click acts on, ignoring decorations without events.
     */
    default void pickMouseForClick(Vec2i position) {
        if (engine != null) {
            engine.pickMouse(engine.config.gameplay.MouseInteractionDepth.value(), position.x(), position.y(),
                    Vis.vis_decoration_noevent_filter, Vis.vis_door_filter);
        }
    }

    /**
     * Picks what a right click shows information about.
     */
    default void pickMouseForInfo(Vec2i position) {
        engine.pickMouse(pCamera3D.getMouseInfoDepth(), position.x(), position.y(), Vis.vis_anything_filter,
                Vis.vis_door_filter);
    }

    default void toggleOverlays() {
        engine.toggleOverlays();
    }

    /**
     * @return                              Cursor position the game uses, see C++ {@code Mouse::setPosition}.
     */
    default Vec2i setMousePosition(Vec2i position) {
        return Mouse.mouse != null ? Mouse.mouse.setPosition(position) : position;
    }

    default void doMouseLook(Vec2i relative) {
        if (Mouse.mouse != null)
            Mouse.mouse.doMouseLook(relative);
    }

    default void mouseLeftClick(boolean isDoubleClick) {
        Mouse.mouse.uiOnMouseLeftClick(isDoubleClick);
    }

    default void toggleMouseLook() {
        Mouse.mouse.toggleMouseLook();
    }
}
