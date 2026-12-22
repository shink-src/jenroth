package org.jenroth.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.io.KeyboardActionMapping.keyboardActionMapping;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineFlag;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.Timer;
import org.jenroth.engine.components.control.EngineControlComponent;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.io.InputAction;
import org.jenroth.io.KeyboardActionMapping;
import org.jenroth.library.color.Color;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.platform.PlatformEvent;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformGamepadAxisEvent;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.PlatformModifier;
import org.jenroth.library.platform.PlatformMouseButton;
import org.jenroth.library.platform.PlatformMouseEvent;
import org.jenroth.library.platform.PlatformWindowEvent;
import org.jenroth.library.platform.PlatformWindowMode;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.media.audio.AudioPlayer;
import org.jenroth.utility.Flags;

@Timeout(30)
public class GameWindowHandlerTest {
    private static class FakeDeps implements GameWindowHandlerDeps {
        final List<String> calls = new ArrayList<>();
        ScreenType screen = ScreenType.SCREEN_GAME;
        MenuType menu = MenuType.MENU_MAIN;
        boolean holdingRightButton = false;

        @Override
        public Vec2i mapToRender(Vec2i position) {
            return position;
        }

        @Override
        public void reinitializeRenderer() {
            calls.add("reinitialize");
        }

        @Override
        public RgbaImage makeFullScreenshot() {
            return RgbaImage.solid(new Color(1, 2, 3), 2, 2);
        }

        @Override
        public boolean isMoviePlaying() {
            return false;
        }

        @Override
        public void stopMovie() {}

        @Override
        public MenuType currentMenuId() {
            return menu;
        }

        @Override
        public ScreenType currentScreenType() {
            return screen;
        }

        @Override
        public boolean isSpeakingInHouse() {
            return true;
        }

        @Override
        public void addMessageCurrentFrame(UIMessageType message, int param, int param2) {
            calls.add(message + " " + param);
        }

        @Override
        public boolean isSelectingKeyBinding() {
            return false;
        }

        @Override
        public boolean hasKeyboardInputHandler() {
            return true;
        }

        @Override
        public boolean processTextInput(PlatformKey key, int c) {
            calls.add("text " + key + " " + (c == -1 ? "-" : String.valueOf((char) c)));
            return false;
        }

        @Override
        public boolean GUI_HandleHotkey(PlatformKey key) {
            return false;
        }

        @Override
        public void back_to_game() {
            calls.add("back");
        }

        @Override
        public boolean isHoldingMouseRightButton() {
            return holdingRightButton;
        }

        @Override
        public void setHoldingMouseRightButton(boolean holding) {
            holdingRightButton = holding;
        }

        @Override
        public boolean tryUseItemOnPortrait(Vec2i position) {
            return false;
        }

        @Override
        public Vec2i setMousePosition(Vec2i position) {
            return position;
        }

        @Override
        public void pickMouseForInfo(Vec2i position) {}
    }

    private final FakeDeps _deps = new FakeDeps();
    private final MemoryFileSystem _ufs = new MemoryFileSystem("ufs");
    private PlatformApplication _application;
    private GameWindowHandler _handler;
    private GameConfig _config;

    @BeforeEach
    public void setUp() {
        NullPlatformOptions options = new NullPlatformOptions();
        options.displayGeometries = new ArrayList<>(
                List.of(new Recti(0, 0, 1920, 1080), new Recti(1920, 100, 1280, 720)));
        NullPlatform platform = new NullPlatform(options);
        _application = new PlatformApplication(platform);
        _application.installComponent(new EngineControlComponent());
        _handler = _application.installComponent(new GameWindowHandler(_deps));

        Engine.engine = new Engine(new GameConfig());
        _config = Engine.engine.config;
        KeyboardActionMapping.keyboardActionMapping = new KeyboardActionMapping(_config);
        EngineGlobals.platform = platform;
        EngineGlobals.window = _application.window();
        EngineFileSystem.ufs = _ufs;
        Timer.gameTimer = new Timer();
        AudioPlayer.pAudioPlayer = new AudioPlayer();
    }

    @AfterEach
    public void tearDown() {
        _application.close();
        Timer.animTimer.setPaused(false);
        Engine.engine = null;
        KeyboardActionMapping.keyboardActionMapping = null;
        EngineGlobals.platform = null;
        EngineGlobals.window = null;
        EngineGlobals.engineFlags = Flags.none();
        EngineFileSystem.ufs = null;
        Timer.gameTimer = null;
        AudioPlayer.pAudioPlayer = null;
    }

    @Test
    public void configPositionIsRelativeToConfigDisplay() {
        _config.window.Display.setValue(1);
        _config.window.PositionX.setValue(100);
        _config.window.PositionY.setValue(50);
        _config.window.Width.setValue(800);
        _config.window.Height.setValue(600);

        assertEquals(new Vec2i(2020, 150), _handler.GetWindowConfigPosition(_config).position());

        _config.window.PositionX.setValue(5000); // Off the display, so the window is centered.
        assertEquals(new Vec2i(2160, 160), _handler.GetWindowConfigPosition(_config).position());

        _config.window.Mode.setValue(PlatformWindowMode.WINDOW_MODE_FULLSCREEN_BORDERLESS);
        assertEquals(new Vec2i(1920, 100), _handler.GetWindowConfigPosition(_config).position());

        _config.window.Display.setValue(7);
        assertEquals(new Vec2i(0, 0), _handler.GetWindowConfigPosition(_config).position());
    }

    @Test
    public void windowRoundTripsThroughConfig() {
        _config.window.Display.setValue(1);
        _config.window.PositionX.setValue(100);
        _config.window.PositionY.setValue(50);
        _config.window.Width.setValue(800);
        _config.window.Height.setValue(600);
        _handler.UpdateWindowFromConfig(_config);

        assertEquals(new Vec2i(2020, 150), _application.window().position());
        assertEquals(new Sizei(800, 600), _application.window().size());

        _config.window.Display.setValue(0);
        _config.window.PositionX.setValue(0);
        _config.window.Width.setValue(1);
        _handler.UpdateConfigFromWindow(_config);

        assertEquals(1, _config.window.Display.value());
        assertEquals(100, _config.window.PositionX.value());
        assertEquals(50, _config.window.PositionY.value());
        assertEquals(800, _config.window.Width.value());
    }

    @Test
    public void toggleWindowModeKeyCyclesModes() {
        PlatformKey key = keyboardActionMapping.keyFor(InputAction.INPUT_ACTION_TOGGLE_WINDOW_MODE);
        assertEquals(PlatformKey.KEY_F11, key);

        press(key, Flags.none(), false);
        assertEquals(PlatformWindowMode.WINDOW_MODE_FULLSCREEN_BORDERLESS, _application.window().windowMode());
        assertEquals(PlatformWindowMode.WINDOW_MODE_FULLSCREEN_BORDERLESS, _config.window.Mode.value());
        assertEquals(1280, _config.window.Width.value());
        assertEquals(960, _config.window.Height.value());

        press(key, Flags.none(), false);
        assertEquals(PlatformWindowMode.WINDOW_MODE_WINDOWED, _application.window().windowMode());
        assertEquals(PlatformWindowMode.WINDOW_MODE_WINDOWED, _config.window.Mode.value());
        assertEquals(new Sizei(1280, 960), _application.window().size());

        _application.window().setWindowMode(PlatformWindowMode.WINDOW_MODE_BORDERLESS);
        press(key, Flags.none(), false);
        assertEquals(PlatformWindowMode.WINDOW_MODE_FULLSCREEN_BORDERLESS, _application.window().windowMode());
    }

    @Test
    public void keysTypeCharacters() {
        press(PlatformKey.KEY_A, Flags.of(PlatformModifier.MOD_SHIFT), false);
        press(PlatformKey.KEY_DIGIT_7, Flags.none(), true);
        press(PlatformKey.KEY_NUMPAD_3, Flags.of(PlatformModifier.MOD_NUM), true);
        press(PlatformKey.KEY_NUMPAD_3, Flags.none(), true);

        assertEquals(List.of(
                "text KEY_A -", "text KEY_A A", "text KEY_CHAR A",
                "text KEY_DIGIT_7 -", "text KEY_DIGIT_7 7", "text KEY_CHAR 7",
                "text KEY_NUMPAD_3 -", "text KEY_NUMPAD_3 3", "text KEY_CHAR 3",
                "text KEY_NUMPAD_3 -"), _deps.calls);
    }

    @Test
    public void gameKeysPostMessages() {
        press(keyboardActionMapping.keyFor(InputAction.INPUT_ACTION_ESCAPE), Flags.none(), false);
        press(keyboardActionMapping.keyFor(InputAction.INPUT_ACTION_QUICK_SAVE), Flags.none(), false);
        _deps.screen = ScreenType.SCREEN_VIDEO;
        press(keyboardActionMapping.keyFor(InputAction.INPUT_ACTION_QUICK_SAVE), Flags.none(), false);
        press(keyboardActionMapping.keyFor(InputAction.INPUT_ACTION_ESCAPE), Flags.none(), true);

        _deps.calls.removeIf(call -> call.startsWith("text "));
        assertEquals(List.of(UIMessageType.UIMSG_Escape + " 1", UIMessageType.UIMSG_QuickSave + " 1"), _deps.calls);
    }

    @Test
    public void screenshotKeyWritesNumberedPng() {
        press(keyboardActionMapping.keyFor(InputAction.INPUT_ACTION_TAKE_SCREENSHOT), Flags.none(), false);

        assertEquals(1, _config.settings.ScreenshotNumber.value());
        assertTrue(_ufs.exists("screenshots/screenshot_00001.png"));
    }

    @Test
    public void deactivationPausesAndActivationResumes() {
        Timer.animTimer.setPaused(true);

        send(new PlatformWindowEvent(), PlatformEventType.EVENT_WINDOW_DEACTIVATE);
        assertTrue(Timer.gameTimer.isPaused());
        assertTrue(EngineGlobals.engineFlags.has(EngineFlag.ENGINE_APP_INACTIVE));

        send(new PlatformWindowEvent(), PlatformEventType.EVENT_WINDOW_ACTIVATE);
        assertFalse(Timer.gameTimer.isPaused());
        assertTrue(Timer.animTimer.isPaused()); // Was paused before deactivation.
        assertFalse(EngineGlobals.engineFlags.has(EngineFlag.ENGINE_APP_INACTIVE));
    }

    @Test
    public void rightClickEntersPopupModeAwayFromEdges() {
        _deps.menu = MenuType.MENU_CREATEPARTY;

        mouse(PlatformEventType.EVENT_MOUSE_BUTTON_PRESS, PlatformMouseButton.BUTTON_RIGHT, new Vec2i(0, 100));
        assertEquals(List.of("back"), _deps.calls);
        assertFalse(Timer.gameTimer.isPaused());

        mouse(PlatformEventType.EVENT_MOUSE_BUTTON_PRESS, PlatformMouseButton.BUTTON_RIGHT, new Vec2i(100, 100));
        assertTrue(Timer.gameTimer.isPaused());
        assertTrue(_deps.holdingRightButton);

        mouse(PlatformEventType.EVENT_MOUSE_BUTTON_RELEASE, PlatformMouseButton.BUTTON_LEFT, new Vec2i(100, 100));
        assertEquals(List.of("back"), _deps.calls); // Releasing the left button keeps the popup open.
    }

    @Test
    public void closeRequestQueuesExitOnce() {
        EngineControlComponent control = _application.component(EngineControlComponent.class);
        EngineGlobals.engineFlags = Flags.of(EngineFlag.ENGINE_APP_INACTIVE);

        send(new PlatformWindowEvent(), PlatformEventType.EVENT_WINDOW_CLOSE_REQUEST);
        assertTrue(control.hasControlRoutine());
        assertFalse(EngineGlobals.engineFlags.has(EngineFlag.ENGINE_APP_INACTIVE));

        EngineGlobals.engineFlags = Flags.of(EngineFlag.ENGINE_APP_INACTIVE);
        send(new PlatformWindowEvent(), PlatformEventType.EVENT_WINDOW_CLOSE_REQUEST);
        assertTrue(EngineGlobals.engineFlags.has(EngineFlag.ENGINE_APP_INACTIVE));
    }

    @Test
    public void gamepadStickPressesDirectionKeys() {
        for (float value : new float[] {-0.8f, 0.3f}) {
            PlatformGamepadAxisEvent event = new PlatformGamepadAxisEvent();
            event.axis = PlatformKey.KEY_GAMEPAD_LEFTSTICK_RIGHT;
            event.value = value;
            send(event, PlatformEventType.EVENT_GAMEPAD_AXIS);
        }

        assertEquals(List.of("text KEY_GAMEPAD_LEFTSTICK_LEFT -"), _deps.calls);
    }

    private void press(PlatformKey key, Flags<PlatformModifier> mods, boolean isAutoRepeat) {
        PlatformKeyEvent event = new PlatformKeyEvent();
        event.key = key;
        event.mods = mods;
        event.isAutoRepeat = isAutoRepeat;
        send(event, PlatformEventType.EVENT_KEY_PRESS);
    }

    private void mouse(PlatformEventType type, PlatformMouseButton button, Vec2i position) {
        PlatformMouseEvent event = new PlatformMouseEvent();
        event.button = button;
        event.buttons = Flags.none();
        event.pos = position;
        send(event, type);
    }

    private void send(PlatformEvent event, PlatformEventType type) {
        event.type = type;
        _handler.event(event);
    }
}
