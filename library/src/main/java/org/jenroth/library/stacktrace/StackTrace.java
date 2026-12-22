package org.jenroth.library.stacktrace;

import java.io.PrintStream;

public final class StackTrace {
    /**
     * Deep enough for any call stack worth reading, shallow enough that a runaway recursion prints a trace instead
     * of megabytes of one.
     */
    static final int MAX_TRACE_DEPTH = 128;

    private StackTrace() {}

    /**
     * @return                              Stack trace starting at this function, one frame per line.
     */
    public static String stackTraceToString() {
        return format(new Throwable().getStackTrace());
    }

    /**
     * Prints what {@link #stackTraceToString} returns into the provided stream.
     *
     * @param stream                        Stream to print into.
     */
    public static void printStackTrace(PrintStream stream) {
        stream.println(stackTraceToString());
    }

    static String format(StackTraceElement[] frames) {
        StringBuilder result = new StringBuilder("Stack trace (most recent call first):");
        for (int i = 0; i < Math.min(frames.length, MAX_TRACE_DEPTH); i++)
            result.append("\n#").append(i).append(' ').append(frames[i]);
        return result.toString();
    }
}
