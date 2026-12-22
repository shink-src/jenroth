package org.jenroth.scripting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.gui.overlay.OverlaySystem;
import org.jenroth.library.config.Config;
import org.jenroth.library.config.ConfigEntry;
import org.jenroth.library.config.ConfigSection;
import org.jenroth.media.RecordingRenderer;

class ConfigBindingsTest {
    private static final class AmbiguousConfig extends Config {
        static final class Section extends ConfigSection {
            final ConfigEntry<Integer> volume = new ConfigEntry<>(this, "volume", 1, "Volume.");

            Section(Config config, String name) {
                super(config, name);
            }
        }

        final Section music = new Section(this, "music");
        final Section sound = new Section(this, "sound");
    }

    private static ScriptingFixture fixtureWithConsoleCommand(GameConfig config) {
        ScriptingFixture fixture = ScriptingFixture.shipped();
        fixture.scripting.addBindings("config", new ConfigBindings(config));
        fixture.scripting.addBindings("game", new GameBindings());
        fixture.scripting.addBindings("overlay",
                new OverlayBindings(new OverlaySystem(new RecordingRenderer(), fixture.application)));
        fixture.run("""
                CommandManager = require "dev.commands.command_manager"
                CommandManager.register(require "dev.commands.config_command")
                function execute(commandLine)
                    message, success = CommandManager.execute(commandLine)
                    return message
                end
                """);
        return fixture;
    }

    @Test
    public void consoleCommandChangesTheConfig() {
        GameConfig config = new GameConfig();
        try (ScriptingFixture fixture = fixtureWithConsoleCommand(config)) {
            assertEquals("debug.no_damage: true", fixture.eval("execute('config set debug no_damage true')"));
            assertTrue(config.debug.NoDamage.value());

            assertEquals("debug.no_damage: false", fixture.eval("execute('config toggle no_damage')"));
            assertFalse(config.debug.NoDamage.value());

            config.debug.NoDamage.setValue(true);
            assertEquals("debug.no_damage: true", fixture.eval("execute('config get no_damage')"));
            String listing = fixture.eval("execute('config list debug !default')");
            assertTrue(listing.startsWith("section: debug\nname: no_damage\n"), listing);
            assertTrue(listing.endsWith("default: false\nvalue: true\n"), listing);

            assertEquals("debug.no_damage: false", fixture.eval("execute('config reset debug no_damage')"));
            assertFalse(config.debug.NoDamage.value());
            assertEquals("true", fixture.eval("success"));
        }
    }

    @Test
    public void entryProperties() {
        GameConfig config = new GameConfig();
        try (ScriptingFixture fixture = fixtureWithConsoleCommand(config)) {
            fixture.run("""
                    Config = require "bindings.config"
                    function typeOf(section, name) return Config.entry(section, name):getType() end
                    """);

            assertEquals("boolean number number string", fixture.eval("typeOf('debug', 'no_damage') .. ' ' .. "
                    + "typeOf('debug', 'floor_checks_eps') .. ' ' .. typeOf('graphics', 'clip_far_distance') .. ' ' .. "
                    + "typeOf('window', 'title')"));
            assertEquals("nil", fixture.eval("Config.entry('no_damage').unknown"));
            assertEquals(config.debug.NoDamage.description(),
                    fixture.eval("Config.entry('no_damage').description"));

            assertEquals("Can't find config entry 'nope'", fixture.eval("select(2, pcall(Config.entry, 'nope'))"));
            assertEquals("Can't find config section 'nope'",
                    fixture.eval("select(2, pcall(Config.entry, 'nope', 'no_damage'))"));
            assertEquals("Can't find config entry 'debug.nope'",
                    fixture.eval("select(2, pcall(Config.entry, 'debug', 'nope'))"));
            assertEquals("Can't toggle value of a non-boolean config entry.",
                    fixture.eval("select(2, pcall(Config.entry('title').toggle))"));
            assertEquals("cannot write to a readonly property 'name'",
                    fixture.eval("select(2, pcall(function () Config.entry('title').name = 'x' end))")
                            .replaceFirst("^.*?: ", ""));
        }
    }

    @Test
    public void ambiguousEntryNameNeedsASection() {
        try (ScriptingFixture fixture = ScriptingFixture.empty()) {
            fixture.scripting.addBindings("config", new ConfigBindings(new AmbiguousConfig()));
            fixture.run("Config = require 'bindings.config'");

            assertEquals("Several config entries named 'volume' found ('music.volume', 'sound.volume')",
                    fixture.eval("select(2, pcall(Config.entry, 'volume'))"));
            assertEquals("sound.volume", fixture.eval("Config.entry('sound', 'volume').path"));
        }
    }
}
