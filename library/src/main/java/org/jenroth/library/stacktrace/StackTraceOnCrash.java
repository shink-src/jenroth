package org.jenroth.library.stacktrace;

import java.io.PrintStream;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

/**
 * Installs a crash handler that dumps a stack trace to stderr. A crash is one of:
 * <ul>
 * <li>A throwable that nothing catches, on any thread. This includes failed asserts and stack overflows. The process
 * then ends with exit code 1.
 * <li>A native {@code abort()}, pure virtual call or CRT invalid parameter, the latter two on Windows only. The trace
 * shows the Java frames that led into native code.
 * <li>{@code SIGSYS} or {@code SIGXCPU}, on POSIX.
 * </ul>
 * The handlers are never uninstalled, the process is dying anyway.
 *
 * <p>Construct one in {@code main} before anything else can crash.
 *
 * <p>Faults in native code, such as an access violation inside a native library, can't be handled from Java. The JVM
 * reports those itself, into an {@code hs_err_pid} file that names the Java frames, or to stderr when it's started with
 * {@code -XX:+ErrorFileToStderr}. The crash callback doesn't run then.
 */
public class StackTraceOnCrash {
    private static final AtomicBoolean crashHandled = new AtomicBoolean();
    private static volatile Runnable crashCallback = null;

    public StackTraceOnCrash() {
        this(null);
    }

    /**
     * @param callback                      Called after the crash trace is printed, right before the process dies.
     */
    public StackTraceOnCrash(Runnable callback) {
        crashCallback = callback;
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> onUncaughtException(throwable));
        NativeCrashHooks.install(StackTraceOnCrash::onNativeCrash);
    }

    static boolean isRunningUnderRosetta() {
        return NativeCrashHooks.isRunningUnderRosetta();
    }

    private static void onUncaughtException(Throwable throwable) {
        // Only the first crash prints, and it's the one that ends the process.
        if (!crashHandled.compareAndSet(false, true))
            return;

        try {
            printCrash(throwable.toString(), () -> traceToString(throwable));
        } finally {
            Runtime.getRuntime().halt(1);
        }
    }

    private static void onNativeCrash(String reason) {
        if (crashHandled.compareAndSet(false, true))
            printCrash(reason, StackTrace::stackTraceToString);
    }

    private static void printCrash(String reason, Supplier<String> trace) {
        PrintStream stream = System.err;
        stream.println("\nCrashed because of " + reason);
        stream.flush(); // Flushed on its own because building the trace can fail, and then this is all anyone sees.
        stream.println(trace.get());
        stream.flush();
        Runnable callback = crashCallback;
        if (callback != null)
            callback.run();
    }

    private static String traceToString(Throwable throwable) {
        StringBuilder result = new StringBuilder(StackTrace.format(throwable.getStackTrace()));
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>()); // Cause chains can have cycles.
        seen.add(throwable);
        for (Throwable cause = throwable.getCause(); cause != null && seen.add(cause); cause = cause.getCause())
            result.append("\nCaused by ").append(cause).append('\n').append(StackTrace.format(cause.getStackTrace()));
        return result.toString();
    }
}
