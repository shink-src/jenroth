package org.jenroth.library.logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

class MsvcDebuggerLogSinkTest {
    @Test
    void WritesOnlyWithADebugger() {
        List<String> output = new ArrayList<>();
        try (LogCategory category = new LogCategory("msvc_test")) {
            new MsvcDebuggerLogSink(() -> false, output::add).write(category, LogLevel.LOG_INFO, "nobody listens");
            assertEquals(List.of(), output);

            new MsvcDebuggerLogSink(() -> true, output::add).write(category, LogLevel.LOG_INFO, "hello");
            assertEquals(1, output.size());
            assertTrue(output.getFirst().endsWith("[info] hello" + System.lineSeparator()), output.getFirst());
        }
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void WindowsFunctionsAreCallable() {
        MsvcDebuggerLogSink.Kernel32.isDebuggerPresent();
        MsvcDebuggerLogSink.Kernel32.outputDebugString("Jenroth test: ü\n");
    }
}
