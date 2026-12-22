package org.jenroth.gui.overlay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.media.RecordingRenderer;

import imgui.ImGui;
import imgui.ImGuiIO;
import imgui.flag.ImGuiKey;
import imgui.type.ImInt;
import imgui.type.ImString;

class OverlaySystemTest {
    private static final class OverlayRenderer extends RecordingRenderer {
        final List<String> calls = new ArrayList<>();

        @Override
        public void beginOverlays() {
            calls.add("begin");
        }

        @Override
        public void endOverlays() {
            calls.add("end");
        }
    }

    private static final class NamedOverlay implements Overlay {
        private final List<String> _calls;
        private final String _name;

        NamedOverlay(List<String> calls, String name) {
            _calls = calls;
            _name = name;
        }

        @Override
        public void update() {
            _calls.add("update " + _name);
        }

        @Override
        public void close() {
            _calls.add("close " + _name);
        }
    }

    private final PlatformApplication _application = new PlatformApplication(new NullPlatform(new NullPlatformOptions()));
    private final OverlayRenderer _renderer = new OverlayRenderer();
    private Platform _previousPlatform;

    @BeforeEach
    public void setUp() {
        _previousPlatform = EngineGlobals.platform;
        EngineGlobals.platform = _application.platform();
        Engine.engine = new Engine(new GameConfig());
    }

    @AfterEach
    public void tearDown() {
        Engine.engine = null;
        EngineGlobals.platform = _previousPlatform;
        _application.close();
    }

    @Test
    public void onlyEnabledOverlaysAreUpdated() {
        List<String> calls = _renderer.calls;
        try (OverlaySystem system = new OverlaySystem(_renderer, _application)) {
            system.addOverlay("a", new NamedOverlay(calls, "a"));
            system.drawOverlays();
            assertEquals(List.of("begin", "end"), calls);

            calls.clear();
            system.setEnabled(true);
            system.drawOverlays();
            assertEquals(List.of("begin", "update a", "end"), calls);
        }
    }

    @Test
    public void duplicateNamesAreRejected() {
        List<String> calls = _renderer.calls;
        try (OverlaySystem system = new OverlaySystem(_renderer, _application)) {
            system.addOverlay("a", new NamedOverlay(calls, "first"));
            system.addOverlay("a", new NamedOverlay(calls, "second"));
            assertEquals(List.of("close second"), calls);

            calls.clear();
            system.removeOverlay("a");
            system.removeOverlay("a");
            assertEquals(List.of("close first"), calls);
        }
    }

    @Test
    public void keysAreConsumedOnlyWhenImGuiWantsTheKeyboard() {
        ImGui.createContext();
        try {
            ImGuiIO io = ImGui.getIO();
            io.setIniFilename(null);
            io.setDisplaySize(800, 600);
            io.setDeltaTime(0.1f);
            io.getFonts().getTexDataAsRGBA32(new ImInt(), new ImInt());

            OverlayEventHandler handler = new OverlayEventHandler();
            assertFalse(handler.keyPressEvent(press(PlatformKey.KEY_A)));

            ImString text = new ImString();
            for (int frame = 0; frame < 4; frame++) { // The text field takes a few frames to get the focus.
                ImGui.newFrame();
                if (frame == 0)
                    assertTrue(ImGui.isKeyDown(ImGuiKey.A));
                ImGui.begin("window");
                if (frame == 0)
                    ImGui.setKeyboardFocusHere();
                ImGui.inputText("##input", text);
                ImGui.end();
                ImGui.endFrame();
            }

            assertTrue(io.getWantCaptureKeyboard());
            assertTrue(handler.keyPressEvent(press(PlatformKey.KEY_B)));
            assertFalse(handler.keyPressEvent(press(PlatformKey.KEY_TILDE))); // The console key closes the console.
        } finally {
            ImGui.destroyContext();
        }
    }

    @Test
    public void imGuiKeysFollowTheirRanges() {
        assertEquals(ImGuiKey.F12, OverlayEventHandler.imGuiKey(PlatformKey.KEY_F12));
        assertEquals(ImGuiKey._9, OverlayEventHandler.imGuiKey(PlatformKey.KEY_DIGIT_9));
        assertEquals(ImGuiKey.Z, OverlayEventHandler.imGuiKey(PlatformKey.KEY_Z));
        assertEquals(ImGuiKey.Keypad5, OverlayEventHandler.imGuiKey(PlatformKey.KEY_NUMPAD_5));
        assertEquals(ImGuiKey.None, OverlayEventHandler.imGuiKey(PlatformKey.KEY_GAMEPAD_A));
    }

    private static PlatformKeyEvent press(PlatformKey key) {
        PlatformKeyEvent event = new PlatformKeyEvent();
        event.type = PlatformEventType.EVENT_KEY_PRESS;
        event.key = key;
        return event;
    }
}
