package org.jenroth.scripting;

import static org.jenroth.library.logger.Logger.mmErrorIn;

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
    private final Lua lua;

    InputScriptEventHandler(Lua lua) {
        this.lua = lua;
    }

    @Override
    public List<PlatformEventType> eventTypes() {
        return List.of(PlatformEventType.EVENT_KEY_PRESS);
    }

    @Override
    public boolean keyPressEvent(PlatformKeyEvent event) {
        int top = lua.getTop();
        try {
            lua.getGlobal("_globalOnKeyPress");
            if (!lua.isFunction(-1))
                return false;

            lua.getGlobal("_globalErrorHandler");
            if (lua.isFunction(-1)) {
                // xpcall(function, errorHandler, key) returns a success flag followed by the results.
                lua.getGlobal("xpcall");
                lua.pushValue(-3);
                lua.pushValue(-3);
                lua.push(event.key.value());
                lua.pCall(3, 2);
                return lua.toBoolean(-2) && lua.toBoolean(-1);
            }

            lua.pop(1);
            lua.push(event.key.value());
            lua.pCall(1, 1);
            return lua.toBoolean(-1);
        } catch (LuaException e) {
            mmErrorIn(ScriptingSystem.SCRIPTING_LOG_CATEGORY, "An unexpected error has occurred: {}", e.getMessage());
            return false;
        } finally {
            lua.setTop(top);
        }
    }
}
