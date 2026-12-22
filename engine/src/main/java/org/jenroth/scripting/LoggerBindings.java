package org.jenroth.scripting;

import static org.jenroth.library.logger.Logger.MM_LOG_IN;
import static org.jenroth.scripting.LuaHelpers.checkString;
import static org.jenroth.scripting.LuaHelpers.setFunction;

import org.jenroth.library.logger.LogLevel;

import party.iroiro.luajava.Lua;

/** {@code require "bindings.log"}, functions writing into the {@code script} log category. */
public final class LoggerBindings implements IBindings {
    @Override
    public void createBindingTable(Lua lua) {
        lua.newTable();
        setLogFunction(lua, "info", LogLevel.LOG_INFO);
        setLogFunction(lua, "trace", LogLevel.LOG_TRACE);
        setLogFunction(lua, "debug", LogLevel.LOG_DEBUG);
        setLogFunction(lua, "warning", LogLevel.LOG_WARNING);
        setLogFunction(lua, "error", LogLevel.LOG_ERROR);
        setLogFunction(lua, "critical", LogLevel.LOG_CRITICAL);
    }

    private static void setLogFunction(Lua lua, String name, LogLevel level) {
        setFunction(lua, name, state -> {
            MM_LOG_IN(ScriptingSystem.SCRIPTING_LOG_CATEGORY, level, "{}", checkString(state, 1));
            return 0;
        });
    }
}
