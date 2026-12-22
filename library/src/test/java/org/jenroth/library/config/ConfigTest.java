package org.jenroth.library.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.library.logger.LogCategory;
import org.jenroth.library.logger.LogLevel;
import org.jenroth.library.logger.LogSink;
import org.jenroth.library.logger.Logger;
import org.jenroth.utility.streams.MemoryInputStream;

public class ConfigTest {
    // Minimal concrete Config subclass for testing.
    private static final class TestConfig extends Config {
        static final class TestSection extends ConfigSection {
            final ConfigEntry<Integer> value = new ConfigEntry<>(this, "value", 42, "Test integer entry.");

            TestSection(Config config) {
                super(config, "test");
            }
        }

        final TestSection test = new TestSection(this);
    }

    // Null log sink that discards all messages.
    private static final class NullLogSink implements LogSink {
        @Override
        public void write(LogCategory category, LogLevel level, String message) {}
    }

    private Logger _logger;

    @BeforeEach
    void setUp() {
        _logger = new Logger(LogLevel.LOG_TRACE, new NullLogSink());
    }

    @AfterEach
    void tearDown() {
        _logger.close();
    }

    @Test
    public void InvalidValueIsIgnoredAndPreviousValueKept() {
        // Loading an invalid value should log a warning and leave the entry unchanged.
        TestConfig config = new TestConfig();
        config.test.value.setValue(99);

        String ini = "[test]\nvalue = not_a_number\n";
        MemoryInputStream stream = new MemoryInputStream(ini.getBytes(StandardCharsets.UTF_8));
        assertDoesNotThrow(() -> config.load(stream));
        assertEquals(99, config.test.value.value()); // Previous value preserved, not default.
    }

    @Test
    public void ValidValueIsLoaded() {
        TestConfig config = new TestConfig();

        String ini = "[test]\nvalue = 7\n";
        MemoryInputStream stream = new MemoryInputStream(ini.getBytes(StandardCharsets.UTF_8));
        assertDoesNotThrow(() -> config.load(stream));
        assertEquals(7, config.test.value.value());
    }
}
