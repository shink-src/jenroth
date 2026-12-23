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
        public Vec2i mapToPresent(Vec2i position) {
            warps.add(position);
            return position;
        }

        @Override
        public void drawQuad2D(GraphicsImage texture, Recti srcRect, Recti dstRect, Color color) {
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

    private final FakeDeps deps = new FakeDeps();
    private final CursorRenderer renderer = new CursorRenderer();
    private final NullPlatform platform = new NullPlatform(new NullPlatformOptions());
    private PlatformWindow window;
    private Engine oldEngine;
    private Party oldParty;
    private Renderer oldRenderer;
    private AssetsManager oldAssets;
    private PlatformWindow oldWindow;
    private Mouse oldMouse;
    private KeyboardInputHandler oldHandler;
    private Mouse mouse;

    @BeforeEach
    public void setUp() {
        oldEngine = Engine.engine;
        oldParty = pParty;
        oldRenderer = Renderer.render;
        oldAssets = AssetsManager.assets;
        oldWindow = EngineGlobals.window;
        oldMouse = Mouse.mouse;
        oldHandler = KeyboardInputHandler.keyboardInputHandler;

        Engine.engine = new Engine(new GameConfig());
        Party.pParty = new Party();
        Renderer.render = renderer;
        AssetsManager.assets = new AssetsManager() {
            @Override
            public GraphicsImage getIcon(String name) {
                return GraphicsImage.create(10, 20);
            }
        };
        EngineGlobals.platform = platform;
        window = platform.createWindow();
        EngineGlobals.window = window;
        mouse = new Mouse(deps);
        Mouse.mouse = mouse;
    }

    @AfterEach
    public void tearDown() {
        Engine.engine = oldEngine;
        Party.pParty = oldParty;
        Renderer.render = oldRenderer;
        AssetsManager.assets = oldAssets;
        EngineGlobals.window = oldWindow;
        Mouse.mouse = oldMouse;
        KeyboardInputHandler.keyboardInputHandler = oldHandler;
    }

    @Test
    public void clicksReachOnlyTheTopmostWindowUnderTheCursor() {
        GUIWindow below = new GUIWindow(WindowType.WINDOW_NULL, new Vec2i(0, 0), new Sizei(640, 480));
        GUIWindow above = new GUIWindow(WindowType.WINDOW_NULL, new Vec2i(200, 200), new Sizei(100, 100));
        try {
            below.createButton(new Vec2i(0, 0), new Sizei(300, 300), ButtonType.BUTTON_TYPE_NORMAL, 0,
                    UIMessageType.UIMSG_Escape, 1);
            above.createButton(new Vec2i(10, 10), new Sizei(10, 10), ButtonType.BUTTON_TYPE_NORMAL, 0,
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
        try (PlatformApplication application = new PlatformApplication(platform);
                OverlaySystem overlays = new OverlaySystem(renderer, application)) {
            Engine.engine = new Engine(new GameConfig(), overlays);
            Mouse mouse = Engine.engine.mouse;
            mouse.toggleMouseLook();
            try {
                Engine.engine.toggleOverlays();
                assertTrue(Engine.engine.isOverlayOpen());
                assertEquals(Mouse.MouseLookState.Suspended, mouse._mouseLook);
                assertFalse(window.isMouseRelative());

                Engine.engine.toggleOverlays();
                assertFalse(Engine.engine.isOverlayOpen());
                assertEquals(Mouse.MouseLookState.Enabled, mouse._mouseLook);
                assertTrue(window.isMouseRelative());
            } finally {
                mouse.setMouseLook(Mouse.MouseLookState.Disabled);
            }
        }
    }

    @Test
    public void mouseLookPinsPositionToViewportCenter() {
        mouse.setMouseLook(Mouse.MouseLookState.Suspended); // Suspending disabled mouse look does nothing.
        assertEquals(Mouse.MouseLookState.Disabled, mouse._mouseLook);
        assertEquals(List.of(), renderer.warps);

        mouse.toggleMouseLook();
        assertEquals(Mouse.MouseLookState.Enabled, mouse._mouseLook);
        assertTrue(window.isMouseRelative());
        assertTrue(Engine.engine.config.settings.MouseLookEnabled.value());
        assertEquals(List.of(new Vec2i(320, 200)), renderer.warps);
        assertEquals(new Vec2i(320, 200), mouse.setPosition(new Vec2i(5, 6)));

        mouse.toggleMouseLook();
        assertFalse(window.isMouseRelative());
        assertFalse(Engine.engine.config.settings.MouseLookEnabled.value());
        assertEquals(new Vec2i(5, 6), mouse.setPosition(new Vec2i(5, 6)));
    }

    @Test
    public void mouseLookTurnsTheParty() {
        Engine.engine.config.settings.MouseLookSensitivity.setValue(2.0f);
        pParty._viewYaw = 10;

        mouse.doMouseLook(new Vec2i(20, 20));
        assertEquals(10, pParty._viewYaw); // Disabled.

        mouse.toggleMouseLook();
        mouse.doMouseLook(new Vec2i(20, -500));
        assertEquals(2048 + 10 - 40, pParty._viewYaw);
        assertEquals(320, pParty._viewPitch);
    }

    @Test
    public void mouseLookIsSuspendedWhileAnotherWindowOrTheConsoleIsOpen() {
        mouse.bInitialized = true;
        mouse.toggleMouseLook();

        deps.windows = 2;
        mouse.drawCursor();
        assertEquals(Mouse.MouseLookState.Suspended, mouse._mouseLook);

        deps.windows = 1;
        deps.console = true;
        mouse.drawCursor();
        assertEquals(Mouse.MouseLookState.Suspended, mouse._mouseLook);

        deps.console = false;
        mouse.drawCursor();
        assertEquals(Mouse.MouseLookState.Enabled, mouse._mouseLook);
    }

    @Test
    public void arrowCursorUsesThePlatformPointer() {
        mouse.setCursorImage("MICON2");
        assertEquals("", mouse.cursor_name); // Not initialized yet.

        mouse.initialize();
        assertTrue(mouse._arrowCursor);
        assertEquals("MICON1", mouse.cursor_name);
        mouse.drawCursor();
        assertEquals(List.of(), renderer.draws);

        mouse.setCursorImage("MICON2");
        mouse.setPosition(new Vec2i(100, 100));
        mouse.drawCursor();
        assertEquals(List.of(new Recti(95, 90, 10, 20)), renderer.draws);
    }

    @Test
    public void dialogKeysMoveTheHighlightedButton() {
        KeyboardActionMapping oldMapping = KeyboardActionMapping.keyboardActionMapping;
        KeyboardActionMapping.keyboardActionMapping = new KeyboardActionMapping(Engine.engine.config);
        GUIWindow window = new GUIWindow(WindowType.WINDOW_NULL, new Vec2i(0, 0), new Sizei(640, 480));
        try {
            for (int i = 0; i < 3; i++)
                window.createButton(new Vec2i(0, i * 20), new Sizei(10, 10), ButtonType.BUTTON_TYPE_NORMAL, 0,
                        UIMessageType.UIMSG_Escape, i);
            window.setKeyboardControlGroup(3, false, 0, 0);

            assertTrue(Mouse.uiOnKeyDown(PlatformKey.KEY_UP));
            assertEquals(2, window.pCurrentPosActiveItem); // Wraps around.
            assertTrue(Mouse.uiOnKeyDown(PlatformKey.KEY_DOWN));
            assertEquals(0, window.pCurrentPosActiveItem);
            assertFalse(Engine.engine._messageQueue.haveMessages());

            mouse.setPosition(new Vec2i(5, 25));
            assertTrue(Mouse.uiOnKeyDown(PlatformKey.KEY_PAGEDOWN));
            assertEquals(1, window.pCurrentPosActiveItem);
            assertFalse(Mouse.uiOnKeyDown(PlatformKey.KEY_RETURN));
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
        mouse.setPosition(new Vec2i(10, 450));
        mouse.uiOnMouseLeftClick(false);
        assertEquals(List.of(new Vec2i(10, 450)), deps.buttonClicks);

        deps.anyKey = true;
        mouse.uiOnMouseLeftClick(false);
        assertEquals(List.of(UIMessageType.UIMSG_Escape), deps.messages);

        deps.screen = ScreenType.SCREEN_VIDEO;
        mouse.uiOnMouseLeftClick(false);
        assertEquals(List.of(UIMessageType.UIMSG_Escape), deps.messages);
        assertEquals(1, deps.buttonClicks.size());
    }
}
