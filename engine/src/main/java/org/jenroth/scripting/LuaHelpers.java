package org.jenroth.scripting;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.jenroth.utility.IntEnum;
import org.jenroth.utility.OeException;

import party.iroiro.luajava.JFunction;
import party.iroiro.luajava.Lua;

/**
 * Exposes Java to Lua, the part that {@code sol2} plays in C++.
 *
 * <p>Functions report errors by throwing, and the message becomes the Lua error.
 */
final class LuaHelpers {
    private LuaHelpers() {}

    static void pushFunction(Lua lua, JFunction function) {
        lua.push((JFunction) state -> {
            try {
                return function.__call(state);
            } catch (RuntimeException e) {
                state.push(e.getMessage() != null ? e.getMessage() : e.toString());
                return -1; // Raises the string on top of the stack as a Lua error.
            }
        });
    }

    /** Sets {@code table[name]} to {@code function}, where the table is on top of the stack. */
    static void setFunction(Lua lua, String name, JFunction function) {
        pushFunction(lua, function);
        lua.setField(-2, name);
    }

    static void setInteger(Lua lua, String name, long value) {
        lua.push(value);
        lua.setField(-2, name);
    }

    /**
     * Sets {@code table[name]} to an enum table, where the table is on top of the stack.
     *
     * @param lua                           Lua state.
     * @param name                          Name of the enum table.
     * @param entries                       Alternating keys and values, values are {@link IntEnum}s or {@link Integer}s.
     */
    static void setEnum(Lua lua, String name, Object... entries) {
        pushEnum(lua, entries);
        lua.setField(-2, name);
    }

    /**
     * Same as {@link #setEnum}, but scripts can't modify the resulting table.
     *
     * @param lua                           Lua state.
     * @param name                          Name of the enum table.
     * @param entries                       Alternating keys and values, values are {@link IntEnum}s or {@link Integer}s.
     */
    static void setReadOnlyEnum(Lua lua, String name, Object... entries) {
        lua.newTable(); // The proxy that scripts see.
        lua.newTable(); // Its metatable.
        pushEnum(lua, entries);
        lua.setField(-2, "__index");
        setFunction(lua, "__newindex", state -> {
            throw new OeException("cannot modify the elements of an enumeration table");
        });
        lua.setMetatable(-2);
        lua.setField(-2, name);
    }

    private static void pushEnum(Lua lua, Object... entries) {
        assert entries.length % 2 == 0;

        lua.createTable(0, entries.length / 2);
        for (int i = 0; i < entries.length; i += 2) {
            Object value = entries[i + 1];
            setInteger(lua, (String) entries[i], value instanceof IntEnum e ? e.value() : (Integer) value);
        }
    }

    /**
     * @param cls                           Class with {@code int} constants.
     * @param name                          Name of the constant.
     * @return                              Value of the constant.
     */
    static int constant(Class<?> cls, String name) {
        try {
            Field field = cls.getField(name);
            return field.getInt(null);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new OeException("No constant '{}' in {}", name, cls.getName());
        }
    }

    /** Compiles {@code chunk} and pushes the resulting function onto the stack. */
    static void load(Lua lua, byte[] chunk, String chunkName) {
        ByteBuffer buffer = ByteBuffer.allocateDirect(chunk.length).put(chunk).flip();
        lua.load(buffer, chunkName);
    }

    static long checkInteger(Lua lua, int index) {
        return (long) checkNumber(lua, index);
    }

    static double checkNumber(Lua lua, int index) {
        if (lua.type(index) != Lua.LuaType.NUMBER)
            throw typeError(lua, index, "number");
        return lua.toNumber(index);
    }

    static float checkFloat(Lua lua, int index) {
        return (float) checkNumber(lua, index);
    }

    static boolean checkBoolean(Lua lua, int index) {
        if (lua.type(index) != Lua.LuaType.BOOLEAN)
            throw typeError(lua, index, "boolean");
        return lua.toBoolean(index);
    }

    static String checkString(Lua lua, int index) {
        return new String(checkBytes(lua, index), StandardCharsets.UTF_8);
    }

    /** Same as {@link #checkString}, but returns the raw bytes, embedded zeros included. */
    static byte[] checkBytes(Lua lua, int index) {
        Lua.LuaType type = lua.type(index);
        if (type != Lua.LuaType.STRING && type != Lua.LuaType.NUMBER)
            throw typeError(lua, index, "string");

        // toBuffer converts numbers in place, so work on a copy.
        lua.pushValue(index);
        ByteBuffer buffer = lua.toBuffer(-1);
        byte[] result = new byte[buffer.remaining()];
        buffer.get(result);
        lua.pop(1);
        return result;
    }

    static void checkTable(Lua lua, int index) {
        if (!lua.isTable(index))
            throw typeError(lua, index, "table");
    }

    private static OeException typeError(Lua lua, int index, String expected) {
        Lua.LuaType type = lua.type(index);
        String got = type == null ? "no value" : type.name().toLowerCase(Locale.ROOT);
        return new OeException("bad argument #{}: {} expected, got {}", index, expected, got);
    }
}
