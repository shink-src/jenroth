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
        public boolean guiHandleHotkey(PlatformKey key) {
            return false;
        }

        @Override
        public void backToGame() {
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

    private final FakeDeps deps = new FakeDeps();
    private final MemoryFileSystem ufs = new MemoryFileSystem("ufs");
    private PlatformApplication application;
    private GameWindowHandler handler;
    private GameConfig config;

    @BeforeEach
    public void setUp() {
        NullPlatformOptions options = new NullPlatformOptions();
        options.displayGeometries = new ArrayList<>(
                List.of(new Recti(0, 0, 1920, 1080), new Recti(1920, 100, 1280, 720)));
        NullPlatform platform = new NullPlatform(options);
        application = new PlatformApplication(platform);
        application.installComponent(new EngineControlComponent());
        handler = application.installComponent(new GameWindowHandler(deps));

        Engine.engine = new Engine(new GameConfig());
        config = Engine.engine.config;
        KeyboardActionMapping.keyboardActionMapping = new KeyboardActionMapping(config);
        EngineGlobals.platform = platform;
        EngineGlobals.window = application.window();
        EngineFileSystem.ufs = ufs;
        Timer.gameTimer = new Timer();
        AudioPlayer.pAudioPlayer = new AudioPlayer();
    }

    @AfterEach
    public void tearDown() {
        application.close();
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
        config.window.Display.setValue(1);
        config.window.PositionX.setValue(100);
        config.window.PositionY.setValue(50);
        config.window.Width.setValue(800);
        config.window.Height.setValue(600);

        assertEquals(new Vec2i(2020, 150), handler.getWindowConfigPosition(config).position());

        config.window.PositionX.setValue(5000); // Off the display, so the window is centered.
        assertEquals(new Vec2i(2160, 160), handler.getWindowConfigPosition(config).position());

        config.window.Mode.setValue(PlatformWindowMode.WINDOW_MODE_FULLSCREEN_BORDERLESS);
        assertEquals(new Vec2i(1920, 100), handler.getWindowConfigPosition(config).position());

        config.window.Display.setValue(7);
        assertEquals(new Vec2i(0, 0), handler.getWindowConfigPosition(config).position());
    }

    @Test
    public void windowRoundTripsThroughConfig() {
        config.window.Display.setValue(1);
        config.window.PositionX.setValue(100);
        config.window.PositionY.setValue(50);
        config.window.Width.setValue(800);
        config.window.Height.setValue(600);
        handler.updateWindowFromConfig(config);

        assertEquals(new Vec2i(2020, 150), application.window().position());
        assertEquals(new Sizei(800, 600), application.window().size());

        config.window.Display.setValue(0);
        config.window.PositionX.setValue(0);
        config.window.Width.setValue(1);
        handler.updateConfigFromWindow(config);

        assertEquals(1, config.window.Display.value());
        assertEquals(100, config.window.PositionX.value());
        assertEquals(50, config.window.PositionY.value());
        assertEquals(800, config.window.Width.value());
    }

    @Test
    public void toggleWindowModeKeyCyclesModes() {
        PlatformKey key = keyboardActionMapping.keyFor(InputAction.INPUT_ACTION_TOGGLE_WINDOW_MODE);
        assertEquals(PlatformKey.KEY_F11, key);

        press(key, Flags.none(), false);
        assertEquals(PlatformWindowMode.WINDOW_MODE_FULLSCREEN_BORDERLESS, application.window().windowMode());
        assertEquals(PlatformWindowMode.WINDOW_MODE_FULLSCREEN_BORDERLESS, config.window.Mode.value());
        assertEquals(1280, config.window.Width.value());
        assertEquals(960, config.window.Height.value());

        press(key, Flags.none(), false);
        assertEquals(PlatformWindowMode.WINDOW_MODE_WINDOWED, application.window().windowMode());
        assertEquals(PlatformWindowMode.WINDOW_MODE_WINDOWED, config.window.Mode.value());
        assertEquals(new Sizei(1280, 960), application.window().size());

        application.window().setWindowMode(PlatformWindowMode.WINDOW_MODE_BORDERLESS);
        press(key, Flags.none(), false);
        assertEquals(PlatformWindowMode.WINDOW_MODE_FULLSCREEN_BORDERLESS, application.window().windowMode());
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
                "text KEY_NUMPAD_3 -"), deps.calls);
    }

    @Test
    public void gameKeysPostMessages() {
        press(keyboardActionMapping.keyFor(InputAction.INPUT_ACTION_ESCAPE), Flags.none(), false);
        press(keyboardActionMapping.keyFor(InputAction.INPUT_ACTION_QUICK_SAVE), Flags.none(), false);
        deps.screen = ScreenType.SCREEN_VIDEO;
        press(keyboardActionMapping.keyFor(InputAction.INPUT_ACTION_QUICK_SAVE), Flags.none(), false);
        press(keyboardActionMapping.keyFor(InputAction.INPUT_ACTION_ESCAPE), Flags.none(), true);

        deps.calls.removeIf(call -> call.startsWith("text "));
        assertEquals(List.of(UIMessageType.UIMSG_Escape + " 1", UIMessageType.UIMSG_QuickSave + " 1"), deps.calls);
    }

    @Test
    public void screenshotKeyWritesNumberedPng() {
        press(keyboardActionMapping.keyFor(InputAction.INPUT_ACTION_TAKE_SCREENSHOT), Flags.none(), false);

        assertEquals(1, config.settings.ScreenshotNumber.value());
        assertTrue(ufs.exists("screenshots/screenshot_00001.png"));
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
        deps.menu = MenuType.MENU_CREATEPARTY;

        mouse(PlatformEventType.EVENT_MOUSE_BUTTON_PRESS, PlatformMouseButton.BUTTON_RIGHT, new Vec2i(0, 100));
        assertEquals(List.of("back"), deps.calls);
        assertFalse(Timer.gameTimer.isPaused());

        mouse(PlatformEventType.EVENT_MOUSE_BUTTON_PRESS, PlatformMouseButton.BUTTON_RIGHT, new Vec2i(100, 100));
        assertTrue(Timer.gameTimer.isPaused());
        assertTrue(deps.holdingRightButton);

        mouse(PlatformEventType.EVENT_MOUSE_BUTTON_RELEASE, PlatformMouseButton.BUTTON_LEFT, new Vec2i(100, 100));
        assertEquals(List.of("back"), deps.calls); // Releasing the left button keeps the popup open.
    }

    @Test
    public void closeRequestQueuesExitOnce() {
        EngineControlComponent control = application.component(EngineControlComponent.class);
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

        assertEquals(List.of("text KEY_GAMEPAD_LEFTSTICK_LEFT -"), deps.calls);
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
        handler.event(event);
    }
}
