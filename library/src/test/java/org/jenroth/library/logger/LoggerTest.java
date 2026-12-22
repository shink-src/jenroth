package org.jenroth.library.logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class LoggerTest {
    private static class TestLogSink implements LogSink {
        final List<String> messages = new ArrayList<>();

        @Override
        public void write(LogCategory category, LogLevel level, String message) {
            messages.add(message);
        }
    }

    @Test
    void GlobalLoggerIsAlwaysUsable() {
        // The global logger is never null - it points at the fallback until a user-created `Logger` takes over.
        assertNotNull(Logger.logger());
        assertSame(Logger.fallbackLogger(), Logger.logger());
        assertNotNull(Logger.logger().sink());
    }

    @Test
    void FallbackLoggerWritesToStderr() {
        assertSame(Logger.fallbackLogger(), Logger.logger()); // Otherwise a stray user-created logger is installed.

        PrintStream stderr = System.err;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setErr(new PrintStream(captured, true, StandardCharsets.UTF_8));
        try {
            Logger.MM_ERROR("fallback message");
        } finally {
            System.setErr(stderr);
        }

        String output = captured.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("fallback message"), output);
        assertTrue(output.contains("error"), output);
    }

    @Test
    void UserLoggerReplacesFallbackAndGivesItBack() {
        assertSame(Logger.fallbackLogger(), Logger.logger());

        TestLogSink sink = new TestLogSink();
        try (Logger userLogger = new Logger(LogLevel.LOG_TRACE, sink)) {
            assertSame(userLogger, Logger.logger());
            Logger.MM_INFO("routed to the sink");
            assertEquals(List.of("routed to the sink"), sink.messages);
        }

        // Closing a user-created logger puts the fallback back, so that logging during shutdown still works.
        assertSame(Logger.fallbackLogger(), Logger.logger());
    }
}
