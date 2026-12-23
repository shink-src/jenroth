package org.jenroth.scripting;

import static org.jenroth.scripting.LuaHelpers.checkString;
import static org.jenroth.scripting.LuaHelpers.checkTable;
import static org.jenroth.scripting.LuaHelpers.setFunction;

import org.jenroth.gui.overlay.OverlaySystem;
import org.jenroth.gui.overlay.ScriptedOverlay;

import party.iroiro.luajava.Lua;

/** {@code require "bindings.overlay"}. */
public final class OverlayBindings implements IBindings {
    private final OverlaySystem overlaySystem;

    public OverlayBindings(OverlaySystem overlaySystem) {
        this.overlaySystem = overlaySystem;
    }

    @Override
    public void createBindingTable(Lua lua) {
        lua.newTable();
        setFunction(lua, "addOverlay", state -> {
            String name = checkString(state, 1);
            checkTable(state, 2);
            overlaySystem.addOverlay(name, new ScriptedOverlay(name, state, 2));
            return 0;
        });
        setFunction(lua, "removeOverlay", state -> {
            overlaySystem.removeOverlay(checkString(state, 1));
            return 0;
        });
        ImGuiBindings.init(lua);
    }
}
