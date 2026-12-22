package org.jenroth.library.stacktrace;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.Consumer;
import sun.misc.Signal;
import sun.misc.SignalHandler;

/**
 * The native half of {@link StackTraceOnCrash}, hooks into the C runtime and into POSIX signals. Faults such as an access
 * violation belong to the JVM and aren't handled here.
 */
final class NativeCrashHooks {
    private static final Linker LINKER = Linker.nativeLinker();
    private static final boolean IS_WINDOWS = System.getProperty("os.name").startsWith("Windows");
    private static final boolean IS_MAC = System.getProperty("os.name").startsWith("Mac");
    private static final int SIGABRT = IS_WINDOWS ? 22 : 6;
    private static final int WRITE_ABORT_MSG = 0x1;

    private static volatile Consumer<String> handler;

    private NativeCrashHooks() {}

    static boolean isRunningUnderRosetta() {
        if (!IS_MAC)
            return false;

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment translated = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment size = arena.allocateFrom(ValueLayout.JAVA_LONG, Integer.BYTES);
            MethodHandle sysctl = downcall(LINKER.defaultLookup(), "sysctlbyname", FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
            int result = (int) sysctl.invokeExact(arena.allocateFrom("sysctl.proc_translated"), translated, size,
                    MemorySegment.NULL, 0L);
            return result == 0 && translated.get(ValueLayout.JAVA_INT, 0) == 1; // The key only exists when translated.
        } catch (Throwable e) {
            throw new AssertionError(e);
        }
    }

    /**
     * @param crashHandler                  Called with the reason of the crash, on the crashing thread.
     */
    static synchronized void install(Consumer<String> crashHandler) {
        boolean installed = handler != null;
        handler = crashHandler;
        if (installed)
            return;

        try {
            if (IS_WINDOWS) {
                installWindows();
            } else {
                installPosix();
            }
        } catch (Throwable e) {
            throw new AssertionError(e);
        }
    }

    private static void installWindows() throws Throwable {
        SymbolLookup crt = SymbolLookup.libraryLookup("ucrtbase", Arena.global());
        SymbolLookup runtime = SymbolLookup.libraryLookup("vcruntime140", Arena.global());

        // Drop the CRT's own abort message, we print a trace instead.
        int _ = (int) downcall(crt, "_set_abort_behavior",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT))
                .invokeExact(0, WRITE_ABORT_MSG);
        installAbortHandler(crt);

        MemorySegment pureCall = upcall("onPureCall", MethodType.methodType(void.class),
                FunctionDescriptor.ofVoid());
        var _ = (MemorySegment) downcall(runtime, "_set_purecall_handler",
                FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS)).invokeExact(pureCall);

        MemorySegment invalidParameter = upcall("onInvalidParameter", MethodType.methodType(void.class,
                MemorySegment.class, MemorySegment.class, MemorySegment.class, int.class, long.class),
                FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));
        var _ = (MemorySegment) downcall(crt, "_set_invalid_parameter_handler",
                FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS)).invokeExact(invalidParameter);
    }

    private static void installPosix() throws Throwable {
        if (!isRunningUnderRosetta()) // A handler would hang the process on Rosetta's own abort.
            installAbortHandler(LINKER.defaultLookup());

        // The signals that the JVM doesn't use itself and that can't come from a faulting instruction, as a handler
        // that runs on another thread would leave that instruction to fault forever.
        for (String name : new String[] {"SYS", "XCPU"}) {
            try {
                Signal.handle(new Signal(name), NativeCrashHooks::onSignal);
            } catch (IllegalArgumentException e) {
                // Not available on this platform, or taken by the VM.
            }
        }
    }

    private static void installAbortHandler(SymbolLookup lookup) throws Throwable {
        MemorySegment onAbort = upcall("onAbort", MethodType.methodType(void.class, int.class),
                FunctionDescriptor.ofVoid(ValueLayout.JAVA_INT));
        var _ = (MemorySegment) downcall(lookup, "signal",
                FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS))
                .invokeExact(SIGABRT, onAbort);
    }

    // Returning is fine here, abort() goes on to terminate the process.
    private static void onAbort(int signal) {
        crash("abort()");
    }

    private static void onPureCall() {
        crash("pure virtual function call");
        abort();
    }

    private static void onInvalidParameter(MemorySegment expression, MemorySegment function, MemorySegment file,
            int line, long reserved) {
        crash("invalid parameter passed to a CRT function");
        abort();
    }

    private static void onSignal(Signal signal) {
        crash("SIG" + signal.getName());
        Signal.handle(signal, SignalHandler.SIG_DFL);
        raise(signal.getNumber()); // Die of the original signal, so that a core dump still happens.
    }

    private static void crash(String reason) {
        try {
            handler.accept(reason);
        } catch (Throwable e) {
            e.printStackTrace(); // Anything thrown out of an upcall takes the JVM down without a word.
        }
    }

    private static void abort() {
        try {
            SymbolLookup lookup = IS_WINDOWS ? SymbolLookup.libraryLookup("ucrtbase", Arena.global())
                    : LINKER.defaultLookup();
            downcall(lookup, "abort", FunctionDescriptor.ofVoid()).invokeExact();
        } catch (Throwable e) {
            Runtime.getRuntime().halt(1);
        }
    }

    private static void raise(int signal) {
        try {
            // sun.misc.Signal.raise rejects signals without a Java handler, so call libc's raise() after SIG_DFL.
            int _ = (int) downcall(LINKER.defaultLookup(), "raise",
                    FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT)).invokeExact(signal);
        } catch (Throwable ignored) {
            // Fall through to halt().
        }
        Runtime.getRuntime().halt(1);
    }

    private static MethodHandle downcall(SymbolLookup lookup, String name, FunctionDescriptor descriptor) {
        return LINKER.downcallHandle(lookup.findOrThrow(name), descriptor);
    }

    private static MemorySegment upcall(String name, MethodType type, FunctionDescriptor descriptor) throws Throwable {
        MethodHandle target = MethodHandles.lookup().findStatic(NativeCrashHooks.class, name, type);
        return LINKER.upcallStub(target, descriptor, Arena.global());
    }
}
