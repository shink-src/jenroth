package org.jenroth.library.serialization;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.jenroth.utility.OeException;

/**
 * Lexical serialization of values by their class, the port of the C++ {@code toString} and {@code fromString<T>}
 * function objects.
 *
 * <p>The built-in types of {@link CommonSerialization} are always registered. Other types register their serializers
 * in a static initializer, e.g. enums through {@link EnumSerializer.Builder#register()}. The class is initialized
 * before the serializer is looked up, so no explicit initialization is needed.
 *
 * <p>Note that {@link org.jenroth.utility.Flags} have to be serialized through a {@link FlagsSerializer}.
 */
public final class Serialization {
    private static final Map<Class<?>, StringSerializer<?>> _serializers = new ConcurrentHashMap<>();

    static {
        put(Boolean.class, boolean.class, CommonSerialization.BOOL);
        put(Short.class, short.class, CommonSerialization.SHORT);
        put(Integer.class, int.class, CommonSerialization.INT);
        put(Long.class, long.class, CommonSerialization.LONG_LONG);
        put(Float.class, float.class, CommonSerialization.FLOAT);
        put(Double.class, double.class, CommonSerialization.DOUBLE);
        _serializers.put(String.class, CommonSerialization.STRING);
    }

    private Serialization() {}

    private static <T> void put(Class<T> boxed, Class<T> primitive, StringSerializer<T> serializer) {
        _serializers.put(boxed, serializer);
        _serializers.put(primitive, serializer);
    }

    /**
     * @param type                          Type to register the serializer for.
     * @param serializer                    Serializer, which must be the only one registered for {@code type}.
     */
    public static <T> void register(Class<T> type, StringSerializer<T> serializer) {
        StringSerializer<?> previous = _serializers.putIfAbsent(type, serializer);
        assert previous == null : "Serializer for " + type.getName() + " is already registered";
    }

    /**
     * @return                              Serializer registered for {@code type}.
     * @throws OeException                  If there is none.
     */
    @SuppressWarnings("unchecked")
    public static <T> StringSerializer<T> serializer(Class<T> type) {
        StringSerializer<?> result = _serializers.get(type);
        if (result == null) {
            try {
                Class.forName(type.getName(), true, type.getClassLoader());
            } catch (ClassNotFoundException e) {
                throw new OeException(e, "Cannot initialize class {}", type.getName());
            }
            result = _serializers.get(type);
        }
        if (result == null)
            throw new OeException("No string serialization is registered for type {}", type.getName());
        return (StringSerializer<T>) result;
    }

    public static <T> Optional<String> trySerialize(T value) {
        return serializerFor(value).trySerialize(value);
    }

    public static <T> Optional<T> tryDeserialize(Class<T> type, String string) {
        return serializer(type).tryDeserialize(string);
    }

    /**
     * @throws OeException                  If {@code value} can't be serialized.
     */
    public static <T> String toString(T value) {
        return serializerFor(value).serialize(value);
    }

    /**
     * @throws OeException                  If {@code string} doesn't represent a value of {@code type}.
     */
    public static <T> T fromString(Class<T> type, String string) {
        return serializer(type).deserialize(string);
    }

    @SuppressWarnings("unchecked")
    private static <T> StringSerializer<T> serializerFor(T value) {
        Class<?> type = value instanceof Enum<?> constant ? constant.getDeclaringClass() : value.getClass();
        return (StringSerializer<T>) serializer(type);
    }
}
