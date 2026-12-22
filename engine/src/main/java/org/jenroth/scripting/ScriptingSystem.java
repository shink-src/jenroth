package org.jenroth.scripting;

import static org.jenroth.library.logger.Logger.MM_WARNING_IN;
import static org.jenroth.scripting.LuaHelpers.checkString;
import static org.jenroth.scripting.LuaHelpers.pushFunction;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.logger.DistLogSink;
import org.jenroth.library.logger.LogCategory;
import org.jenroth.library.logger.LogSink;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.utility.string.Format;

import party.iroiro.luajava.JFunction;
import party.iroiro.luajava.Lua;
import party.iroiro.luajava.luajit.LuaJit;

/**
 * Runs the Lua scripts of the game.
 *
 * <p>Scripts load other scripts with {@code require}, which searches the script folder of the file system, and Java
 * functions with {@code require "bindings.<name>"}.
 */
public final class ScriptingSystem implements AutoCloseable {
    public static final LogCategory SCRIPTING_LOG_CATEGORY = new LogCategory("script");

    private final String _scriptFolder;
    private final String _entryPointFile;
    private final PlatformApplication _platformApplication;
    private final DistLogSink _distLogSink;
    private final FileSystem _fileSystem;
    private final Lua _lua;
    private final LogSink _scriptLogSink;
    private final Map<String, IBindings> _bindings = new HashMap<>();

    /**
     * @param scriptFolder                  Folder in {@code fileSystem} that holds the scripts.
     * @param entryPointFile                Script that {@link #executeEntryPoint} runs, relative to the folder.
     * @param platformApplication           Application to take the key press events from.
     * @param distLogSink                   Sink that the script log sink is added to.
     * @param fileSystem                    File system to read the scripts from.
     */
    public ScriptingSystem(String scriptFolder, String entryPointFile, PlatformApplication platformApplication,
            DistLogSink distLogSink, FileSystem fileSystem) {
        _scriptFolder = scriptFolder;
        _entryPointFile = entryPointFile;
        _platformApplication = platformApplication;
        _distLogSink = distLogSink;
        _fileSystem = fileSystem;

        _lua = new LuaJit();
        _scriptLogSink = new ScriptLogSink(_lua);
        _platformApplication.installComponent(InputScriptEventHandler.class, new InputScriptEventHandler(_lua));
        _distLogSink.addLogSink(_scriptLogSink);

        initBaseLibraries();
        initPackageTable();
        initBindingFunction();
    }

    @Override
    public void close() {
        _platformApplication.removeComponent(InputScriptEventHandler.class);
        _distLogSink.removeLogSink(_scriptLogSink);
        _lua.close();
    }

    /** Runs the entry point script. Script errors are thrown as {@code LuaException}. */
    public void executeEntryPoint() {
        String path = Format.format("{}/{}", _scriptFolder, _entryPointFile);
        LuaHelpers.load(_lua, _fileSystem.read(path).toByteArray(), "@" + path);
        _lua.pCall(0, 0);
    }

    /**
     * Makes {@code bindings} available to the scripts as {@code require "bindings.<name>"}.
     *
     * @param name                          Name of the binding table.
     * @param bindings                      Bindings.
     */
    public void addBindings(String name, IBindings bindings) {
        _bindings.putIfAbsent("bindings." + name, bindings);
    }

    Lua lua() {
        return _lua;
    }

    private void initBaseLibraries() {
        _lua.openLibraries();

        // LuaJava can load arbitrary Java classes through this table.
        _lua.pushNil();
        _lua.setGlobal("java");

        // LuaJIT ships the bit library under the name "bit", scripts use the Lua 5.2 name.
        _lua.getGlobal("bit");
        _lua.setGlobal("bit32");
        _lua.getGlobal("package");
        _lua.getField(-1, "loaded");
        _lua.getGlobal("bit");
        _lua.setField(-2, "bit32");
        _lua.pop(2);
    }

    private void initPackageTable() {
        _lua.getGlobal("package");
        _lua.getField(-1, "loaders");

        // LuaJava appends its own loaders of Java classes after the four standard ones.
        for (int i = _lua.rawLength(-1); i > 4; i--) {
            _lua.pushNil();
            _lua.rawSetI(-2, i);
        }

        addPackageLoader(5, this::loadBindingsModule);
        addPackageLoader(6, this::loadScriptModule);
        _lua.pop(2);
    }

    private void addPackageLoader(int index, JFunction loader) {
        pushFunction(_lua, loader);
        _lua.rawSetI(-2, index);
    }

    private int loadBindingsModule(Lua lua) {
        String module = checkString(lua, 1);
        if (module.startsWith("bindings.")) {
            String chunk = "return _createBindingTable('" + module + "')";
            LuaHelpers.load(lua, chunk.getBytes(StandardCharsets.UTF_8), module);
        } else {
            // The "\n\t" prefix is how Lua formats the "module not found" message.
            lua.push(Format.format("\n\tno bindings module '{}'", module));
        }
        return 1;
    }

    private int loadScriptModule(Lua lua) {
        String module = checkString(lua, 1);
        String path = Format.format("{}/{}.lua", _scriptFolder, module.replace('.', '/'));
        if (_fileSystem.exists(path)) {
            LuaHelpers.load(lua, _fileSystem.read(path).toByteArray(), module);
        } else {
            lua.push(Format.format("\n\tno file '{}'", _fileSystem.displayPath(path)));
        }
        return 1;
    }

    private void initBindingFunction() {
        pushFunction(_lua, lua -> {
            String tableName = checkString(lua, 1);
            IBindings bindings = _bindings.get(tableName);
            if (bindings != null) {
                bindings.createBindingTable(lua);
            } else {
                MM_WARNING_IN(SCRIPTING_LOG_CATEGORY, "Can't find a binding table with name: {}", tableName);
                lua.newTable();
            }
            return 1;
        });
        _lua.setGlobal("_createBindingTable");
    }
}
