package org.jenroth.gui.overlay;

import static org.jenroth.library.logger.Logger.mmErrorIn;
import static org.jenroth.library.logger.Logger.mmWarningIn;

import org.jenroth.scripting.ScriptingSystem;

import party.iroiro.luajava.Lua;
import party.iroiro.luajava.LuaException;

/** An overlay written in Lua, a table with the {@code init}, {@code update} and {@code close} functions. */
public final class ScriptedOverlay implements Overlay {
    private static final int NO_REFERENCE = -1;

    private final String name;
    private final Lua lua;
    private int closeFunctionReference;
    private int updateFunctionReference;

    /**
     * Calls the {@code init} function.
     *
     * @param name                          Name of the overlay, for the log.
     * @param lua                           Lua state that holds the table.
     * @param tableIndex                    Absolute stack index of the overlay table.
     */
    public ScriptedOverlay(String name, Lua lua, int tableIndex) {
        this.name = name;
        this.lua = lua.getMainState(); // The caller can be a coroutine that dies before the overlay does.
        closeFunctionReference = reference(lua, tableIndex, "close");
        updateFunctionReference = reference(lua, tableIndex, "update");

        lua.getField(tableIndex, "init");
        if (lua.isFunction(-1)) {
            call(lua);
        } else {
            lua.pop(1);
            logMissingFunctionWarning("init");
        }
    }

    @Override
    public void update() {
        call(updateFunctionReference);
    }

    @Override
    public void close() {
        call(closeFunctionReference);
        unreference(closeFunctionReference);
        unreference(updateFunctionReference);
        closeFunctionReference = NO_REFERENCE;
        updateFunctionReference = NO_REFERENCE;
    }

    private int reference(Lua lua, int tableIndex, String functionName) {
        lua.getField(tableIndex, functionName);
        if (lua.isFunction(-1))
            return lua.ref();

        lua.pop(1);
        logMissingFunctionWarning(functionName);
        return NO_REFERENCE;
    }

    private void unreference(int reference) {
        if (reference != NO_REFERENCE)
            lua.unref(reference);
    }

    private void call(int reference) {
        if (reference == NO_REFERENCE)
            return;

        lua.refGet(reference);
        call(lua);
    }

    /** Calls the function on top of the stack with no arguments, and pops it. */
    private void call(Lua lua) {
        int top = lua.getTop() - 1;
        try {
            lua.getGlobal("_globalErrorHandler");
            if (lua.isFunction(-1)) {
                lua.getGlobal("xpcall");
                lua.pushValue(-3);
                lua.pushValue(-3);
                lua.pCall(2, 0);
            } else {
                lua.pop(1);
                lua.pCall(0, 0);
            }
        } catch (LuaException e) {
            mmErrorIn(ScriptingSystem.SCRIPTING_LOG_CATEGORY, "An error in the Scripted Overlay {}: {}", name,
                    e.getMessage());
        } finally {
            lua.setTop(top);
        }
    }

    private void logMissingFunctionWarning(String functionName) {
        mmWarningIn(ScriptingSystem.SCRIPTING_LOG_CATEGORY, "Missing [{}] function for the Scripted Overlay: {}",
                functionName, name);
    }
}
