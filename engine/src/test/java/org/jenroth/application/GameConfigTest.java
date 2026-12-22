package org.jenroth.application;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.library.color.Color;
import org.jenroth.library.config.AnyConfigEntry;
import org.jenroth.library.config.ConfigSection;
import org.jenroth.library.logger.LogCategory;
import org.jenroth.library.logger.LogLevel;
import org.jenroth.library.logger.LogSink;
import org.jenroth.library.logger.Logger;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;
import org.jenroth.utility.streams.MemoryInputStream;

class GameConfigTest {
    private static final class ListLogSink implements LogSink {
        final List<String> messages = new ArrayList<>();

        @Override
        public void write(LogCategory category, LogLevel level, String message) {
            messages.add(message);
        }
    }

    private static String save(GameConfig config) {
        AtomicReference<Blob> blob = new AtomicReference<>();
        try (BlobOutputStream stream = new BlobOutputStream(blob::set)) {
            config.save(stream);
        }
        return blob.get().str();
    }

    private final ListLogSink _sink = new ListLogSink();
    private Logger _logger;

    @BeforeEach
    void setUp() {
        _logger = new Logger(LogLevel.LOG_WARNING, _sink);
    }

    @AfterEach
    void tearDown() {
        _logger.close();
    }

    @Test
    void everyEntryParsesItsOwnSerializedValue() {
        for (ConfigSection section : new GameConfig().sections()) {
            for (AnyConfigEntry entry : section.entries()) {
                Object value = entry.value();
                assertDoesNotThrow(() -> entry.setString(entry.string()), section.name() + "/" + entry.name());
                assertEquals(value, entry.value(), section.name() + "/" + entry.name());
            }
        }
    }

    @Test
    void savedConfigLoadsBack() {
        GameConfig config = new GameConfig();
        config.debug.NoVideo.setValue(true);
        config.debug.LogLevel.setValue(LogLevel.LOG_TRACE);
        config.gameplay.SpellFailureRecoveryMod.setValue(0.25f);
        config.graphics.DefaultLightColor.setValue(new Color(1, 2, 3));
        config.keybindings.Forward.setValue(PlatformKey.KEY_W);
        config.gamepad.Forward.setValue(PlatformKey.KEY_NONE);
        config.window.Title.setValue("Some Title");
        config.section("cheat_commands").entry("command40").setString("give gold 100");
        String saved = save(config);

        GameConfig loaded = new GameConfig();
        loaded.load(new MemoryInputStream(saved.getBytes(StandardCharsets.UTF_8)));

        assertEquals(List.of(), _sink.messages);
        assertEquals(saved, save(loaded));
        assertEquals(PlatformKey.KEY_W, loaded.keybindings.Forward.value());
        assertEquals(PlatformKey.KEY_NONE, loaded.gamepad.Forward.value());
        assertEquals("give gold 100", loaded.section("cheat_commands").entry("command40").value());
    }

    @Test
    void cheatCommandSlotsAreEmptyByDefault() {
        List<AnyConfigEntry> entries = new ArrayList<>(new GameConfig().commands.entries());

        assertEquals(40, entries.size());
        assertEquals("command01", entries.get(0).name());
        assertEquals("command40", entries.get(39).name());
        assertEquals("Cheat command #40.", entries.get(39).description());
        assertEquals("", entries.get(39).value());
    }

    @Test
    void validatorsFixBadValues() {
        GameConfig config = new GameConfig();

        config.debug.TraceFrameTimeMs.setValue(0);
        config.gameplay.MaxFlightHeight.setValue(20000);
        config.gameplay.SpellFailureRecoveryMod.setValue(2.0f);
        config.window.Title.setValue("");

        assertEquals(1, config.debug.TraceFrameTimeMs.value());
        assertEquals(4000, config.gameplay.MaxFlightHeight.value());
        assertEquals(1.0f, config.gameplay.SpellFailureRecoveryMod.value());
        assertEquals("Jenroth", config.window.Title.value());
    }

    @Test
    void defaultResolutionAndFullscreenKey() {
        GameConfig config = new GameConfig();

        assertEquals(1280, config.window.Width.value());
        assertEquals(960, config.window.Height.value());
        assertEquals(640, config.graphics.RenderWidth.value());
        assertEquals(480, config.graphics.RenderHeight.value());
        assertEquals(2, config.graphics.RenderFilter.value());
        assertEquals(PlatformKey.KEY_F11, config.keybindings.ToggleWindowMode.value());

        config.window.Width.setValue(0);
        config.window.Height.setValue(0);
        assertEquals(1280, config.window.Width.value());
        assertEquals(960, config.window.Height.value());
    }
}
