package org.jenroth.library.environment.win;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static java.lang.foreign.ValueLayout.JAVA_CHAR;
import static java.lang.foreign.ValueLayout.JAVA_INT;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;

import org.jenroth.library.environment.Environment;
import org.jenroth.library.environment.EnvironmentPath;

public class WinEnvironment implements Environment {
    // HKEY constants are sign-extended 32-bit values.
    private static final long HKEY_CLASSES_ROOT = (int) 0x80000000L;
    private static final long HKEY_CURRENT_USER = (int) 0x80000001L;
    private static final long HKEY_LOCAL_MACHINE = (int) 0x80000002L;
    private static final long HKEY_USERS = (int) 0x80000003L;
    private static final long HKEY_CURRENT_CONFIG = (int) 0x80000005L;
    private static final int KEY_READ = 0x20019;
    private static final int KEY_WOW64_32KEY = 0x0200;
    private static final int RRF_RT_REG_SZ = 0x00000002;
    private static final int RRF_RT_REG_EXPAND_SZ = 0x00000004;
    private static final int KF_FLAG_CREATE = 0x00008000;
    private static final int ERROR_SUCCESS = 0;
    private static final int S_OK = 0;

    // FOLDERID_SavedGames, {4C5C32FF-BB9D-43B0-B5B4-2D72E54EAAA4}.
    private static final byte[] FOLDERID_SAVED_GAMES = {
        (byte) 0xFF, 0x32, 0x5C, 0x4C, (byte) 0x9D, (byte) 0xBB, (byte) 0xB0, 0x43,
        (byte) 0xB5, (byte) 0xB4, 0x2D, 0x72, (byte) 0xE5, 0x4E, (byte) 0xAA, (byte) 0xA4
    };

    private final MethodHandle _wgetenv;
    private final MethodHandle _wputenvS;
    private final MethodHandle _regOpenKeyExW;
    private final MethodHandle _regCloseKey;
    private final MethodHandle _regGetValueW;
    private final MethodHandle _shGetKnownFolderPath;
    private final MethodHandle _coTaskMemFree;

    public WinEnvironment() {
        SymbolLookup ucrt = library("ucrtbase");
        SymbolLookup advapi32 = library("advapi32");
        _wgetenv = function(ucrt, "_wgetenv", FunctionDescriptor.of(ADDRESS, ADDRESS));
        _wputenvS = function(ucrt, "_wputenv_s", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
        _regOpenKeyExW = function(advapi32, "RegOpenKeyExW",
                FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_INT, JAVA_INT, ADDRESS));
        _regCloseKey = function(advapi32, "RegCloseKey", FunctionDescriptor.of(JAVA_INT, ADDRESS));
        _regGetValueW = function(advapi32, "RegGetValueW",
                FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, ADDRESS, JAVA_INT, ADDRESS, ADDRESS, ADDRESS));
        _shGetKnownFolderPath = function(library("shell32"), "SHGetKnownFolderPath",
                FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT, ADDRESS, ADDRESS));
        _coTaskMemFree = function(library("ole32"), "CoTaskMemFree", FunctionDescriptor.ofVoid(ADDRESS));
    }

    @Override
    public String queryRegistry(String path) {
        try {
            return appStringRecursive(MemorySegment.NULL, path, 0);
        } catch (Throwable e) {
            throw new AssertionError(e); // The registry functions don't throw.
        }
    }

    @Override
    public String path(EnvironmentPath path) {
        if (path == EnvironmentPath.PATH_HOME) {
            return getenv("USERPROFILE");
        } else if (path == EnvironmentPath.PATH_WINDOWS_SAVED_GAMES) {
            return savedGamesPath();
        } else {
            return "";
        }
    }

    @Override
    public String getenv(String key) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) _wgetenv.invokeExact(wide(arena, key));
            if (result.equals(MemorySegment.NULL))
                return "";
            return fromWide(result);
        } catch (Throwable e) {
            throw new AssertionError(e); // _wgetenv doesn't throw.
        }
    }

    @Override
    public void setenv(String key, String value) {
        try (Arena arena = Arena.ofConfined()) {
            int ignored = (int) _wputenvS.invokeExact(wide(arena, key), wide(arena, value)); // Errors are ignored.
        } catch (Throwable e) {
            throw new AssertionError(e); // _wputenv_s doesn't throw.
        }
    }

    private String savedGamesPath() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment folderId = arena.allocateFrom(JAVA_BYTE, FOLDERID_SAVED_GAMES);
            MemorySegment pathPtr = arena.allocate(ADDRESS);
            int status = (int) _shGetKnownFolderPath.invokeExact(folderId, KF_FLAG_CREATE, MemorySegment.NULL, pathPtr);
            MemorySegment result = pathPtr.get(ADDRESS, 0);
            try {
                if (status != S_OK || result.equals(MemorySegment.NULL))
                    return "";
                return fromWide(result);
            } finally {
                if (!result.equals(MemorySegment.NULL))
                    _coTaskMemFree.invokeExact(result);
            }
        } catch (Throwable e) {
            throw new AssertionError(e); // The shell functions don't throw.
        }
    }

    private String appStringRecursive(MemorySegment parentKey, String path, int flags) throws Throwable {
        int delimiter = path.indexOf('/');
        try (Arena arena = Arena.ofConfined()) {
            if (delimiter != -1) {
                String currentKey = path.substring(0, delimiter);
                String pathTail = path.substring(delimiter + 1);

                if (parentKey.equals(MemorySegment.NULL)) {
                    if (currentKey.equalsIgnoreCase("HKEY_CLASSES_ROOT")) {
                        parentKey = MemorySegment.ofAddress(HKEY_CLASSES_ROOT);
                    } else if (currentKey.equalsIgnoreCase("HKEY_CURRENT_CONFIG")) {
                        parentKey = MemorySegment.ofAddress(HKEY_CURRENT_CONFIG);
                    } else if (currentKey.equalsIgnoreCase("HKEY_CURRENT_USER")) {
                        parentKey = MemorySegment.ofAddress(HKEY_CURRENT_USER);
                    } else if (currentKey.equalsIgnoreCase("HKEY_LOCAL_MACHINE")) {
                        parentKey = MemorySegment.ofAddress(HKEY_LOCAL_MACHINE);
                    } else if (currentKey.equalsIgnoreCase("HKEY_USERS")) {
                        parentKey = MemorySegment.ofAddress(HKEY_USERS);
                    } else {
                        return "";
                    }

                    delimiter = pathTail.indexOf('/');
                    if (delimiter != -1) {
                        currentKey = pathTail.substring(0, delimiter);
                        pathTail = pathTail.substring(delimiter + 1);
                    } else {
                        return "";
                    }
                }

                if (currentKey.equals("WOW6432Node"))
                    return appStringRecursive(parentKey, pathTail, KEY_WOW64_32KEY);

                MemorySegment keyPtr = arena.allocate(ADDRESS);
                int status = (int) _regOpenKeyExW.invokeExact(parentKey, wide(arena, currentKey), 0, KEY_READ | flags,
                        keyPtr);
                if (status == ERROR_SUCCESS) {
                    MemorySegment key = keyPtr.get(ADDRESS, 0);
                    try {
                        return appStringRecursive(key, pathTail, 0);
                    } finally {
                        int ignored = (int) _regCloseKey.invokeExact(key);
                    }
                }

                return "";
            } else {
                MemorySegment buffer = arena.allocate(JAVA_CHAR, 8192);
                MemorySegment size = arena.allocateFrom(JAVA_INT, Math.toIntExact(buffer.byteSize()));
                int status = (int) _regGetValueW.invokeExact(parentKey, MemorySegment.NULL, wide(arena, path),
                        RRF_RT_REG_SZ | RRF_RT_REG_EXPAND_SZ, MemorySegment.NULL, buffer, size);
                if (status == ERROR_SUCCESS)
                    return fromWide(buffer);

                return "";
            }
        }
    }

    // Strings are passed as UTF-16 code units, so that unpaired surrogates survive.
    private static MemorySegment wide(Arena arena, String string) {
        return arena.allocateFrom(JAVA_CHAR, (string + '\0').toCharArray());
    }

    @SuppressWarnings("restricted")
    private static String fromWide(MemorySegment string) {
        MemorySegment chars = string.reinterpret(Long.MAX_VALUE);
        StringBuilder result = new StringBuilder();
        for (long i = 0; ; i++) {
            char c = chars.getAtIndex(JAVA_CHAR, i);
            if (c == 0)
                return result.toString();
            result.append(c);
        }
    }

    @SuppressWarnings("restricted")
    private static SymbolLookup library(String name) {
        return SymbolLookup.libraryLookup(name, Arena.global());
    }

    @SuppressWarnings("restricted")
    private static MethodHandle function(SymbolLookup library, String name, FunctionDescriptor descriptor) {
        return Linker.nativeLinker().downcallHandle(library.find(name).orElseThrow(), descriptor);
    }
}
