package org.jenroth.gui.overlay;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import party.iroiro.luajava.Lua;
import party.iroiro.luajava.luajit.LuaJit;

class ScriptedOverlayTest {
    @Test
    public void functionsAreCalledAndErrorsAreContained() {
        try (Lua lua = new LuaJit()) {
            lua.openLibraries();
            run(lua, """
                    calls = ''
                    overlay = {
                        init = function () calls = calls .. 'init ' end,
                        update = function () calls = calls .. 'update ' error('boom') end,
                        close = function () calls = calls .. 'close ' end
                    }
                    """);
            lua.getGlobal("overlay");
            ScriptedOverlay overlay = new ScriptedOverlay("test", lua, lua.getTop());
            lua.pop(1);
            run(lua, "overlay = nil collectgarbage()"); // The overlay keeps the functions alive.

            overlay.update();
            overlay.update();
            overlay.close();
            overlay.close();

            lua.getGlobal("calls");
            assertEquals("init update update close ", lua.toString(-1));
            lua.pop(1);
            assertEquals(0, lua.getTop());
        }
    }

    private static void run(Lua lua, String code) {
        byte[] bytes = code.getBytes(StandardCharsets.UTF_8);
        lua.load(ByteBuffer.allocateDirect(bytes.length).put(bytes).flip(), "test");
        lua.pCall(0, 0);
    }
}
