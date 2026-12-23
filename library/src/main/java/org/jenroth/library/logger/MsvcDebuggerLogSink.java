package org.jenroth.library.logger;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Writes log lines to the output window of an attached native debugger, like spdlog's {@code msvc_sink}. Windows only.
 */
final class MsvcDebuggerLogSink implements LogSink {
    private final BooleanSupplier debuggerPresent;
    private final Consumer<String> output;

    MsvcDebuggerLogSink() {
        this(Kernel32::isDebuggerPresent, Kernel32::outputDebugString);
    }

    MsvcDebuggerLogSink(BooleanSupplier debuggerPresent, Consumer<String> output) {
        this.debuggerPresent = debuggerPresent;
        this.output = output;
    }

    @Override
    public void write(LogCategory category, LogLevel level, String message) {
        if (debuggerPresent.getAsBoolean())
            output.accept(LogLineFormatter.format(category, level, message, false));
    }

    static final class Kernel32 {
        private static final Linker LINKER = Linker.nativeLinker();
        private static final SymbolLookup LIBRARY = SymbolLookup.libraryLookup("kernel32", Arena.global());
        private static final MethodHandle IS_DEBUGGER_PRESENT =
                handle("IsDebuggerPresent", FunctionDescriptor.of(ValueLayout.JAVA_INT));
        private static final MethodHandle OUTPUT_DEBUG_STRING =
                handle("OutputDebugStringW", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));

        private static MethodHandle handle(String name, FunctionDescriptor descriptor) {
            return LINKER.downcallHandle(LIBRARY.findOrThrow(name), descriptor);
        }

        static boolean isDebuggerPresent() {
            try {
                return (int) IS_DEBUGGER_PRESENT.invokeExact() != 0;
            } catch (Throwable e) {
                throw new AssertionError(e);
            }
        }

        static void outputDebugString(String text) {
            try (Arena arena = Arena.ofConfined()) {
                MemorySegment wide = arena.allocateFrom(text, StandardCharsets.UTF_16LE);
                OUTPUT_DEBUG_STRING.invokeExact(wide);
            } catch (Throwable e) {
                throw new AssertionError(e);
            }
        }
    }
}
