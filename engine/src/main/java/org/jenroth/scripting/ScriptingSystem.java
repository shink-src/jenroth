package org.jenroth.scripting;

import static org.jenroth.library.logger.Logger.mmWarningIn;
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

    private final String scriptFolder;
    private final String entryPointFile;
    private final PlatformApplication platformApplication;
    private final DistLogSink distLogSink;
    private final FileSystem fileSystem;
    private final Lua lua;
    private final LogSink scriptLogSink;
    private final Map<String, IBindings> bindings = new HashMap<>();

    /**
     * @param scriptFolder                  Folder in {@code fileSystem} that holds the scripts.
     * @param entryPointFile                Script that {@link #executeEntryPoint} runs, relative to the folder.
     * @param platformApplication           Application to take the key press events from.
     * @param distLogSink                   Sink that the script log sink is added to.
     * @param fileSystem                    File system to read the scripts from.
     */
    public ScriptingSystem(String scriptFolder, String entryPointFile, PlatformApplication platformApplication,
            DistLogSink distLogSink, FileSystem fileSystem) {
        this.scriptFolder = scriptFolder;
        this.entryPointFile = entryPointFile;
        this.platformApplication = platformApplication;
        this.distLogSink = distLogSink;
        this.fileSystem = fileSystem;

        lua = new LuaJit();
        scriptLogSink = new ScriptLogSink(lua);
        this.platformApplication.installComponent(InputScriptEventHandler.class, new InputScriptEventHandler(lua));
        this.distLogSink.addLogSink(scriptLogSink);

        initBaseLibraries();
        initPackageTable();
        initBindingFunction();
    }

    @Override
    public void close() {
        platformApplication.removeComponent(InputScriptEventHandler.class);
        distLogSink.removeLogSink(scriptLogSink);
        lua.close();
    }

    /** Runs the entry point script. Script errors are thrown as {@code LuaException}. */
    public void executeEntryPoint() {
        String path = Format.format("{}/{}", scriptFolder, entryPointFile);
        LuaHelpers.load(lua, fileSystem.read(path).toByteArray(), "@" + path);
        lua.pCall(0, 0);
    }

    /**
     * Makes {@code bindings} available to the scripts as {@code require "bindings.<name>"}.
     *
     * @param name                          Name of the binding table.
     * @param bindings                      Bindings.
     */
    public void addBindings(String name, IBindings bindings) {
        this.bindings.putIfAbsent("bindings." + name, bindings);
    }

    Lua lua() {
        return lua;
    }

    private void initBaseLibraries() {
        lua.openLibraries();

        // LuaJava can load arbitrary Java classes through this table.
        lua.pushNil();
        lua.setGlobal("java");

        // LuaJIT ships the bit library under the name "bit", scripts use the Lua 5.2 name.
        lua.getGlobal("bit");
        lua.setGlobal("bit32");
        lua.getGlobal("package");
        lua.getField(-1, "loaded");
        lua.getGlobal("bit");
        lua.setField(-2, "bit32");
        lua.pop(2);
    }

    private void initPackageTable() {
        lua.getGlobal("package");
        lua.getField(-1, "loaders");

        // LuaJava appends its own loaders of Java classes after the four standard ones.
        for (int i = lua.rawLength(-1); i > 4; i--) {
            lua.pushNil();
            lua.rawSetI(-2, i);
        }

        addPackageLoader(5, this::loadBindingsModule);
        addPackageLoader(6, this::loadScriptModule);
        lua.pop(2);
    }

    private void addPackageLoader(int index, JFunction loader) {
        pushFunction(lua, loader);
        lua.rawSetI(-2, index);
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
        String path = Format.format("{}/{}.lua", scriptFolder, module.replace('.', '/'));
        if (fileSystem.exists(path)) {
            LuaHelpers.load(lua, fileSystem.read(path).toByteArray(), module);
        } else {
            lua.push(Format.format("\n\tno file '{}'", fileSystem.displayPath(path)));
        }
        return 1;
    }

    private void initBindingFunction() {
        pushFunction(lua, lua -> {
            String tableName = checkString(lua, 1);
            IBindings bindings = this.bindings.get(tableName);
            if (bindings != null) {
                bindings.createBindingTable(lua);
            } else {
                mmWarningIn(SCRIPTING_LOG_CATEGORY, "Can't find a binding table with name: {}", tableName);
                lua.newTable();
            }
            return 1;
        });
        lua.setGlobal("_createBindingTable");
    }
}
