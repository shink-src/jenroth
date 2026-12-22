package org.jenroth.library.stacktrace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.function.IntSupplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import sun.misc.Signal;

class StackTraceTest {
    private static String stackTraceMarkerFunction() {
        return StackTrace.stackTraceToString();
    }

    private static void stackTraceCrashingFunction() {
        int[] nowhere = null;
        nowhere[0] = 1;
    }

    private static void stackTraceNullCallFunction() {
        IntSupplier nowhere = null;
        nowhere.getAsInt();
    }

    private static int stackTraceDivisionFunction(int zero) {
        return 64 / zero;
    }

    private static int stackTraceOverflowFunction(int depth) {
        return depth + stackTraceOverflowFunction(depth + 1);
    }

    private static void stackTraceAssertFunction() {
        assert false;
    }

    private static void stackTraceTerminateFunction() {
        throw new IllegalStateException("Nothing catches this.");
    }

    private static void callNative(MemorySegment function, FunctionDescriptor descriptor, Object... arguments) {
        try {
            Linker.nativeLinker().downcallHandle(function, descriptor).invokeWithArguments(arguments);
        } catch (Throwable e) {
            throw new AssertionError(e);
        }
    }

    private static MemorySegment windowsFunction(String library, String name) {
        return SymbolLookup.libraryLookup(library, Arena.global()).findOrThrow(name);
    }

    private static MemorySegment posixFunction(String name) {
        return Linker.nativeLinker().defaultLookup().findOrThrow(name);
    }

    private static void stackTraceAbortFunction() {
        boolean windows = System.getProperty("os.name").startsWith("Windows");
        callNative(windows ? windowsFunction("ucrtbase", "abort") : posixFunction("abort"),
                FunctionDescriptor.ofVoid());
    }

    private static void stackTracePureCallFunction() {
        // The hook that a pure virtual call lands on.
        callNative(windowsFunction("vcruntime140", "_purecall"), FunctionDescriptor.ofVoid());
    }

    private static void stackTraceInvalidParameterFunction() {
        callNative(windowsFunction("ucrtbase", "fclose"),
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS), MemorySegment.NULL);
    }

    private static void stackTraceBadTargetCallFunction() {
        callNative(MemorySegment.ofAddress(0xdeadbeefdeacL), FunctionDescriptor.ofVoid());
    }

    private static void stackTraceTrapFunction() throws Throwable {
        Linker linker = Linker.nativeLinker();
        int mapPrivateAnonymous = System.getProperty("os.name").startsWith("Mac") ? 0x1002 : 0x22;
        MemorySegment page = (MemorySegment) linker.downcallHandle(posixFunction("mmap"), FunctionDescriptor.of(
                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT,
                ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG))
                .invokeExact(MemorySegment.NULL, 4096L, 3, mapPrivateAnonymous, -1, 0L); // Read and write.
        page.reinterpret(2).copyFrom(MemorySegment.ofArray(new byte[] {0x0f, 0x0b})); // ud2.
        int _ = (int) linker.downcallHandle(posixFunction("mprotect"), FunctionDescriptor.of(
                ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT))
                .invokeExact(page, 4096L, 5); // Read and execute.
        callNative(page, FunctionDescriptor.ofVoid());
    }

    private static void stackTraceSignalFunction() throws InterruptedException {
        Signal.raise(new Signal("XCPU"));
        Thread.sleep(60_000); // The handler runs on its own thread and takes the process down.
    }

    // The death tests run this in a child process.
    public static void main(String[] args) throws Throwable {
        new StackTraceOnCrash(args[0].equals("callback") ? () -> System.err.print("crash callback ran") : null);

        switch (args[0]) {
            case "crash", "callback" -> stackTraceCrashingFunction();
            case "thread" -> {
                Thread thread = new Thread(StackTraceTest::stackTraceCrashingFunction);
                thread.start();
                thread.join();
            }
            case "nullCall" -> stackTraceNullCallFunction();
            case "division" -> stackTraceDivisionFunction(0);
            case "overflow" -> stackTraceOverflowFunction(0);
            case "assert" -> stackTraceAssertFunction();
            case "terminate" -> stackTraceTerminateFunction();
            case "abort" -> stackTraceAbortFunction();
            case "pureCall" -> stackTracePureCallFunction();
            case "invalidParameter" -> stackTraceInvalidParameterFunction();
            case "badTarget" -> stackTraceBadTargetCallFunction();
            case "trap" -> stackTraceTrapFunction();
            case "signal" -> stackTraceSignalFunction();
            default -> throw new AssertionError(args[0]);
        }
    }

    private static String crash(String function) throws IOException, InterruptedException {
        Process process = start(function);
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(process.waitFor(60, TimeUnit.SECONDS), output);
        assertEquals(1, process.exitValue(), output);
        return output;
    }

    // Native crashes end the process the way the platform does it, so the exit code is only checked to be a failure.
    private static String crashNatively(String function) throws IOException, InterruptedException {
        Process process = start(function);
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(process.waitFor(60, TimeUnit.SECONDS), output);
        assertNotEquals(0, process.exitValue(), output);
        return output;
    }

    private static Process start(String function) throws IOException {
        return new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-ea",
                "--enable-native-access=ALL-UNNAMED", "-XX:+ErrorFileToStderr", "-XX:-CreateCoredumpOnCrash",
                "-cp", System.getProperty("java.class.path"), StackTraceTest.class.getName(), function)
                .redirectErrorStream(true)
                .start();
    }

    private static void assertHasFrame(String output, int index, String function) {
        String prefix = "#" + index + " ";
        assertTrue(output.lines().anyMatch(line -> line.startsWith(prefix) && line.contains(function)), output);
    }

    private static void assertContains(String output, String expected) {
        assertTrue(output.contains(expected), output);
    }

    @Test
    void FunctionNamesAreResolved() {
        String trace = stackTraceMarkerFunction();

        assertHasFrame(trace, 1, "stackTraceMarkerFunction");
        assertContains(trace, "FunctionNamesAreResolved");
    }

    @Test
    void CrashHandlerNamesTheCrashingFunction() throws Exception {
        String output = crash("crash");

        assertHasFrame(output, 0, "stackTraceCrashingFunction");
        assertContains(output, "main");
    }

    @Test
    void CrashOnAnotherThreadIsTraced() throws Exception {
        String output = crash("thread");

        // A worker's stack ends at the thread entry, so main being absent is what says we traced the thread that
        // crashed rather than the one that installed the handlers.
        assertHasFrame(output, 0, "stackTraceCrashingFunction");
        assertFalse(output.contains("main"), output);
    }

    @Test
    void NullFunctionCallIsTraced() throws Exception {
        String output = crash("nullCall");

        assertHasFrame(output, 0, "stackTraceNullCallFunction");
        assertContains(output, "main");
    }

    @Test
    void DivisionByZeroIsTraced() throws Exception {
        String output = crash("division");

        assertHasFrame(output, 0, "stackTraceDivisionFunction");
        assertContains(output, "main");
    }

    @Test
    void StackOverflowIsTraced() throws Exception {
        String output = crash("overflow");

        assertHasFrame(output, 0, "stackTraceOverflowFunction");
        assertFalse(output.contains("#128 "), output);
    }

    @Test
    void CrashCallbackRunsAfterTheTrace() throws Exception {
        String output = crash("callback");

        int tracePos = output.indexOf("stackTraceCrashingFunction");
        int callbackPos = output.indexOf("crash callback ran");
        assertTrue(tracePos >= 0 && callbackPos > tracePos, output);
    }

    @Test
    void AssertIsTraced() throws Exception {
        String output = crash("assert");

        assertContains(output, "AssertionError");
        assertHasFrame(output, 0, "stackTraceAssertFunction");
    }

    @Test
    void TerminateIsTraced() throws Exception {
        String output = crash("terminate");

        assertContains(output, "IllegalStateException: Nothing catches this.");
        assertHasFrame(output, 0, "stackTraceTerminateFunction");
    }

    @Test
    void AbortIsTraced() throws Exception {
        assumeFalse(StackTraceOnCrash.isRunningUnderRosetta()); // SIGABRT is left at its default under Rosetta.

        String output = crashNatively("abort");

        assertContains(output, "Crashed because of abort()");
        assertContains(output, "stackTraceAbortFunction");
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void PureVirtualCallIsTraced() throws Exception {
        String output = crashNatively("pureCall");

        assertContains(output, "Crashed because of pure virtual function call");
        assertContains(output, "stackTracePureCallFunction");
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void InvalidParameterIsTraced() throws Exception {
        String output = crashNatively("invalidParameter");

        assertContains(output, "Crashed because of invalid parameter passed to a CRT function");
        assertContains(output, "stackTraceInvalidParameterFunction");
    }

    @Test
    void BadTargetCallIsReportedByTheJvm() throws Exception {
        String output = crashNatively("badTarget");

        assertContains(output, "A fatal error has been detected");
        assertContains(output, "stackTraceBadTargetCallFunction");
    }

    @Test
    @EnabledOnOs(value = {OS.LINUX, OS.MAC}, architectures = {"amd64", "x86_64"})
    void BuiltinTrapIsReportedByTheJvm() throws Exception {
        String output = crashNatively("trap");

        assertContains(output, "SIGILL");
        assertContains(output, "stackTraceTrapFunction");
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void FatalSignalIsTraced() throws Exception {
        String output = crashNatively("signal");

        assertContains(output, "Crashed because of SIGXCPU");
    }
}
