package org.jenroth.scripting;

import static org.jenroth.scripting.LuaHelpers.setFunction;

import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.platform.application.PlatformApplication;

import party.iroiro.luajava.Lua;

/** {@code require "bindings.platform"}. */
public final class PlatformBindings implements IBindings {
    private final PlatformApplication platformApplication;

    public PlatformBindings(PlatformApplication platformApplication) {
        this.platformApplication = platformApplication;
    }

    @Override
    public void createBindingTable(Lua lua) {
        lua.newTable();
        lua.newTable();
        setFunction(lua, "dimensions", state -> {
            Sizei size = platformApplication.window().size();
            state.push(size.w());
            state.push(size.h());
            return 2;
        });
        lua.setField(-2, "window");
    }
}
