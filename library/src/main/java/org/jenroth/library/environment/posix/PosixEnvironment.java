package org.jenroth.library.environment.posix;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_INT;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.invoke.MethodHandle;

import org.jenroth.library.environment.Environment;
import org.jenroth.library.environment.EnvironmentPath;

public class PosixEnvironment implements Environment {
    private final MethodHandle _getenv;
    private final MethodHandle _setenv;

    @SuppressWarnings("restricted")
    public PosixEnvironment() {
        Linker linker = Linker.nativeLinker();
        _getenv = linker.downcallHandle(linker.defaultLookup().find("getenv").orElseThrow(),
                FunctionDescriptor.of(ADDRESS, ADDRESS));
        _setenv = linker.downcallHandle(linker.defaultLookup().find("setenv").orElseThrow(),
                FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_INT));
    }

    @Override
    public String queryRegistry(String path) {
        return "";
    }

    @Override
    public String path(EnvironmentPath path) {
        if (path == EnvironmentPath.PATH_HOME) {
            return getenv("HOME");
        } else {
            return "";
        }
    }

    @Override
    @SuppressWarnings("restricted")
    public String getenv(String key) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) _getenv.invokeExact(arena.allocateFrom(key));
            if (result.equals(MemorySegment.NULL))
                return "";
            return result.reinterpret(Long.MAX_VALUE).getString(0);
        } catch (Throwable e) {
            throw new AssertionError(e); // getenv doesn't throw.
        }
    }

    @Override
    public void setenv(String key, String value) {
        try (Arena arena = Arena.ofConfined()) {
            int ignored = (int) _setenv.invokeExact(arena.allocateFrom(key), arena.allocateFrom(value), 1);
        } catch (Throwable e) {
            throw new AssertionError(e); // setenv doesn't throw.
        }
    }
}
