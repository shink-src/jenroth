package org.jenroth.engine.components.control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.Mouse;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.PlatformModifier;
import org.jenroth.library.platform.PlatformMouseButton;
import org.jenroth.library.platform.PlatformMouseEvent;
import org.jenroth.library.platform.PlatformOpenGLOptions;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.library.platform.filters.PlatformEventFilter;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.media.RecordingRenderer;
import org.jenroth.utility.Flags;
import org.jenroth.utility.OeException;

@Timeout(30)
public class EngineControllerTest {
    private static class EventLog implements PlatformEventFilter {
        final List<String> log = new ArrayList<>();

        private boolean record(String type, PlatformMouseEvent event) {
            log.add(type + " " + event.button + " " + event.pos.x() + "," + event.pos.y()
                    + (event.isDoubleClick ? " double" : ""));
            return false;
        }

        @Override
        public boolean mouseMoveEvent(PlatformMouseEvent event) {
            return record("move", event);
        }

        @Override
        public boolean mousePressEvent(PlatformMouseEvent event) {
            return record("press", event);
        }

        @Override
        public boolean mouseReleaseEvent(PlatformMouseEvent event) {
            return record("release", event);
        }

        @Override
        public boolean keyPressEvent(PlatformKeyEvent event) {
            log.add("key press " + event.key);
            return false;
        }

        @Override
        public boolean keyReleaseEvent(PlatformKeyEvent event) {
            log.add("key release " + event.key);
            return false;
        }
    }

    private PlatformApplication _application;
    private EngineControlComponent _control;
    private final EventLog _events = new EventLog();
    private Renderer _savedRender;
    private Mouse _savedMouse;
    private final List<GUIWindow> _windows = new ArrayList<>();

    @BeforeEach
    public void setUp() {
        _application = new PlatformApplication(new NullPlatform(new NullPlatformOptions()));
        _application.initializeOpenGLContext(new PlatformOpenGLOptions());
        _control = _application.installComponent(new EngineControlComponent());
        _application.installComponent(_events);
        EngineGlobals.application = _application;
        _savedRender = Renderer.render;
        Renderer.render = new RecordingRenderer() {
            @Override
            public Vec2i MapToPresent(Vec2i position) {
                return position;
            }
        };
        _savedMouse = Mouse.mouse;
        Mouse.mouse = new Mouse();
    }

    @AfterEach
    public void tearDown() {
        _windows.forEach(GUIWindow::release);
        Mouse.mouse = _savedMouse;
        Renderer.render = _savedRender;
        _application.close();
        EngineGlobals.application = null;
    }

    private void run(Consumer<EngineController> routine) {
        _control.runControlRoutine(routine::accept);
        while (_control.hasControlRoutine()) {
            _application.processMessages();
            _application.openGLContext().swapBuffers();
        }
    }

    private GUIWindow createWindow(String buttonId, Vec2i position) {
        GUIWindow window = new GUIWindow(WindowType.WINDOW_GAME_MENU, new Vec2i(0, 0), new Sizei(640, 480));
        window.CreateButton(buttonId, position, new Sizei(10, 10), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_Escape, 0);
        _windows.add(window);
        return window;
    }

    @Test
    public void mouseEvents() {
        run(controller -> {
            controller.moveMouse(1, 2);
            controller.pressAndReleaseButton(PlatformMouseButton.BUTTON_RIGHT, 3, 4);
        });

        assertEquals(List.of("move BUTTON_NONE 1,2", "press BUTTON_RIGHT 3,4", "release BUTTON_RIGHT 3,4"),
                _events.log);
    }

    @Test
    public void modifiersAreHeldAroundTheClick() {
        run(controller -> controller.pressAndReleaseButton(PlatformMouseButton.BUTTON_LEFT,
                Flags.of(PlatformModifier.MOD_SHIFT)));

        assertEquals(List.of("key press KEY_SHIFT", "press BUTTON_LEFT 0,0", "release BUTTON_LEFT 0,0",
                "key release KEY_SHIFT"), _events.log);
    }

    @Test
    public void guiButtonsAreClickedInTheirCenter() {
        createWindow("ControllerTest_Button", new Vec2i(20, 40));
        run(controller -> {
            controller.hoverGuiButton("ControllerTest_Button");
            controller.doubleClickGuiButton("ControllerTest_Button");
        });

        assertEquals(List.of("move BUTTON_NONE 25,45", "press BUTTON_LEFT 25,45", "release BUTTON_LEFT 25,45",
                "press BUTTON_LEFT 25,45 double", "release BUTTON_LEFT 25,45"), _events.log);
    }

    @Test
    public void unreachableGuiButtonsAreRejected() {
        createWindow("ControllerTest_Covered", new Vec2i(20, 40));
        createWindow("ControllerTest_Cover", new Vec2i(20, 40));

        run(controller -> {
            assertThrows(OeException.class, () -> controller.pressGuiButton("ControllerTest_Covered"));
            assertThrows(OeException.class, () -> controller.pressGuiButton("ControllerTest_Missing"));
        });

        assertEquals(List.of(), _events.log);
    }
}
