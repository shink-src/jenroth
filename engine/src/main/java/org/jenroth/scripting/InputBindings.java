package org.jenroth.scripting;

import static org.jenroth.scripting.LuaHelpers.setEnum;

import org.jenroth.library.platform.PlatformKey;

import party.iroiro.luajava.Lua;

/** {@code require "bindings.input"}, the key codes that {@code _globalOnKeyPress} receives. */
public final class InputBindings implements IBindings {
    @Override
    public void createBindingTable(Lua lua) {
        lua.newTable();
        setEnum(lua, "PlatformKey",
                "KEY_LEFT", PlatformKey.KEY_LEFT,
                "KEY_RIGHT", PlatformKey.KEY_RIGHT,
                "KEY_UP", PlatformKey.KEY_UP,
                "KEY_DOWN", PlatformKey.KEY_DOWN);
    }
}
