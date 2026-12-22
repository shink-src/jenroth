package org.jenroth.scripting;

import static org.jenroth.library.logger.Logger.MM_ERROR_IN;

import java.util.List;

import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.filters.PlatformEventFilter;

import party.iroiro.luajava.Lua;
import party.iroiro.luajava.LuaException;

/**
 * Passes key presses to the Lua function {@code _globalOnKeyPress}, which returns whether it consumed the key.
 */
public final class InputScriptEventHandler implements PlatformEventFilter {
    private final Lua _lua;

    InputScriptEventHandler(Lua lua) {
        _lua = lua;
    }

    @Override
    public List<PlatformEventType> eventTypes() {
        return List.of(PlatformEventType.EVENT_KEY_PRESS);
    }

    @Override
    public boolean keyPressEvent(PlatformKeyEvent event) {
        int top = _lua.getTop();
        try {
            _lua.getGlobal("_globalOnKeyPress");
            if (!_lua.isFunction(-1))
                return false;

            _lua.getGlobal("_globalErrorHandler");
            if (_lua.isFunction(-1)) {
                // xpcall(function, errorHandler, key) returns a success flag followed by the results.
                _lua.getGlobal("xpcall");
                _lua.pushValue(-3);
                _lua.pushValue(-3);
                _lua.push(event.key.value());
                _lua.pCall(3, 2);
                return _lua.toBoolean(-2) && _lua.toBoolean(-1);
            }

            _lua.pop(1);
            _lua.push(event.key.value());
            _lua.pCall(1, 1);
            return _lua.toBoolean(-1);
        } catch (LuaException e) {
            MM_ERROR_IN(ScriptingSystem.SCRIPTING_LOG_CATEGORY, "An unexpected error has occurred: {}", e.getMessage());
            return false;
        } finally {
            _lua.setTop(top);
        }
    }
}
