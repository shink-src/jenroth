package org.jenroth.scripting;

import org.jenroth.library.logger.LogCategory;
import org.jenroth.library.logger.LogLevel;
import org.jenroth.library.logger.LogSink;

import party.iroiro.luajava.Lua;
import party.iroiro.luajava.LuaException;

/** Passes log messages to the Lua function {@code _globalLogSink}, if scripts define one. */
final class ScriptLogSink implements LogSink {
    private final Lua _lua;

    ScriptLogSink(Lua lua) {
        _lua = lua;
    }

    @Override
    public void write(LogCategory category, LogLevel level, String message) {
        int top = _lua.getTop();
        try {
            _lua.getGlobal("_globalLogSink");
            if (_lua.isFunction(-1)) {
                _lua.push(LogLevel.logLevelName(level));
                _lua.push(message);
                _lua.pCall(2, 0);
            }
        } catch (LuaException e) {
            // Logging the error would call back into the failing sink.
        } finally {
            _lua.setTop(top);
        }
    }
}
