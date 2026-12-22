package org.jenroth.utility.system;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.jenroth.utility.OeException;

/** {@code Utility/System/Process.h} in the C++ code, named so that it doesn't shadow {@link java.lang.Process}. */
public final class Processes {
    private Processes() {}

    public static ProcessResult runProcess(OePath path, List<String> args) {
        return runProcess(path, args, Duration.ZERO);
    }

    /**
     * Runs a process to completion, with nothing on its standard input. Only the process itself is waited for and
     * killed, not the processes it starts.
     *
     * @param path                          Path to the executable. A relative path is resolved against the current
     *                                      directory, it's never looked up in {@code PATH}. On Windows {@code .exe} is
     *                                      appended to a path without an extension.
     * @param args                          Arguments, not including the executable name.
     * @param timeout                       How long the process gets before it's killed, zero means no limit.
     * @return                              Exit code and output of the process.
     * @throws OeException                  If the process couldn't be started.
     */
    public static ProcessResult runProcess(OePath path, List<String> args, Duration timeout) {
        assert !path.isEmpty();
        assert !timeout.isNegative();

        // Windows searches PATH and more for a relative name, POSIX doesn't.
        java.nio.file.Path absolutePath = path.toNio().toAbsolutePath();
        String displayString = OePath.fromNio(absolutePath).displayString();

        List<String> commandLine = new ArrayList<>();
        commandLine.add(absolutePath.toString()); // cmd.exe needs backslashes in its own path, toString gives them.
        commandLine.addAll(args);

        Process process;
        try {
            process = new ProcessBuilder(commandLine).start();
        } catch (IOException e) {
            throw new OeException(e, "{}: {}", displayString, e.getMessage());
        }

        try {
            process.getOutputStream().close(); // The child reads end of file right away.

            ByteArrayOutputStream stdOut = new ByteArrayOutputStream();
            ByteArrayOutputStream stdErr = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];

            boolean timedOut = false;
            long start = System.nanoTime();
            long timeoutMillis = timeout.toMillis();
            while (process.isAlive()) {
                drain(process.getInputStream(), stdOut, buffer);
                drain(process.getErrorStream(), stdErr, buffer);
                if (timeoutMillis != 0 && (System.nanoTime() - start) / 1_000_000 >= timeoutMillis) {
                    process.destroyForcibly();
                    timedOut = true;
                    break;
                }
                process.waitFor(10, TimeUnit.MILLISECONDS);
            }

            int exitCode = process.waitFor();
            if (!timedOut) {
                // Reading to end of file would block on processes started by this one, they still hold the pipes.
                // On POSIX, destroyForcibly() closes the pipes, so draining after a timeout throws "Stream closed".
                drain(process.getInputStream(), stdOut, buffer);
                drain(process.getErrorStream(), stdErr, buffer);
            }
            return new ProcessResult(exitCode, timedOut, stdOut.toString(StandardCharsets.UTF_8),
                    stdErr.toString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            process.destroyForcibly();
            throw new OeException(e, "{}: {}", displayString, e.getMessage());
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new OeException(e, "{}: interrupted", displayString);
        }
    }

    private static void drain(InputStream stream, ByteArrayOutputStream dst, byte[] buffer) throws IOException {
        int available;
        while ((available = stream.available()) > 0) {
            int size = stream.read(buffer, 0, Math.min(available, buffer.length));
            if (size <= 0)
                break;
            dst.write(buffer, 0, size);
        }
    }
}
