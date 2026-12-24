package org.jenroth.application;

import static org.jenroth.arcomage.Arcomage.pArcomageGame;
import static org.jenroth.engine.EngineGlobals.engineFlags;
import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.engine.EngineGlobals.window;
import static org.jenroth.engine.resources.EngineFileSystem.ufs;
import static org.jenroth.io.KeyboardActionMapping.keyboardActionMapping;
import static org.jenroth.library.logger.Logger.mmInfo;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.List;
import org.jenroth.arcomage.ArcomageGame;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineFlag;
import org.jenroth.engine.Mm7Data;
import org.jenroth.engine.Timer;
import org.jenroth.engine.components.control.EngineControlComponent;
import org.jenroth.engine.components.control.EngineController;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.Png;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformGamepadAxisEvent;
import org.jenroth.library.platform.PlatformGamepadEvent;
import org.jenroth.library.platform.PlatformGamepadKeyEvent;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.PlatformModifier;
import org.jenroth.library.platform.PlatformMouseButton;
import org.jenroth.library.platform.PlatformMouseEvent;
import org.jenroth.library.platform.PlatformMoveEvent;
import org.jenroth.library.platform.PlatformResizeEvent;
import org.jenroth.library.platform.PlatformWindowEvent;
import org.jenroth.library.platform.PlatformWindowMode;
import org.jenroth.library.platform.application.PlatformApplicationAware;
import org.jenroth.library.platform.filters.PlatformEventFilter;
import org.jenroth.utility.Flags;

/**
 * Turns window, keyboard, mouse and gamepad events into game actions, and keeps the window and the config in sync.
 */
public class GameWindowHandler implements PlatformEventFilter, PlatformApplicationAware {
    /**
     * @param display                       Index of the display the window is on.
     * @param position                      Window position.
     * @param size                          Window size.
     */
    public record WindowPosition(int display, Vec2i position, Sizei size) {}

    private final Installation installation = new Installation();
    private final GameWindowHandlerDeps deps;
    private boolean closing = false;

    public GameWindowHandler() {
        this(new GameWindowHandlerDeps() {});
    }

    GameWindowHandler(GameWindowHandlerDeps deps) {
        this.deps = deps;
    }

    @Override
    public Installation platformInstallation() {
        return installation;
    }

    /**
     * @param config                        Config to read.
     * @return                              Window position and size to apply, in desktop coordinates.
     */
    public WindowPosition getWindowConfigPosition(GameConfig config) {
        List<Recti> displays = platform.displayGeometries();

        Vec2i pos = new Vec2i(config.window.PositionX.value(), config.window.PositionY.value());
        Sizei size = new Sizei(config.window.Width.value(), config.window.Height.value());
        PlatformWindowMode mode = config.window.Mode.value();

        Recti displayRect = new Recti();
        int display = config.window.Display.value();
        if (display > 0 && display < displays.size()) {
            displayRect = displays.get(display);
        } else if (!displays.isEmpty()) {
            displayRect = displays.get(0);
        }

        if (mode == PlatformWindowMode.WINDOW_MODE_FULLSCREEN_BORDERLESS) {
            pos = displayRect.topLeft();
        } else if (new Recti(new Vec2i(0, 0), displayRect.size()).contains(pos)) {
            pos = pos.plus(displayRect.topLeft());
        } else if (!displayRect.equals(new Recti())) {
            pos = displayRect.center().minus(new Vec2i(size.w(), size.h()).dividedBy(2));
        } else {
            pos = new Vec2i(0, 0); // DisplayGeometries() failed so we just give up.
        }

        return new WindowPosition(display, pos, size);
    }

    public WindowPosition getWindowRelativePosition() {
        return getWindowRelativePosition(window.position());
    }

    /**
     * @param position                      Window position in desktop coordinates.
     * @return                              The display containing {@code position}, the position relative to it, and
     *                                      the window size. The position is (-1, -1) if no display contains it.
     */
    public WindowPosition getWindowRelativePosition(Vec2i position) {
        List<Recti> displays = platform.displayGeometries();

        // Fallback is centered on display 0.
        Vec2i relativePos = new Vec2i(-1, -1);
        int display = 0;

        for (int i = 0; i < displays.size(); i++) {
            if (displays.get(i).contains(position)) {
                display = i;
                relativePos = position.minus(displays.get(i).topLeft());
                break;
            }
        }

        return new WindowPosition(display, relativePos, window.size());
    }

    public void updateWindowFromConfig(GameConfig config) {
        Sizei size = new Sizei(config.window.Width.value(), config.window.Height.value());
        Vec2i pos = getWindowConfigPosition(config).position();
        PlatformWindowMode mode = config.window.Mode.value();

        window.setPosition(pos);
        window.resize(size);
        window.setTitle(config.window.Title.value());
        window.setGrabsMouse(config.window.MouseGrab.value());
        window.setWindowMode(mode);
        window.setResizable(config.window.Resizable.value());
        window.setVisible(true);
    }

    public void updateConfigFromWindow(GameConfig config) {
        WindowPosition relative = getWindowRelativePosition();

        // Skip updating window position in fullscreen where window always forcefully moved to {0,0} position.
        PlatformWindowMode mode = window.windowMode();
        if (isPositionable(mode)) {
            config.window.PositionX.setValue(relative.position().x());
            config.window.PositionY.setValue(relative.position().y());
            config.window.Display.setValue(relative.display());
        }
        // Skip updating window dimensions in borderless fullscreen as window always resized to monitor's resolution.
        if (mode != PlatformWindowMode.WINDOW_MODE_FULLSCREEN_BORDERLESS) {
            config.window.Width.setValue(relative.size().w());
            config.window.Height.setValue(relative.size().h());
        }
        config.window.Mode.setValue(mode);
        config.window.MouseGrab.setValue(window.grabsMouse());
        config.window.Resizable.setValue(window.isResizable());
    }

    @Override
    public boolean keyPressEvent(PlatformKeyEvent event) {
        handleKeyPress(event.key, event.mods, event.isAutoRepeat);
        return false;
    }

    @Override
    public boolean keyReleaseEvent(PlatformKeyEvent event) {
        return false;
    }

    @Override
    public boolean mouseMoveEvent(PlatformMouseEvent event) {
        onMouseMove(deps.mapToRender(event.pos), event.rel, event.buttons.has(PlatformMouseButton.BUTTON_LEFT),
                event.buttons.has(PlatformMouseButton.BUTTON_RIGHT));
        return false;
    }

    @Override
    public boolean mousePressEvent(PlatformMouseEvent event) {
        Vec2i position = deps.mapToRender(event.pos);
        if (event.button == PlatformMouseButton.BUTTON_LEFT) {
            if (event.isDoubleClick) {
                onMouseLeftDoubleClick(position);
            } else {
                onMouseLeftClick(position, false);
            }
        } else if (event.button == PlatformMouseButton.BUTTON_RIGHT) {
            if (event.isDoubleClick) {
                onMouseRightDoubleClick(position);
            } else {
                onMouseRightClick(position);
            }
        }
        return false;
    }

    @Override
    public boolean mouseReleaseEvent(PlatformMouseEvent event) {
        if (event.button == PlatformMouseButton.BUTTON_LEFT) {
            onMouseLeftUp();
        } else if (event.button == PlatformMouseButton.BUTTON_RIGHT) {
            onMouseRightUp();
        }
        return false;
    }

    @Override
    public boolean moveEvent(PlatformMoveEvent event) {
        // Move events also fire on toggling fullscreen. The position to restore is the one from before entering
        // fullscreen, not the {0,0} that fullscreen forces the window to.
        if (isPositionable(window.windowMode())) {
            WindowPosition relative = getWindowRelativePosition(event.pos);
            GameConfig config = Engine.engine.config;
            config.window.PositionX.setValue(relative.position().x());
            config.window.PositionY.setValue(relative.position().y());
            config.window.Display.setValue(relative.display());
        }
        return false;
    }

    @Override
    public boolean resizeEvent(PlatformResizeEvent event) {
        deps.reinitializeRenderer();
        if (isPositionable(window.windowMode())) {
            WindowPosition relative = getWindowRelativePosition();
            GameConfig config = Engine.engine.config;
            config.window.PositionX.setValue(relative.position().x());
            config.window.PositionY.setValue(relative.position().y());
            config.window.Width.setValue(relative.size().w());
            config.window.Height.setValue(relative.size().h());
        }
        return false;
    }

    @Override
    public boolean activationEvent(PlatformWindowEvent event) {
        if (event.type == PlatformEventType.EVENT_WINDOW_ACTIVATE) {
            onActivated();
        } else if (event.type == PlatformEventType.EVENT_WINDOW_DEACTIVATE) {
            onDeactivated();
        }
        return false;
    }

    @Override
    public boolean closeEvent(PlatformWindowEvent event) {
        if (closing)
            return false;
        closing = true;

        // TODO(captainurist): That's a very convoluted way to exit the game, redo this properly once we have a unified
        //                     event loop.
        engineFlags = engineFlags.without(EngineFlag.ENGINE_APP_INACTIVE);
        component(EngineControlComponent.class).runControlRoutine(EngineController::exitGame);
        return false;
    }

    @Override
    public boolean gamepadConnectionEvent(PlatformGamepadEvent event) {
        mmInfo("Gamepad {}, model='{}', serial='{}'",
                event.type == PlatformEventType.EVENT_GAMEPAD_CONNECTED ? "connected" : "disconnected",
                event.gamepad.model(), event.gamepad.serial());
        return false;
    }

    @Override
    public boolean gamepadKeyPressEvent(PlatformGamepadKeyEvent event) {
        handleKeyPress(event.key, Flags.none(), false);
        return false;
    }

    @Override
    public boolean gamepadKeyReleaseEvent(PlatformGamepadKeyEvent event) {
        return false;
    }

    @Override
    public boolean gamepadAxisEvent(PlatformGamepadAxisEvent event) {
        PlatformKey key = event.axis;
        float value = event.value;

        // TODO(captainurist): this is temporary, we need separate axis enum and proper axis handling
        if (value < 0) {
            if (key == PlatformKey.KEY_GAMEPAD_LEFTSTICK_RIGHT) {
                key = PlatformKey.KEY_GAMEPAD_LEFTSTICK_LEFT;
            } else if (key == PlatformKey.KEY_GAMEPAD_RIGHTSTICK_RIGHT) {
                key = PlatformKey.KEY_GAMEPAD_RIGHTSTICK_LEFT;
            } else if (key == PlatformKey.KEY_GAMEPAD_LEFTSTICK_DOWN) {
                key = PlatformKey.KEY_GAMEPAD_LEFTSTICK_UP;
            } else if (key == PlatformKey.KEY_GAMEPAD_RIGHTSTICK_DOWN) {
                key = PlatformKey.KEY_GAMEPAD_RIGHTSTICK_UP;
            }

            value = -value;
        }

        // TODO: deadzone should be configurable and default should be lowered once we implement proper axis event
        //       processing.
        if (value >= 0.5f)
            handleKeyPress(key, Flags.none(), false);
        return false;
    }

    private static boolean isPositionable(PlatformWindowMode mode) {
        return mode == PlatformWindowMode.WINDOW_MODE_WINDOWED || mode == PlatformWindowMode.WINDOW_MODE_BORDERLESS;
    }

    /**
     * @return                              The character that {@code key} types, or 0 if it doesn't type one.
     */
    private static char platformKeyToChar(PlatformKey key, Flags<PlatformModifier> mods) {
        if (key.value() >= PlatformKey.KEY_DIGIT_0.value() && key.value() <= PlatformKey.KEY_DIGIT_9.value()) {
            return (char) (key.value() - PlatformKey.KEY_DIGIT_0.value() + '0');
        } else if (key.value() >= PlatformKey.KEY_NUMPAD_0.value() && key.value() <= PlatformKey.KEY_NUMPAD_9.value()
                && mods.has(PlatformModifier.MOD_NUM)) {
            return (char) (key.value() - PlatformKey.KEY_NUMPAD_0.value() + '0');
        } else if (key.value() >= PlatformKey.KEY_A.value() && key.value() <= PlatformKey.KEY_Z.value()) {
            char first = mods.has(PlatformModifier.MOD_SHIFT) ? 'A' : 'a';
            return (char) (key.value() - PlatformKey.KEY_A.value() + first);
        }

        return 0;
    }

    private void handleKeyPress(PlatformKey key, Flags<PlatformModifier> mods, boolean isAutoRepeat) {
        boolean hotkeyHandled = onChar(key, -1);

        if (!isAutoRepeat) // Do not use autorepeat for game actions, only for text input.
            onKey(key);

        char c = platformKeyToChar(key, mods);

        // Skip the char call when a button hotkey already consumed the key, both calls fall through to
        // GUI_HandleHotkey and the button message would be posted twice.
        if (c != 0 && !hotkeyHandled)
            onChar(key, c);
    }

    private boolean onChar(PlatformKey key, int c) {
        if (!deps.hasKeyboardInputHandler())
            return false;

        // backspace, enter, esc (text input), controls binding
        boolean textInputHandled = deps.processTextInput(key, c);

        // regular text input
        if (c != -1)
            textInputHandled |= deps.processTextInput(PlatformKey.KEY_CHAR, c);

        if (!textInputHandled)
            return deps.guiHandleHotkey(key); // try other hotkeys
        return false;
    }

    private void onKey(PlatformKey key) {
        if (!deps.hasKeyboardInputHandler() || keyboardActionMapping == null)
            return;

        if (isBound(InputAction.INPUT_ACTION_TAKE_SCREENSHOT, key)) {
            onScreenshot();
            return;
        } else if (isBound(InputAction.INPUT_ACTION_TOGGLE_WINDOW_MODE, key)) {
            onToggleWindowMode();
            return;
        } else if (isBound(InputAction.INPUT_ACTION_TOGGLE_MOUSE_LOOK, key)) {
            if (deps.currentScreenType() == ScreenType.SCREEN_GAME)
                deps.toggleMouseLook();
            return;
        }

        if (deps.isSelectingKeyBinding()) {
            // we're setting a key binding in options
            deps.processTextInput(key, -1);
        } else if (pArcomageGame._gameInProgress) {
            ArcomageGame.onKeyPress(key);
        } else {
            deps.stopMovie();
            if (isBound(InputAction.INPUT_ACTION_PARTY_CREATION_DONE, key)) {
                deps.uiOnKeyDown(key);
            } else if (isBound(InputAction.INPUT_ACTION_ESCAPE, key)) {
                addMessage(UIMessageType.UIMSG_Escape);
            } else if (isBound(InputAction.INPUT_ACTION_OPEN_CONSOLE, key)) {
                deps.toggleOverlays();
            } else if (isBound(InputAction.INPUT_ACTION_QUICK_SAVE, key)
                    && deps.currentScreenType() == ScreenType.SCREEN_GAME) {
                addMessage(UIMessageType.UIMSG_QuickSave);
            } else if (isBound(InputAction.INPUT_ACTION_QUICK_LOAD, key)) {
                addMessage(UIMessageType.UIMSG_QuickLoad);
            } else if (isBound(InputAction.INPUT_ACTION_DIALOG_LEFT, key)
                    || isBound(InputAction.INPUT_ACTION_DIALOG_RIGHT, key)
                    || isBound(InputAction.INPUT_ACTION_DIALOG_UP, key)
                    || isBound(InputAction.INPUT_ACTION_DIALOG_DOWN, key)
                    || isBound(InputAction.INPUT_ACTION_DIALOG_PRESS, key)) {
                ScreenType screen = deps.currentScreenType();
                if (screen != ScreenType.SCREEN_GAME && screen != ScreenType.SCREEN_GAMEOVER_WINDOW)
                    deps.uiOnKeyDown(key);
            }
        }
    }

    private static boolean isBound(InputAction action, PlatformKey key) {
        return keyboardActionMapping.isBound(action, key);
    }

    private void addMessage(UIMessageType message) {
        deps.addMessageCurrentFrame(message, deps.isSpeakingInHouse() ? 1 : 0, 0);
    }

    private void onScreenshot() {
        GameConfig config = Engine.engine.config;
        config.settings.ScreenshotNumber.increment();
        String path = String.format("screenshots/screenshot_%05d.png", config.settings.ScreenshotNumber.value());
        ufs.write(path, Png.encode(deps.makeFullScreenshot()));
    }

    private void onToggleWindowMode() {
        PlatformWindowMode mode = switch (window.windowMode()) {
            case WINDOW_MODE_WINDOWED, WINDOW_MODE_BORDERLESS -> PlatformWindowMode.WINDOW_MODE_FULLSCREEN_BORDERLESS;
            case WINDOW_MODE_FULLSCREEN_BORDERLESS -> PlatformWindowMode.WINDOW_MODE_WINDOWED;
        };

        GameConfig config = Engine.engine.config;
        window.setWindowMode(mode);
        config.window.Mode.setValue(mode);
        if (isPositionable(mode)) {
            window.resize(new Sizei(config.window.Width.value(), config.window.Height.value()));
            window.setPosition(getWindowConfigPosition(config).position());
        }
        deps.reinitializeRenderer();
    }

    private void onMouseLeftClick(Vec2i position, boolean isDoubleClick) {
        if (pArcomageGame._gameInProgress) {
            ArcomageGame.onMouseClick(0, true);
        } else {
            deps.stopMovie();

            position = deps.setMousePosition(position);

            if (deps.currentMenuId() == MenuType.MENU_CREATEPARTY)
                deps.uiOnKeyDown(PlatformKey.KEY_SELECT);

            if (Engine.engine != null)
                deps.pickMouseForClick(position);

            deps.mouseLeftClick(isDoubleClick);
        }
    }

    private void onMouseRightClick(Vec2i position) {
        if (pArcomageGame._gameInProgress) {
            ArcomageGame.onMouseClick(1, true);
            return;
        }

        deps.stopMovie();
        position = deps.setMousePosition(position);

        if (Engine.engine != null)
            deps.pickMouseForInfo(position);

        // Decide here whether the right-press should enter "show popup" mode.
        if (deps.currentScreenType() == ScreenType.SCREEN_VIDEO || deps.currentMenuId() == MenuType.MENU_MAIN)
            return; // No popup mode on these screens.

        Sizei uiDims = Renderer.render != null ? Renderer.render.getUiDimensions() : new Sizei(640, 480);
        if (position.x() < 1 || position.y() < 1 || position.x() > uiDims.w() - 2 || position.y() > uiDims.h() - 2) {
            deps.backToGame(); // Explicit cancel via edge of screen.
            return;
        }

        // TODO(captainurist): `UI_OnMouseRightClick` is a mixed-concern dispatcher - it both draws popups and runs
        // actions (potion mixing, identify/repair, monster-id speech). It should be split into two functions: one for
        // popup rendering (called from `GUI_UpdateWindows`) and one for press-time actions (called from here). When
        // that split happens, this `tryUseItemOnPortrait` call should be folded into the actions function so all
        // "right-click mutates something" paths sit alongside each other in the press handler.
        if (deps.tryUseItemOnPortrait(position))
            return; // Item used on character, do not enter popup mode.

        // OK, enter popup mode!
        Timer.gameTimer.setPaused(true);
        deps.setHoldingMouseRightButton(true);
    }

    private void onMouseLeftUp() {
        if (pArcomageGame._gameInProgress) {
            ArcomageGame.onMouseClick(0, false);
        } else if (!deps.isHoldingMouseRightButton()) {
            deps.backToGame();
        }
    }

    private void onMouseRightUp() {
        if (pArcomageGame._gameInProgress) {
            ArcomageGame.onMouseClick(1, false);
        } else {
            deps.backToGame();
        }
    }

    private void onMouseLeftDoubleClick(Vec2i position) {
        if (pArcomageGame._gameInProgress) {
            ArcomageGame.onMouseClick(0, true);
        } else {
            onMouseLeftClick(position, true);
        }
    }

    private void onMouseRightDoubleClick(Vec2i position) {
        if (pArcomageGame._gameInProgress) {
            ArcomageGame.onMouseClick(1, true);
        } else {
            onMouseRightClick(position);
        }
    }

    private void onMouseMove(Vec2i position, Vec2i relative, boolean left_button, boolean right_button) {
        if (pArcomageGame._gameInProgress) {
            ArcomageGame.onMouseMove(position);
            ArcomageGame.onMouseClick(0, left_button);
            ArcomageGame.onMouseClick(1, right_button);
        } else {
            deps.setMousePosition(position);
            deps.doMouseLook(relative);
        }
    }

    private void onActivated() {
        if (engineFlags.has(EngineFlag.ENGINE_APP_INACTIVE)) {
            deps.reinitializeRenderer();

            engineFlags = engineFlags.without(EngineFlag.ENGINE_APP_INACTIVE);

            if (!pArcomageGame._gameInProgress) {
                if (engineFlags.has(EngineFlag.ENGINE_GAME_TIMER_PAUSED_BEFORE_DEACTIVATE)) {
                    engineFlags = engineFlags.without(EngineFlag.ENGINE_GAME_TIMER_PAUSED_BEFORE_DEACTIVATE);
                } else {
                    Timer.gameTimer.setPaused(false);
                }
                if (engineFlags.has(EngineFlag.ENGINE_ANIM_TIMER_PAUSED_BEFORE_DEACTIVATE)) {
                    engineFlags = engineFlags.without(EngineFlag.ENGINE_ANIM_TIMER_PAUSED_BEFORE_DEACTIVATE);
                } else {
                    Timer.animTimer.setPaused(false);
                }
            }

            pAudioPlayer.resumeSounds();
            if (!Mm7Data.GameOverNoSound && !deps.isMoviePlaying()) // continue an audio track
                pAudioPlayer.musicResume();
        }
    }

    private void onDeactivated() {
        if (!engineFlags.has(EngineFlag.ENGINE_APP_INACTIVE)) {
            engineFlags = engineFlags.with(EngineFlag.ENGINE_APP_INACTIVE);
            if (Timer.gameTimer != null) {
                if (Timer.gameTimer.isPaused()) {
                    engineFlags = engineFlags.with(EngineFlag.ENGINE_GAME_TIMER_PAUSED_BEFORE_DEACTIVATE);
                } else {
                    Timer.gameTimer.setPaused(true);
                }
            }

            if (Timer.animTimer != null) {
                if (Timer.animTimer.isPaused()) {
                    engineFlags = engineFlags.with(EngineFlag.ENGINE_ANIM_TIMER_PAUSED_BEFORE_DEACTIVATE);
                } else {
                    Timer.animTimer.setPaused(true);
                }
            }

            if (pAudioPlayer != null) {
                pAudioPlayer.pauseAllSounds();
                pAudioPlayer.musicPause();
            }
        }
    }
}
