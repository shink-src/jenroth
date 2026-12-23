package org.jenroth.scripting;

import org.jenroth.library.logger.LogCategory;
import org.jenroth.library.logger.LogLevel;
import org.jenroth.library.logger.LogSink;

import party.iroiro.luajava.Lua;
import party.iroiro.luajava.LuaException;

/** Passes log messages to the Lua function {@code _globalLogSink}, if scripts define one. */
final class ScriptLogSink implements LogSink {
    private final Lua lua;

    ScriptLogSink(Lua lua) {
        this.lua = lua;
    }

    @Override
    public void write(LogCategory category, LogLevel level, String message) {
        int top = lua.getTop();
        try {
            lua.getGlobal("_globalLogSink");
            if (lua.isFunction(-1)) {
                lua.push(LogLevel.logLevelName(level));
                lua.push(message);
                lua.pCall(2, 0);
            }
        } catch (LuaException e) {
            // Logging the error would call back into the failing sink.
        } finally {
            lua.setTop(top);
        }
    }
}
