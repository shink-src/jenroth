package org.jenroth.utility.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.OeException;

class ProcessesTest {
    private static ProcessResult runShell(String command) {
        return runShell(command, Duration.ZERO);
    }

    private static ProcessResult runShell(String command, Duration timeout) {
        if (OePath.IS_WINDOWS)
            return Processes.runProcess(OePath.of(System.getenv("ComSpec")), List.of("/c", command), timeout);
        return Processes.runProcess(OePath.of("/bin/sh"), List.of("-c", command), timeout);
    }

    @Test
    void exitCode() {
        assertEquals(0, runShell("exit 0").exitCode());
        assertEquals(3, runShell("exit 3").exitCode());
    }

    @Test
    void output() {
        ProcessResult result = runShell("echo hello");
        assertEquals(0, result.exitCode());
        assertTrue(result.stdOut().startsWith("hello"), result.stdOut()); // The line ending is platform-specific.
    }

    @Test
    void standardErrorIsCaptured() {
        ProcessResult result = runShell("echo oops 1>&2");
        assertTrue(result.stdErr().startsWith("oops"), result.stdErr());
        assertTrue(result.stdOut().isEmpty(), result.stdOut());
    }

    @Test
    void largeOutput() {
        // Way more than a pipe buffer holds, so this hangs if the output isn't read while the process is running.
        ProcessResult result = runShell(OePath.IS_WINDOWS
                ? "for /L %i in (1,1,20000) do @echo 0123456789"
                : "i=0; while [ $i -lt 20000 ]; do echo 0123456789; i=$((i+1)); done");
        assertEquals(0, result.exitCode());
        assertTrue(result.stdOut().length() >= 20000 * 11);
    }

    @Test
    void largeOutputOnBothStreams() {
        // Both pipes are filled at once, so this hangs if either of them isn't read while the process is running.
        ProcessResult result = runShell(OePath.IS_WINDOWS
                ? "for /L %i in (1,1,8000) do @(echo 0123456789& echo 0123456789 1>&2)"
                : "i=0; while [ $i -lt 8000 ]; do echo 0123456789; echo 0123456789 1>&2; i=$((i+1)); done",
                Duration.ofMinutes(2)); // cmd.exe is slow to redirect on a loaded machine.
        assertFalse(result.timedOut());
        assertEquals(0, result.exitCode());
        assertTrue(result.stdOut().length() >= 8000 * 11);
        assertTrue(result.stdErr().length() >= 8000 * 11);
    }

    @Test
    void readingStandardInput() {
        // sort reads its standard input until end of file, so this hangs if the child's stdin stays open.
        ProcessResult result = runShell("sort", Duration.ofSeconds(30));
        assertFalse(result.timedOut());
        assertEquals(0, result.exitCode());
    }

    @Test
    void timeout() {
        // There is no sleep on Windows, and timeout.exe refuses to run without a console.
        String command = OePath.IS_WINDOWS ? "ping -n 6 127.0.0.1" : "sleep 5";
        long start = System.nanoTime();
        ProcessResult result = runShell(command, Duration.ofMillis(200));
        assertTrue(result.timedOut());
        assertNotEquals(0, result.exitCode());
        assertTrue(System.nanoTime() - start < Duration.ofSeconds(4).toNanos());
    }

    @Test
    void longTimeout() {
        // A timeout too long for nanoseconds must not kill the process.
        ProcessResult result = runShell("exit 0", Duration.ofMillis(Long.MAX_VALUE));
        assertFalse(result.timedOut());
        assertEquals(0, result.exitCode());
    }

    @Test
    void missingExecutable() {
        assertThrows(OeException.class,
                () -> Processes.runProcess(OePath.of("no_such_executable_here"), List.of()));
    }

    @Test
    void relativeNameIsNotSearched() {
        // A bare name is resolved against the current directory on every platform, while Windows would search PATH.
        OePath name = OePath.of(OePath.IS_WINDOWS ? "cmd.exe" : "sh");
        assertThrows(OeException.class, () -> Processes.runProcess(name, List.of("/c", "exit 0")));
    }
}
