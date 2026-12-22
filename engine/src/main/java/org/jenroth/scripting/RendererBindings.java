package org.jenroth.scripting;

import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.scripting.LuaHelpers.setFunction;

import party.iroiro.luajava.Lua;

/** {@code require "bindings.renderer"}. */
public final class RendererBindings implements IBindings {
    @Override
    public void createBindingTable(Lua lua) {
        lua.newTable();
        setFunction(lua, "reloadShaders", state -> {
            render.ReloadShaders();
            return 0;
        });
    }
}
