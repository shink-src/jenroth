package org.jenroth.gui.overlay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.library.filesystem.embedded.EmbeddedFileSystem;
import org.jenroth.library.filesystem.mounting.MountingFileSystem;
import org.jenroth.library.logger.DistLogSink;
import org.jenroth.library.logger.LogLevel;
import org.jenroth.library.logger.Logger;
import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.media.RecordingRenderer;
import org.jenroth.scripting.ConfigBindings;
import org.jenroth.scripting.GameBindings;
import org.jenroth.scripting.LoggerBindings;
import org.jenroth.scripting.OverlayBindings;
import org.jenroth.scripting.PlatformBindings;
import org.jenroth.scripting.ScriptingSystem;

import imgui.ImGui;
import imgui.ImGuiIO;
import imgui.type.ImInt;

class InitScriptTest {
    private static final class ImGuiRenderer extends RecordingRenderer {
        @Override
        public void beginOverlays() {
            ImGui.newFrame();
        }

        @Override
        public void endOverlays() {
            ImGui.endFrame();
        }
    }

    @Test
    public void initScriptRegistersTheOverlays() {
        List<String> errors = new ArrayList<>();
        DistLogSink sink = new DistLogSink();
        sink.addLogSink((category, level, message) -> {
            if (level == LogLevel.LOG_ERROR)
                errors.add(message);
        });
        MountingFileSystem root = new MountingFileSystem("root");
        root.mount("scripts", new EmbeddedFileSystem("scripts", "scripts"));
        PlatformApplication application = new PlatformApplication(new NullPlatform(new NullPlatformOptions()));
        Platform previousPlatform = EngineGlobals.platform;
        ImGui.createContext();
        try (Logger logger = new Logger(LogLevel.LOG_TRACE, sink);
                ScriptingSystem scripting = new ScriptingSystem("scripts", "init.lua", application, sink, root);
                OverlaySystem overlays = new OverlaySystem(new ImGuiRenderer(), application)) {
            EngineGlobals.platform = application.platform();
            Engine.engine = new Engine(new GameConfig());
            ImGuiIO io = ImGui.getIO();
            io.setIniFilename(null);
            io.setDisplaySize(800, 600);
            io.setDeltaTime(0.1f);
            io.getFonts().getTexDataAsRGBA32(new ImInt(), new ImInt());

            scripting.addBindings("config", new ConfigBindings(Engine.engine.config));
            scripting.addBindings("game", new GameBindings());
            scripting.addBindings("log", new LoggerBindings());
            scripting.addBindings("overlay", new OverlayBindings(overlays));
            scripting.addBindings("platform", new PlatformBindings(application));
            scripting.executeEntryPoint();

            overlays.setEnabled(true);
            for (int i = 0; i < 3; i++)
                overlays.drawOverlays();

            for (String name : new String[] {"console", "cheatTable"}) {
                List<String> closed = new ArrayList<>();
                overlays.addOverlay(name, new Overlay() {
                    @Override
                    public void update() {}

                    @Override
                    public void close() {
                        closed.add(name);
                    }
                });
                assertEquals(List.of(name), closed); // The name is taken.
            }
            assertEquals(2, errors.size(), errors.toString());
            assertTrue(errors.stream().allMatch(error -> error.contains("already exists")), errors.toString());
        } finally {
            ImGui.destroyContext();
            Engine.engine = null;
            EngineGlobals.platform = previousPlatform;
            application.close();
        }
    }
}
