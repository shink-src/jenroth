package org.jenroth.application;

import static org.jenroth.arcomage.Arcomage.pArcomageGame;
import static org.jenroth.engine.EngineGlobals.engineFlags;
import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.engine.EngineGlobals.window;
import static org.jenroth.engine.resources.EngineFileSystem.ufs;
import static org.jenroth.io.KeyboardActionMapping.keyboardActionMapping;
import static org.jenroth.library.logger.Logger.MM_INFO;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.List;
import org.jenroth.arcomage.ArcomageGame;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineFlag;
import org.jenroth.engine.Mm7_data;
import org.jenroth.engine.Timer;
import org.jenroth.engine.components.control.EngineControlComponent;
import org.jenroth.engine.components.control.EngineController;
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

    private final Installation _installation = new Installation();
    private final GameWindowHandlerDeps _deps;
    private boolean _closing = false;

    public GameWindowHandler() {
        this(new GameWindowHandlerDeps() {});
    }

    GameWindowHandler(GameWindowHandlerDeps deps) {
        _deps = deps;
    }

    @Override
    public Installation platformInstallation() {
        return _installation;
    }

    /**
     * @param config                        Config to read.
     * @return                              Window position and size to apply, in desktop coordinates.
     */
    public WindowPosition GetWindowConfigPosition(GameConfig config) {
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

    public WindowPosition GetWindowRelativePosition() {
        return GetWindowRelativePosition(window.position());
    }

    /**
     * @param position                      Window position in desktop coordinates.
     * @return                              The display containing {@code position}, the position relative to it, and
     *                                      the window size. The position is (-1, -1) if no display contains it.
     */
    public WindowPosition GetWindowRelativePosition(Vec2i position) {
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

    public void UpdateWindowFromConfig(GameConfig config) {
        Sizei size = new Sizei(config.window.Width.value(), config.window.Height.value());
        Vec2i pos = GetWindowConfigPosition(config).position();
        PlatformWindowMode mode = config.window.Mode.value();

        window.setPosition(pos);
        window.resize(size);
        window.setTitle(config.window.Title.value());
        window.setGrabsMouse(config.window.MouseGrab.value());
        window.setWindowMode(mode);
        window.setResizable(config.window.Resizable.value());
        window.setVisible(true);
    }

    public void UpdateConfigFromWindow(GameConfig config) {
        WindowPosition relative = GetWindowRelativePosition();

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
        OnMouseMove(_deps.mapToRender(event.pos), event.rel, event.buttons.has(PlatformMouseButton.BUTTON_LEFT),
                event.buttons.has(PlatformMouseButton.BUTTON_RIGHT));
        return false;
    }

    @Override
    public boolean mousePressEvent(PlatformMouseEvent event) {
        Vec2i position = _deps.mapToRender(event.pos);
        if (event.button == PlatformMouseButton.BUTTON_LEFT) {
            if (event.isDoubleClick) {
                OnMouseLeftDoubleClick(position);
            } else {
                OnMouseLeftClick(position, false);
            }
        } else if (event.button == PlatformMouseButton.BUTTON_RIGHT) {
            if (event.isDoubleClick) {
                OnMouseRightDoubleClick(position);
            } else {
                OnMouseRightClick(position);
            }
        }
        return false;
    }

    @Override
    public boolean mouseReleaseEvent(PlatformMouseEvent event) {
        if (event.button == PlatformMouseButton.BUTTON_LEFT) {
            OnMouseLeftUp();
        } else if (event.button == PlatformMouseButton.BUTTON_RIGHT) {
            OnMouseRightUp();
        }
        return false;
    }

    @Override
    public boolean moveEvent(PlatformMoveEvent event) {
        // Move events also fire on toggling fullscreen. The position to restore is the one from before entering
        // fullscreen, not the {0,0} that fullscreen forces the window to.
        if (isPositionable(window.windowMode())) {
            WindowPosition relative = GetWindowRelativePosition(event.pos);
            GameConfig config = Engine.engine.config;
            config.window.PositionX.setValue(relative.position().x());
            config.window.PositionY.setValue(relative.position().y());
            config.window.Display.setValue(relative.display());
        }
        return false;
    }

    @Override
    public boolean resizeEvent(PlatformResizeEvent event) {
        _deps.reinitializeRenderer();
        if (isPositionable(window.windowMode())) {
            WindowPosition relative = GetWindowRelativePosition();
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
            OnActivated();
        } else if (event.type == PlatformEventType.EVENT_WINDOW_DEACTIVATE) {
            OnDeactivated();
        }
        return false;
    }

    @Override
    public boolean closeEvent(PlatformWindowEvent event) {
        if (_closing)
            return false;
        _closing = true;

        // TODO(captainurist): That's a very convoluted way to exit the game, redo this properly once we have a unified
        //                     event loop.
        engineFlags = engineFlags.without(EngineFlag.ENGINE_APP_INACTIVE);
        component(EngineControlComponent.class).runControlRoutine(EngineController::exitGame);
        return false;
    }

    @Override
    public boolean gamepadConnectionEvent(PlatformGamepadEvent event) {
        MM_INFO("Gamepad {}, model='{}', serial='{}'",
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
    private static char PlatformKeyToChar(PlatformKey key, Flags<PlatformModifier> mods) {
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
        boolean hotkeyHandled = OnChar(key, -1);

        if (!isAutoRepeat) // Do not use autorepeat for game actions, only for text input.
            OnKey(key);

        char c = PlatformKeyToChar(key, mods);

        // Skip the char call when a button hotkey already consumed the key, both calls fall through to
        // GUI_HandleHotkey and the button message would be posted twice.
        if (c != 0 && !hotkeyHandled)
            OnChar(key, c);
    }

    private boolean OnChar(PlatformKey key, int c) {
        if (!_deps.hasKeyboardInputHandler())
            return false;

        // backspace, enter, esc (text input), controls binding
        boolean textInputHandled = _deps.processTextInput(key, c);

        // regular text input
        if (c != -1)
            textInputHandled |= _deps.processTextInput(PlatformKey.KEY_CHAR, c);

        if (!textInputHandled)
            return _deps.GUI_HandleHotkey(key); // try other hotkeys
        return false;
    }

    private void OnKey(PlatformKey key) {
        if (!_deps.hasKeyboardInputHandler() || keyboardActionMapping == null)
            return;

        if (isBound(InputAction.INPUT_ACTION_TAKE_SCREENSHOT, key)) {
            OnScreenshot();
            return;
        } else if (isBound(InputAction.INPUT_ACTION_TOGGLE_WINDOW_MODE, key)) {
            OnToggleWindowMode();
            return;
        } else if (isBound(InputAction.INPUT_ACTION_TOGGLE_MOUSE_LOOK, key)) {
            if (_deps.currentScreenType() == ScreenType.SCREEN_GAME)
                _deps.toggleMouseLook();
            return;
        }

        if (_deps.isSelectingKeyBinding()) {
            // we're setting a key binding in options
            _deps.processTextInput(key, -1);
        } else if (pArcomageGame._gameInProgress) {
            ArcomageGame.onKeyPress(key);
        } else {
            _deps.stopMovie();
            if (isBound(InputAction.INPUT_ACTION_PARTY_CREATION_DONE, key)) {
                _deps.UI_OnKeyDown(key);
            } else if (isBound(InputAction.INPUT_ACTION_ESCAPE, key)) {
                addMessage(UIMessageType.UIMSG_Escape);
            } else if (isBound(InputAction.INPUT_ACTION_OPEN_CONSOLE, key)) {
                _deps.toggleOverlays();
            } else if (isBound(InputAction.INPUT_ACTION_QUICK_SAVE, key)
                    && _deps.currentScreenType() == ScreenType.SCREEN_GAME) {
                addMessage(UIMessageType.UIMSG_QuickSave);
            } else if (isBound(InputAction.INPUT_ACTION_QUICK_LOAD, key)) {
                addMessage(UIMessageType.UIMSG_QuickLoad);
            } else if (isBound(InputAction.INPUT_ACTION_DIALOG_LEFT, key)
                    || isBound(InputAction.INPUT_ACTION_DIALOG_RIGHT, key)
                    || isBound(InputAction.INPUT_ACTION_DIALOG_UP, key)
                    || isBound(InputAction.INPUT_ACTION_DIALOG_DOWN, key)
                    || isBound(InputAction.INPUT_ACTION_DIALOG_PRESS, key)) {
                ScreenType screen = _deps.currentScreenType();
                if (screen != ScreenType.SCREEN_GAME && screen != ScreenType.SCREEN_GAMEOVER_WINDOW)
                    _deps.UI_OnKeyDown(key);
            }
        }
    }

    private static boolean isBound(InputAction action, PlatformKey key) {
        return keyboardActionMapping.isBound(action, key);
    }

    private void addMessage(UIMessageType message) {
        _deps.addMessageCurrentFrame(message, _deps.isSpeakingInHouse() ? 1 : 0, 0);
    }

    private void OnScreenshot() {
        GameConfig config = Engine.engine.config;
        config.settings.ScreenshotNumber.increment();
        String path = String.format("screenshots/screenshot_%05d.png", config.settings.ScreenshotNumber.value());
        ufs.write(path, Png.encode(_deps.makeFullScreenshot()));
    }

    private void OnToggleWindowMode() {
        PlatformWindowMode mode = switch (window.windowMode()) {
            case WINDOW_MODE_WINDOWED, WINDOW_MODE_BORDERLESS -> PlatformWindowMode.WINDOW_MODE_FULLSCREEN_BORDERLESS;
            case WINDOW_MODE_FULLSCREEN_BORDERLESS -> PlatformWindowMode.WINDOW_MODE_WINDOWED;
        };

        GameConfig config = Engine.engine.config;
        window.setWindowMode(mode);
        config.window.Mode.setValue(mode);
        if (isPositionable(mode)) {
            window.resize(new Sizei(config.window.Width.value(), config.window.Height.value()));
            window.setPosition(GetWindowConfigPosition(config).position());
        }
        _deps.reinitializeRenderer();
    }

    private void OnMouseLeftClick(Vec2i position, boolean isDoubleClick) {
        if (pArcomageGame._gameInProgress) {
            ArcomageGame.OnMouseClick(0, true);
        } else {
            _deps.stopMovie();

            position = _deps.setMousePosition(position);

            if (_deps.currentMenuId() == MenuType.MENU_CREATEPARTY)
                _deps.UI_OnKeyDown(PlatformKey.KEY_SELECT);

            if (Engine.engine != null)
                _deps.pickMouseForClick(position);

            _deps.mouseLeftClick(isDoubleClick);
        }
    }

    private void OnMouseRightClick(Vec2i position) {
        if (pArcomageGame._gameInProgress) {
            ArcomageGame.OnMouseClick(1, true);
            return;
        }

        _deps.stopMovie();
        position = _deps.setMousePosition(position);

        if (Engine.engine != null)
            _deps.pickMouseForInfo(position);

        // Decide here whether the right-press should enter "show popup" mode.
        if (_deps.currentScreenType() == ScreenType.SCREEN_VIDEO || _deps.currentMenuId() == MenuType.MENU_MAIN)
            return; // No popup mode on these screens.

        if (position.x() < 1 || position.y() < 1 || position.x() > 638 || position.y() > 478) {
            _deps.back_to_game(); // Explicit cancel via edge of screen.
            return;
        }

        // TODO(captainurist): `UI_OnMouseRightClick` is a mixed-concern dispatcher - it both draws popups and runs
        // actions (potion mixing, identify/repair, monster-id speech). It should be split into two functions: one for
        // popup rendering (called from `GUI_UpdateWindows`) and one for press-time actions (called from here). When
        // that split happens, this `tryUseItemOnPortrait` call should be folded into the actions function so all
        // "right-click mutates something" paths sit alongside each other in the press handler.
        if (_deps.tryUseItemOnPortrait(position))
            return; // Item used on character, do not enter popup mode.

        // OK, enter popup mode!
        Timer.gameTimer.setPaused(true);
        _deps.setHoldingMouseRightButton(true);
    }

    private void OnMouseLeftUp() {
        if (pArcomageGame._gameInProgress) {
            ArcomageGame.OnMouseClick(0, false);
        } else if (!_deps.isHoldingMouseRightButton()) {
            _deps.back_to_game();
        }
    }

    private void OnMouseRightUp() {
        if (pArcomageGame._gameInProgress) {
            ArcomageGame.OnMouseClick(1, false);
        } else {
            _deps.back_to_game();
        }
    }

    private void OnMouseLeftDoubleClick(Vec2i position) {
        if (pArcomageGame._gameInProgress) {
            ArcomageGame.OnMouseClick(0, true);
        } else {
            OnMouseLeftClick(position, true);
        }
    }

    private void OnMouseRightDoubleClick(Vec2i position) {
        if (pArcomageGame._gameInProgress) {
            ArcomageGame.OnMouseClick(1, true);
        } else {
            OnMouseRightClick(position);
        }
    }

    private void OnMouseMove(Vec2i position, Vec2i relative, boolean left_button, boolean right_button) {
        if (pArcomageGame._gameInProgress) {
            ArcomageGame.OnMouseMove(position);
            ArcomageGame.OnMouseClick(0, left_button);
            ArcomageGame.OnMouseClick(1, right_button);
        } else {
            _deps.setMousePosition(position);
            _deps.doMouseLook(relative);
        }
    }

    private void OnActivated() {
        if (engineFlags.has(EngineFlag.ENGINE_APP_INACTIVE)) {
            _deps.reinitializeRenderer();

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
            if (!Mm7_data.GameOverNoSound && !_deps.isMoviePlaying()) // continue an audio track
                pAudioPlayer.MusicResume();
        }
    }

    private void OnDeactivated() {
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
                pAudioPlayer.MusicPause();
            }
        }
    }
}
