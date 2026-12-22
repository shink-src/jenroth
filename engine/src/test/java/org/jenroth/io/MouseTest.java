package org.jenroth.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.Party.pParty;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.AssetsManager;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.Party;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIMessageQueue.GUIMessage;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.gui.overlay.OverlaySystem;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformWindow;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.media.RecordingRenderer;

public class MouseTest {
    private static final class CursorRenderer extends RecordingRenderer {
        final List<Vec2i> warps = new ArrayList<>();
        final List<Recti> draws = new ArrayList<>();

        @Override
        public Vec2i MapToPresent(Vec2i position) {
            warps.add(position);
            return position;
        }

        @Override
        public void DrawQuad2D(GraphicsImage texture, Recti srcRect, Recti dstRect, Color color) {
            draws.add(dstRect);
        }
    }

    private static final class FakeDeps implements MouseDeps {
        int windows = 1;
        boolean console = false;
        ScreenType screen = ScreenType.SCREEN_GAME;
        final List<UIMessageType> messages = new ArrayList<>();
        final List<Vec2i> buttonClicks = new ArrayList<>();
        boolean anyKey = false;

        @Override
        public Vec2i viewportCenter() {
            return new Vec2i(320, 200);
        }

        @Override
        public boolean viewportContains(Vec2i position) {
            return position.y() < 400;
        }

        @Override
        public int windowCount() {
            return windows;
        }

        @Override
        public boolean isOverlayOpen() {
            return console;
        }

        @Override
        public ScreenType currentScreenType() {
            return screen;
        }

        @Override
        public MenuType currentMenuId() {
            return MenuType.MENU_NONE;
        }

        @Override
        public boolean isHoldingMouseRightButton() {
            return false;
        }

        @Override
        public boolean isWaitingForAnyKey() {
            return anyKey;
        }

        @Override
        public boolean clickGameOverWindow() {
            return false;
        }

        @Override
        public void clickGuiButtons(Vec2i position, boolean isDoubleClick) {
            buttonClicks.add(position);
        }

        @Override
        public void addMessageCurrentFrame(UIMessageType message, int param, int param2) {
            messages.add(message);
        }

        @Override
        public TurnEngineStep turnStage() {
            return TurnEngineStep.TE_NONE;
        }
    }

    private final FakeDeps _deps = new FakeDeps();
    private final CursorRenderer _renderer = new CursorRenderer();
    private final NullPlatform _platform = new NullPlatform(new NullPlatformOptions());
    private PlatformWindow _window;
    private Engine _oldEngine;
    private Party _oldParty;
    private Renderer _oldRenderer;
    private AssetsManager _oldAssets;
    private PlatformWindow _oldWindow;
    private Mouse _oldMouse;
    private KeyboardInputHandler _oldHandler;
    private Mouse _mouse;

    @BeforeEach
    public void setUp() {
        _oldEngine = Engine.engine;
        _oldParty = pParty;
        _oldRenderer = Renderer.render;
        _oldAssets = AssetsManager.assets;
        _oldWindow = EngineGlobals.window;
        _oldMouse = Mouse.mouse;
        _oldHandler = KeyboardInputHandler.keyboardInputHandler;

        Engine.engine = new Engine(new GameConfig());
        Party.pParty = new Party();
        Renderer.render = _renderer;
        AssetsManager.assets = new AssetsManager() {
            @Override
            public GraphicsImage getIcon(String name) {
                return GraphicsImage.Create(10, 20);
            }
        };
        EngineGlobals.platform = _platform;
        _window = _platform.createWindow();
        EngineGlobals.window = _window;
        _mouse = new Mouse(_deps);
        Mouse.mouse = _mouse;
    }

    @AfterEach
    public void tearDown() {
        Engine.engine = _oldEngine;
        Party.pParty = _oldParty;
        Renderer.render = _oldRenderer;
        AssetsManager.assets = _oldAssets;
        EngineGlobals.window = _oldWindow;
        Mouse.mouse = _oldMouse;
        KeyboardInputHandler.keyboardInputHandler = _oldHandler;
    }

    @Test
    public void clicksReachOnlyTheTopmostWindowUnderTheCursor() {
        GUIWindow below = new GUIWindow(WindowType.WINDOW_NULL, new Vec2i(0, 0), new Sizei(640, 480));
        GUIWindow above = new GUIWindow(WindowType.WINDOW_NULL, new Vec2i(200, 200), new Sizei(100, 100));
        try {
            below.CreateButton(new Vec2i(0, 0), new Sizei(300, 300), ButtonType.BUTTON_TYPE_NORMAL, 0,
                    UIMessageType.UIMSG_Escape, 1);
            above.CreateButton(new Vec2i(10, 10), new Sizei(10, 10), ButtonType.BUTTON_TYPE_NORMAL, 0,
                    UIMessageType.UIMSG_Quit, 2);
            MouseDeps deps = new MouseDeps() {};

            deps.clickGuiButtons(new Vec2i(215, 215), true);
            assertEquals(new GUIMessage(UIMessageType.UIMSG_Quit, 2, 1),
                    Engine.engine._messageQueue.popMessage());

            deps.clickGuiButtons(new Vec2i(250, 250), false); // The window above absorbs it.
            assertFalse(Engine.engine._messageQueue.haveMessages());

            deps.clickGuiButtons(new Vec2i(50, 50), false);
            assertEquals(new GUIMessage(UIMessageType.UIMSG_Escape, 1, 0),
                    Engine.engine._messageQueue.popMessage());
        } finally {
            above.close();
            below.close();
        }
    }

    @Test
    public void overlaysSuspendAndRestoreMouseLook() {
        try (PlatformApplication application = new PlatformApplication(_platform);
                OverlaySystem overlays = new OverlaySystem(_renderer, application)) {
            Engine.engine = new Engine(new GameConfig(), overlays);
            Mouse mouse = Engine.engine.mouse;
            mouse.ToggleMouseLook();
            try {
                Engine.engine.toggleOverlays();
                assertTrue(Engine.engine.isOverlayOpen());
                assertEquals(Mouse.MouseLookState.Suspended, mouse._mouseLook);
                assertFalse(_window.isMouseRelative());

                Engine.engine.toggleOverlays();
                assertFalse(Engine.engine.isOverlayOpen());
                assertEquals(Mouse.MouseLookState.Enabled, mouse._mouseLook);
                assertTrue(_window.isMouseRelative());
            } finally {
                mouse.SetMouseLook(Mouse.MouseLookState.Disabled);
            }
        }
    }

    @Test
    public void mouseLookPinsPositionToViewportCenter() {
        _mouse.SetMouseLook(Mouse.MouseLookState.Suspended); // Suspending disabled mouse look does nothing.
        assertEquals(Mouse.MouseLookState.Disabled, _mouse._mouseLook);
        assertEquals(List.of(), _renderer.warps);

        _mouse.ToggleMouseLook();
        assertEquals(Mouse.MouseLookState.Enabled, _mouse._mouseLook);
        assertTrue(_window.isMouseRelative());
        assertTrue(Engine.engine.config.settings.MouseLookEnabled.value());
        assertEquals(List.of(new Vec2i(320, 200)), _renderer.warps);
        assertEquals(new Vec2i(320, 200), _mouse.setPosition(new Vec2i(5, 6)));

        _mouse.ToggleMouseLook();
        assertFalse(_window.isMouseRelative());
        assertFalse(Engine.engine.config.settings.MouseLookEnabled.value());
        assertEquals(new Vec2i(5, 6), _mouse.setPosition(new Vec2i(5, 6)));
    }

    @Test
    public void mouseLookTurnsTheParty() {
        Engine.engine.config.settings.MouseLookSensitivity.setValue(2.0f);
        pParty._viewYaw = 10;

        _mouse.DoMouseLook(new Vec2i(20, 20));
        assertEquals(10, pParty._viewYaw); // Disabled.

        _mouse.ToggleMouseLook();
        _mouse.DoMouseLook(new Vec2i(20, -500));
        assertEquals(2048 + 10 - 40, pParty._viewYaw);
        assertEquals(320, pParty._viewPitch);
    }

    @Test
    public void mouseLookIsSuspendedWhileAnotherWindowOrTheConsoleIsOpen() {
        _mouse.bInitialized = true;
        _mouse.ToggleMouseLook();

        _deps.windows = 2;
        _mouse.DrawCursor();
        assertEquals(Mouse.MouseLookState.Suspended, _mouse._mouseLook);

        _deps.windows = 1;
        _deps.console = true;
        _mouse.DrawCursor();
        assertEquals(Mouse.MouseLookState.Suspended, _mouse._mouseLook);

        _deps.console = false;
        _mouse.DrawCursor();
        assertEquals(Mouse.MouseLookState.Enabled, _mouse._mouseLook);
    }

    @Test
    public void arrowCursorUsesThePlatformPointer() {
        _mouse.SetCursorImage("MICON2");
        assertEquals("", _mouse.cursor_name); // Not initialized yet.

        _mouse.Initialize();
        assertTrue(_mouse._arrowCursor);
        assertEquals("MICON1", _mouse.cursor_name);
        _mouse.DrawCursor();
        assertEquals(List.of(), _renderer.draws);

        _mouse.SetCursorImage("MICON2");
        _mouse.setPosition(new Vec2i(100, 100));
        _mouse.DrawCursor();
        assertEquals(List.of(new Recti(95, 90, 10, 20)), _renderer.draws);
    }

    @Test
    public void dialogKeysMoveTheHighlightedButton() {
        KeyboardActionMapping oldMapping = KeyboardActionMapping.keyboardActionMapping;
        KeyboardActionMapping.keyboardActionMapping = new KeyboardActionMapping(Engine.engine.config);
        GUIWindow window = new GUIWindow(WindowType.WINDOW_NULL, new Vec2i(0, 0), new Sizei(640, 480));
        try {
            for (int i = 0; i < 3; i++)
                window.CreateButton(new Vec2i(0, i * 20), new Sizei(10, 10), ButtonType.BUTTON_TYPE_NORMAL, 0,
                        UIMessageType.UIMSG_Escape, i);
            window.setKeyboardControlGroup(3, false, 0, 0);

            assertTrue(Mouse.UI_OnKeyDown(PlatformKey.KEY_UP));
            assertEquals(2, window.pCurrentPosActiveItem); // Wraps around.
            assertTrue(Mouse.UI_OnKeyDown(PlatformKey.KEY_DOWN));
            assertEquals(0, window.pCurrentPosActiveItem);
            assertFalse(Engine.engine._messageQueue.haveMessages());

            _mouse.setPosition(new Vec2i(5, 25));
            assertTrue(Mouse.UI_OnKeyDown(PlatformKey.KEY_PAGEDOWN));
            assertEquals(1, window.pCurrentPosActiveItem);
            assertFalse(Mouse.UI_OnKeyDown(PlatformKey.KEY_RETURN));
            assertEquals(new GUIMessage(UIMessageType.UIMSG_Escape, 1, 0),
                    Engine.engine._messageQueue.popMessage());
        } finally {
            window.close();
            KeyboardActionMapping.keyboardActionMapping = oldMapping;
        }
    }

    @Test
    public void clicksOutsideTheViewportGoToTheGuiButtons() {
        KeyboardInputHandler.keyboardInputHandler =
                new KeyboardInputHandler(new KeyboardController(), new KeyboardActionMapping(Engine.engine.config));
        _mouse.setPosition(new Vec2i(10, 450));
        _mouse.UI_OnMouseLeftClick(false);
        assertEquals(List.of(new Vec2i(10, 450)), _deps.buttonClicks);

        _deps.anyKey = true;
        _mouse.UI_OnMouseLeftClick(false);
        assertEquals(List.of(UIMessageType.UIMSG_Escape), _deps.messages);

        _deps.screen = ScreenType.SCREEN_VIDEO;
        _mouse.UI_OnMouseLeftClick(false);
        assertEquals(List.of(UIMessageType.UIMSG_Escape), _deps.messages);
        assertEquals(1, _deps.buttonClicks.size());
    }
}
