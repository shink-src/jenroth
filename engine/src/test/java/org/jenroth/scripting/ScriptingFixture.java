package org.jenroth.scripting;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.filesystem.embedded.EmbeddedFileSystem;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.filesystem.mounting.MountingFileSystem;
import org.jenroth.library.logger.DistLogSink;
import org.jenroth.library.logger.LogLevel;
import org.jenroth.library.logger.Logger;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.library.platform.filters.PlatformEventFilter;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.utility.memory.Blob;

/** A {@link ScriptingSystem} on the null platform, over either the shipped scripts or scripts written by the test. */
final class ScriptingFixture implements AutoCloseable {
    final PlatformApplication application = new PlatformApplication(new NullPlatform(new NullPlatformOptions()));
    final DistLogSink sink = new DistLogSink();
    final MemoryFileSystem memory = new MemoryFileSystem("memory");
    final List<String> log = new ArrayList<>();
    final List<PlatformKey> unhandledKeys = new ArrayList<>(); // Key presses that the scripts didn't consume.
    final ScriptingSystem scripting;
    private final Logger _logger;
    private boolean _scriptingClosed = false;

    private final class KeyProbe implements PlatformEventFilter {
        @Override
        public List<PlatformEventType> eventTypes() {
            return List.of(PlatformEventType.EVENT_KEY_PRESS);
        }

        @Override
        public boolean keyPressEvent(PlatformKeyEvent event) {
            unhandledKeys.add(event.key);
            return false;
        }
    }

    private ScriptingFixture(FileSystem fileSystem) {
        sink.addLogSink((category, level, message) -> log.add(LogLevel.logLevelName(level) + ": " + message));
        _logger = new Logger(LogLevel.LOG_TRACE, sink);
        application.installComponent(new KeyProbe()); // Installed first, so it runs after the scripting handler.
        scripting = new ScriptingSystem("scripts", "init.lua", application, sink, fileSystem);
    }

    /** Scripts and bindings from {@code memory}, which the test fills with {@link #write}. */
    static ScriptingFixture empty() {
        MountingFileSystem root = new MountingFileSystem("root");
        ScriptingFixture result = new ScriptingFixture(root);
        root.mount("", result.memory);
        return result;
    }

    /** The scripts that ship with the engine. */
    static ScriptingFixture shipped() {
        MountingFileSystem root = new MountingFileSystem("root");
        root.mount("scripts", new EmbeddedFileSystem("scripts", "scripts"));
        return new ScriptingFixture(root);
    }

    void write(String path, String script) {
        memory.write(path, Blob.fromString(script));
    }

    void run(String code) {
        LuaHelpers.load(scripting.lua(), code.getBytes(StandardCharsets.UTF_8), "test");
        scripting.lua().pCall(0, 0);
    }

    /**
     * @param expression                    Lua expression.
     * @return                              Its value converted with {@code tostring}.
     */
    String eval(String expression) {
        run("_testResult = tostring(" + expression + ")");
        scripting.lua().getGlobal("_testResult");
        String result = scripting.lua().toString(-1);
        scripting.lua().pop(1);
        return result;
    }

    void pressKey(PlatformKey key) {
        PlatformKeyEvent event = new PlatformKeyEvent();
        event.type = PlatformEventType.EVENT_KEY_PRESS;
        event.key = key;
        application.eventHandler().event(event);
    }

    void closeScripting() {
        scripting.close();
        _scriptingClosed = true;
    }

    @Override
    public void close() {
        if (!_scriptingClosed)
            scripting.close();
        application.close();
        _logger.close();
    }
}
