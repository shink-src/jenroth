package org.jenroth.platform.sdl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.lwjgl.sdl.SDLEvents.*;
import static org.lwjgl.sdl.SDLHints.*;
import static org.lwjgl.sdl.SDLJoystick.*;
import static org.lwjgl.sdl.SDLKeycode.*;
import static org.lwjgl.sdl.SDLMouse.*;
import static org.lwjgl.sdl.SDLVideo.SDL_GetWindowID;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.sdl.SDL_Event;
import org.lwjgl.sdl.SDL_VirtualJoystickDesc;
import org.lwjgl.system.MemoryUtil;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.platform.PlatformEvent;
import org.jenroth.library.platform.PlatformEventHandler;
import org.jenroth.library.platform.PlatformEventLoop;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformGamepad;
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
import org.jenroth.library.platform.PlatformTextInputEvent;
import org.jenroth.library.platform.PlatformWheelEvent;
import org.jenroth.library.platform.PlatformWindow;
import org.jenroth.library.platform.PlatformWindowEvent;
import org.jenroth.utility.Flags;

public class SdlEventLoopTest {
    private static class Recorder extends PlatformEventHandler {
        final List<PlatformEvent> events = new ArrayList<>();

        @Override
        public void event(PlatformEvent event) {
            if (event.type != PlatformEventType.EVENT_NATIVE)
                events.add(event);
        }

        List<PlatformEventType> types() {
            return events.stream().map(event -> event.type).toList();
        }

        @SuppressWarnings("unchecked")
        <T extends PlatformEvent> List<T> all(Class<T> type) {
            return (List<T>) events.stream().filter(type::isInstance).toList();
        }

        List<PlatformGamepadEvent> gamepadConnections() {
            return all(PlatformGamepadEvent.class).stream()
                    .filter(event -> event.type == PlatformEventType.EVENT_GAMEPAD_CONNECTED
                            || event.type == PlatformEventType.EVENT_GAMEPAD_DISCONNECTED)
                    .toList();
        }
    }

    private SdlPlatform platform;
    private PlatformWindow window;
    private PlatformEventLoop eventLoop;
    private int windowId;

    @BeforeEach
    void setUp() {
        platform = new SdlPlatform();
        window = platform.createWindow();
        assumeTrue(window != null, "SDL can't create a window here");
        eventLoop = platform.createEventLoop();
        windowId = SDL_GetWindowID(window.nativeHandle());

        eventLoop.processMessages(new PlatformEventHandler()); // Drop the events from window creation.
    }

    @AfterEach
    void tearDown() {
        if (eventLoop != null)
            eventLoop.close();
        if (window != null)
            window.close();
        platform.close();
    }

    private static void push(int type, Consumer<SDL_Event> init) {
        try (SDL_Event event = SDL_Event.calloc()) {
            event.type(type);
            init.accept(event);
            assertTrue(SDL_PushEvent(event));
        }
    }

    private void pushKey(int type, int key, int mods, boolean repeat) {
        push(type, event -> event.key().windowID(windowId).key(key).mod((short) mods).repeat(repeat));
    }

    private void pushButton(int type, int button, int clicks) {
        push(type, event -> event.button().windowID(windowId).button((byte) button).clicks((byte) clicks)
                .x(10.75f).y(20.25f));
    }

    private void pushWindowEvent(int type, int data1, int data2) {
        push(type, event -> event.window().windowID(windowId).data1(data1).data2(data2));
    }

    private Recorder process() {
        Recorder result = new Recorder();
        eventLoop.processMessages(result);
        return result;
    }

    @Test
    void keys() {
        pushKey(SDL_EVENT_KEY_DOWN, SDLK_A, SDL_KMOD_CAPS, true);
        pushKey(SDL_EVENT_KEY_UP, SDLK_KP_ENTER, SDL_KMOD_CAPS | SDL_KMOD_LSHIFT | SDL_KMOD_RCTRL, false);
        pushKey(SDL_EVENT_KEY_DOWN, SDLK_MENU, 0, false); // Not a platform key.
        push(SDL_EVENT_KEY_DOWN, event -> event.key().windowID(0).key(SDLK_B));

        List<PlatformKeyEvent> events = process().all(PlatformKeyEvent.class);

        assertEquals(2, events.size());
        assertEquals(PlatformEventType.EVENT_KEY_PRESS, events.get(0).type);
        assertEquals(PlatformKey.KEY_A, events.get(0).key);
        assertEquals(Flags.of(PlatformModifier.MOD_SHIFT), events.get(0).mods); // Caps lock acts as shift.
        assertTrue(events.get(0).isAutoRepeat);
        assertEquals(window, events.get(0).window);
        assertEquals(PlatformEventType.EVENT_KEY_RELEASE, events.get(1).type);
        assertEquals(PlatformKey.KEY_RETURN, events.get(1).key);
        assertEquals(Flags.of(PlatformModifier.MOD_CTRL), events.get(1).mods); // Shift cancels caps lock.
    }

    @Test
    void mouse() {
        push(SDL_EVENT_MOUSE_MOTION, event -> event.motion().windowID(windowId).state(SDL_BUTTON_RMASK)
                .x(5.9f).y(6.9f).xrel(-1.5f).yrel(2.5f));
        pushButton(SDL_EVENT_MOUSE_BUTTON_DOWN, SDL_BUTTON_LEFT, 1);
        pushButton(SDL_EVENT_MOUSE_BUTTON_DOWN, SDL_BUTTON_LEFT, 2);
        pushButton(SDL_EVENT_MOUSE_BUTTON_UP, SDL_BUTTON_LEFT, 2);
        pushButton(SDL_EVENT_MOUSE_BUTTON_DOWN, SDL_BUTTON_X1, 1); // Not a platform button.
        push(SDL_EVENT_MOUSE_WHEEL, event -> event.wheel().windowID(windowId).x(1.0f).y(-2.0f));

        Recorder recorder = process();
        List<PlatformMouseEvent> events = recorder.all(PlatformMouseEvent.class);

        assertEquals(4, events.size());
        assertEquals(PlatformEventType.EVENT_MOUSE_MOVE, events.get(0).type);
        assertEquals(new Vec2i(5, 6), events.get(0).pos);
        assertEquals(new Vec2i(-1, 2), events.get(0).rel);
        assertEquals(Flags.of(PlatformMouseButton.BUTTON_RIGHT), events.get(0).buttons);
        assertEquals(PlatformEventType.EVENT_MOUSE_BUTTON_PRESS, events.get(1).type);
        assertEquals(PlatformMouseButton.BUTTON_LEFT, events.get(1).button);
        assertEquals(new Vec2i(10, 20), events.get(1).pos);
        assertEquals(false, events.get(1).isDoubleClick);
        assertEquals(true, events.get(2).isDoubleClick);
        assertEquals(PlatformEventType.EVENT_MOUSE_BUTTON_RELEASE, events.get(3).type);
        assertEquals(false, events.get(3).isDoubleClick);

        List<PlatformWheelEvent> wheel = recorder.all(PlatformWheelEvent.class);
        assertEquals(1, wheel.size());
        assertEquals(new Vec2i(1, -2), wheel.get(0).angleDelta);
    }

    @Test
    void touch() {
        push(SDL_EVENT_FINGER_DOWN, event -> event.tfinger().windowID(windowId).x(0.5f).y(0.25f));
        push(SDL_EVENT_FINGER_UP, event -> event.tfinger().windowID(windowId).x(0.5f).y(0.25f));

        List<PlatformMouseEvent> events = process().all(PlatformMouseEvent.class);
        Sizei size = window.size();

        assertEquals(2, events.size());
        assertEquals(PlatformEventType.EVENT_MOUSE_BUTTON_PRESS, events.get(0).type);
        assertEquals(PlatformMouseButton.BUTTON_LEFT, events.get(0).button);
        assertEquals(Flags.of(PlatformMouseButton.BUTTON_LEFT), events.get(0).buttons);
        assertEquals(new Vec2i(size.w() / 2, size.h() / 4), events.get(0).pos);
        assertEquals(PlatformEventType.EVENT_MOUSE_BUTTON_RELEASE, events.get(1).type);
        assertEquals(Flags.none(), events.get(1).buttons);
    }

    @Test
    void windowEvents() {
        pushWindowEvent(SDL_EVENT_WINDOW_FOCUS_GAINED, 0, 0);
        pushWindowEvent(SDL_EVENT_WINDOW_FOCUS_LOST, 0, 0);
        pushWindowEvent(SDL_EVENT_WINDOW_MOVED, 30, 40);
        pushWindowEvent(SDL_EVENT_WINDOW_PIXEL_SIZE_CHANGED, 640, 480);
        pushWindowEvent(SDL_EVENT_WINDOW_CLOSE_REQUESTED, 0, 0);

        Recorder recorder = process();

        assertEquals(List.of(PlatformEventType.EVENT_WINDOW_ACTIVATE, PlatformEventType.EVENT_WINDOW_DEACTIVATE,
                PlatformEventType.EVENT_WINDOW_MOVE, PlatformEventType.EVENT_WINDOW_RESIZE,
                PlatformEventType.EVENT_WINDOW_CLOSE_REQUEST), recorder.types());
        assertEquals(new Vec2i(30, 40), recorder.all(PlatformMoveEvent.class).get(0).pos);
        assertEquals(new Sizei(640, 480), recorder.all(PlatformResizeEvent.class).get(0).size);
    }

    @Test
    void quitRequestClosesAllWindows() {
        PlatformWindow second = platform.createWindow();
        assertNotNull(second);
        eventLoop.processMessages(new PlatformEventHandler());

        push(SDL_EVENT_QUIT, event -> {});
        Recorder recorder = process();
        second.close();

        assertEquals(List.of(window, second),
                recorder.all(PlatformWindowEvent.class).stream().map(event -> event.window).toList());
        assertEquals(List.of(PlatformEventType.EVENT_WINDOW_CLOSE_REQUEST,
                PlatformEventType.EVENT_WINDOW_CLOSE_REQUEST), recorder.types());
    }

    @Test
    void textInput() {
        ByteBuffer text = MemoryUtil.memUTF8("\u00e9");
        try {
            push(SDL_EVENT_TEXT_INPUT, event -> event.text().windowID(windowId).text(text));

            List<PlatformTextInputEvent> events = process().all(PlatformTextInputEvent.class);

            assertEquals(1, events.size());
            assertEquals("\u00e9", events.get(0).text);
            assertEquals(window, events.get(0).window);
        } finally {
            MemoryUtil.memFree(text);
        }
    }

    @Test
    void execRunsUntilQuit() {
        pushKey(SDL_EVENT_KEY_DOWN, SDLK_1, 0, false);
        pushKey(SDL_EVENT_KEY_DOWN, SDLK_2, 0, false);

        Recorder recorder = new Recorder() {
            @Override
            public void event(PlatformEvent event) {
                super.event(event);
                if (event.type == PlatformEventType.EVENT_KEY_PRESS)
                    eventLoop.quit();
            }
        };
        eventLoop.exec(recorder);

        assertEquals(PlatformKey.KEY_DIGIT_1, recorder.all(PlatformKeyEvent.class).get(0).key);
        assertEquals(1, recorder.all(PlatformKeyEvent.class).size());
        assertEquals(PlatformKey.KEY_DIGIT_2, process().all(PlatformKeyEvent.class).get(0).key);
    }

    @Test
    void gamepad() {
        // Test windows never get the focus, and SDL drops joystick input of unfocused apps by default.
        SDL_SetHint(SDL_HINT_JOYSTICK_ALLOW_BACKGROUND_EVENTS, "1");

        try (SDL_VirtualJoystickDesc desc = SDL_VirtualJoystickDesc.calloc()) {
            ByteBuffer name = MemoryUtil.memUTF8("Virtual Pad");
            desc.version(SDL_VirtualJoystickDesc.SIZEOF).type((short) SDL_JOYSTICK_TYPE_GAMEPAD)
                    .naxes((short) 6).nbuttons((short) 16).name(name);
            int id = SDL_AttachVirtualJoystick(desc);
            MemoryUtil.memFree(name);
            assumeTrue(id != 0, "SDL can't attach a virtual joystick here");

            List<PlatformGamepadEvent> connected = process().gamepadConnections();
            assertEquals(1, connected.size());
            assertEquals(PlatformEventType.EVENT_GAMEPAD_CONNECTED, connected.get(0).type);
            PlatformGamepad gamepad = connected.get(0).gamepad;
            assertEquals("Virtual Pad", gamepad.model());
            assertTrue(platform.gamepads().contains(gamepad));

            long joystick = SDL_OpenJoystick(id);
            assertTrue(joystick != 0);
            SDL_SetJoystickVirtualButton(joystick, 0, true);
            SDL_SetJoystickVirtualAxis(joystick, 0, Short.MIN_VALUE);
            SDL_UpdateJoysticks();
            SDL_SetJoystickVirtualButton(joystick, 0, false);
            SDL_UpdateJoysticks();

            Recorder input = process();
            List<PlatformGamepadKeyEvent> keys = input.all(PlatformGamepadKeyEvent.class);
            assertEquals(2, keys.size());
            assertEquals(PlatformEventType.EVENT_GAMEPAD_KEY_PRESS, keys.get(0).type);
            assertEquals(PlatformKey.KEY_GAMEPAD_A, keys.get(0).key);
            assertEquals(PlatformEventType.EVENT_GAMEPAD_KEY_RELEASE, keys.get(1).type);
            PlatformGamepadAxisEvent axis = input.all(PlatformGamepadAxisEvent.class).get(0);
            assertEquals(PlatformKey.KEY_GAMEPAD_LEFTSTICK_RIGHT, axis.axis);
            assertEquals(-1.0f, axis.value);

            SDL_CloseJoystick(joystick);
            SDL_DetachVirtualJoystick(id);
            List<PlatformGamepadEvent> disconnected = process().gamepadConnections();
            assertEquals(1, disconnected.size());
            assertEquals(PlatformEventType.EVENT_GAMEPAD_DISCONNECTED, disconnected.get(0).type);
            assertEquals(gamepad, disconnected.get(0).gamepad);
            assertTrue(platform.gamepads().isEmpty());
        }
    }
}
