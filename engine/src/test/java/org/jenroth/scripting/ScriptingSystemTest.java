package org.jenroth.scripting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.library.logger.Logger.MM_WARNING;
import static org.jenroth.library.platform.PlatformKey.KEY_LEFT;
import static org.jenroth.library.platform.PlatformKey.KEY_RIGHT;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.NotPortedException;

import party.iroiro.luajava.LuaException;

class ScriptingSystemTest {
    @Test
    public void requireLoadsScriptsAndBindings() {
        try (ScriptingFixture fixture = ScriptingFixture.empty()) {
            fixture.write("scripts/init.lua", """
                    local helper = require "lib.helper"
                    local log = require "bindings.log"
                    log.info("value " .. helper.value)
                    """);
            fixture.write("scripts/lib/helper.lua", "return { value = 42 }");
            fixture.scripting.addBindings("log", new LoggerBindings());

            fixture.scripting.executeEntryPoint();

            assertEquals(List.of("info: value 42"), fixture.log);
        }
    }

    @Test
    public void missingModules() {
        try (ScriptingFixture fixture = ScriptingFixture.empty()) {
            LuaException error = assertThrows(LuaException.class, () -> fixture.run("require 'lib.missing'"));
            assertTrue(error.getMessage().contains("no file 'root://scripts/lib/missing.lua'"), error.getMessage());

            assertEquals("table", fixture.eval("type(require 'bindings.missing')"));
            assertEquals(List.of("warning: Can't find a binding table with name: bindings.missing"), fixture.log);
        }
    }

    @Test
    public void javaClassesAreNotReachable() {
        try (ScriptingFixture fixture = ScriptingFixture.empty()) {
            assertEquals("nil", fixture.eval("java"));
            assertThrows(LuaException.class, () -> fixture.run("require 'java.lang.System'"));
            assertEquals("true", fixture.eval("require 'bit32' == bit32 and bit32.bor(1, 4) == 5"));
        }
    }

    @Test
    public void bindingErrorsAreLuaErrors() {
        try (ScriptingFixture fixture = ScriptingFixture.empty()) {
            fixture.scripting.addBindings("broken", lua -> {
                lua.newTable();
                LuaHelpers.setFunction(lua, "call", state -> {
                    throw new NotPortedException("thing");
                });
            });
            fixture.scripting.addBindings("log", new LoggerBindings());

            fixture.run("""
                    local broken = require "bindings.broken"
                    local log = require "bindings.log"
                    notPorted = select(2, pcall(broken.call))
                    badArgument = select(2, pcall(log.info, {}))
                    """);

            assertEquals("Not ported yet: thing", fixture.eval("notPorted"));
            assertEquals("bad argument #1: string expected, got table", fixture.eval("badArgument"));
        }
    }

    @Test
    public void logMessagesReachTheScripts() {
        try (ScriptingFixture fixture = ScriptingFixture.shipped()) {
            fixture.run("""
                    local LogListener = require "core.log_listener"
                    received = {}
                    LogListener.register(function (level, message)
                        table.insert(received, level .. ": " .. message)
                        error("a failing listener doesn't break logging")
                    end)
                    """);

            MM_WARNING("careful");

            assertEquals("warning: careful", fixture.eval("table.concat(received, ', ')"));
            assertEquals(List.of("warning: careful"), fixture.log);
        }
    }

    @Test
    public void keyPressesReachTheScripts() {
        try (ScriptingFixture fixture = ScriptingFixture.shipped()) {
            fixture.scripting.addBindings("input", new InputBindings());
            fixture.run("""
                    local InputListener = require "core.input_listener"
                    local Input = require "bindings.input"
                    presses = 0
                    InputListener.registerKeyPress(Input.PlatformKey.KEY_LEFT, function ()
                        presses = presses + 1
                        return true
                    end)
                    """);

            fixture.pressKey(KEY_LEFT);
            fixture.pressKey(KEY_RIGHT);

            assertEquals("1", fixture.eval("presses"));
            assertEquals(List.of(KEY_RIGHT), fixture.unhandledKeys);
        }
    }

    @Test
    public void errorsInKeyPressHandlersAreLogged() {
        for (boolean useErrorHandler : new boolean[] {false, true}) {
            try (ScriptingFixture fixture = ScriptingFixture.shipped()) {
                fixture.scripting.addBindings("log", new LoggerBindings());
                if (useErrorHandler)
                    fixture.run("require 'core.error'");
                fixture.run("function _globalOnKeyPress(key) error('broken handler') end");

                fixture.pressKey(KEY_LEFT);

                assertEquals(List.of(KEY_LEFT), fixture.unhandledKeys);
                assertEquals(1, fixture.log.size());
                assertTrue(fixture.log.getFirst().startsWith("error: "), fixture.log.getFirst());
                assertTrue(fixture.log.getFirst().contains("broken handler"), fixture.log.getFirst());
                assertEquals(useErrorHandler, fixture.log.getFirst().contains("stack traceback"));
            }
        }
    }

    @Test
    public void closeDetachesFromTheApplication() {
        try (ScriptingFixture fixture = ScriptingFixture.empty()) {
            fixture.run("function _globalOnKeyPress(key) return true end");
            fixture.closeScripting();

            fixture.pressKey(KEY_LEFT);
            MM_WARNING("careful");

            assertEquals(List.of(KEY_LEFT), fixture.unhandledKeys);
            assertEquals(List.of("warning: careful"), fixture.log);
        }
    }
}
