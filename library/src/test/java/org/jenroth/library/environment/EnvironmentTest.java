package org.jenroth.library.environment;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_CHAR;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.system.OePath;

public class EnvironmentTest {
    private static final String u8prefix = "\u0444\u0430\u0439\u043B"; // "File" in Russian.

    @Test
    public void getenv_empty() {
        Environment environment = Environment.createStandardEnvironment();

        String result = environment.getenv("_ABCDEFG_123456_"); // Getting a non-existent var should work.
        assertTrue(result.isEmpty());
    }

    @Test
    public void getenv() throws Throwable {
        Environment environment = Environment.createStandardEnvironment();

        String name = "_SOME_VAR_12345";
        setNativeEnv(name, u8prefix);

        assertEquals(u8prefix, environment.getenv(name));
    }

    // Sets the variable through the C runtime, bypassing Environment.
    @SuppressWarnings("restricted")
    private static void setNativeEnv(String name, String value) throws Throwable {
        Linker linker = Linker.nativeLinker();
        try (Arena arena = Arena.ofConfined()) {
            if (OePath.IS_WINDOWS) {
                SymbolLookup ucrt = SymbolLookup.libraryLookup("ucrtbase", arena);
                MethodHandle wputenv = linker.downcallHandle(ucrt.find("_wputenv_s").orElseThrow(),
                        FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
                int status = (int) wputenv.invokeExact(arena.allocateFrom(JAVA_CHAR, (name + '\0').toCharArray()),
                        arena.allocateFrom(JAVA_CHAR, (value + '\0').toCharArray()));
                assertEquals(0, status);
            } else {
                MethodHandle setenv = linker.downcallHandle(linker.defaultLookup().find("setenv").orElseThrow(),
                        FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_INT));
                int status = (int) setenv.invokeExact(arena.allocateFrom(name), arena.allocateFrom(value), 1);
                assertEquals(0, status);
            }
        }
    }
}
