package org.jenroth.library.serialization;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;

import org.jenroth.utility.IntEnum;

/**
 * Enum to string serialization, the port of {@code MM_DEFINE_ENUM_SERIALIZATION_FUNCTIONS} and of
 * {@code MM_DEFINE_ENUM_MAGIC_SERIALIZATION_FUNCTIONS}.
 *
 * <p>The enum that owns the names registers them in a static field, so that {@link Serialization} finds them:
 * <pre>{@code
 * public static final EnumSerializer<Key> SERIALIZER = EnumSerializer.builder(Key.class, CASE_INSENSITIVE)
 *         .add(CapsLock, "Caps Lock")
 *         .add(CapsLock, "CapsLock") // Alternative string, used only for deserialization.
 *         .register();
 * }</pre>
 *
 * <p>Names can repeat values, in which case the first one is used for serialization. Flags of the enum are serialized
 * through {@link #flags(String)}.
 *
 * @param <E>                               Serialized enum.
 */
public final class EnumSerializer<E extends IntEnum> implements StringSerializer<E> {
    private final Class<E> type;
    private final EnumSerializationTable table;
    private final Map<Long, E> enumByValue;

    private EnumSerializer(Class<E> type, EnumSerializationTable table, Map<Long, E> enumByValue) {
        this.type = type;
        this.table = table;
        this.enumByValue = enumByValue;
    }

    public static <E extends IntEnum> Builder<E> builder(Class<E> type, CaseSensitivity caseSensitivity) {
        return new Builder<>(type, caseSensitivity);
    }

    /**
     * Serializer that uses the names of the enum constants, like the C++ {@code magic_enum} one does. Constants whose
     * values are outside of {@code [-256, 255]} and aliases of earlier constants aren't serializable.
     *
     * @param type                          Enum class.
     * @return                              Registered serializer.
     */
    public static <E extends Enum<E> & IntEnum> EnumSerializer<E> magic(Class<E> type) {
        Builder<E> builder = builder(type, CaseSensitivity.CASE_SENSITIVE);
        for (E constant : type.getEnumConstants()) {
            int value = constant.value();
            if (value >= -256 && value <= 255 && !builder.enumByValue.containsKey((long) value))
                builder.add(constant, constant.name());
        }
        return builder.register();
    }

    @Override
    public Optional<String> trySerialize(E value) {
        return table.trySerialize(value.value());
    }

    @Override
    public String serialize(E value) {
        return trySerialize(value).orElseThrow(
                () -> SerializationExceptions.enumSerializationError(value.value(), typeName(), false));
    }

    @Override
    public Optional<E> tryDeserialize(String string) {
        OptionalLong value = table.tryDeserialize(string);
        return value.isEmpty() ? Optional.empty() : Optional.of(enumByValue.get(value.getAsLong()));
    }

    @Override
    public String typeName() {
        return type.getSimpleName();
    }

    public boolean isUsableWithFlags() {
        return table.isUsableWithFlags();
    }

    /**
     * @param typeName                      C++ name of the flags type, used in error messages.
     * @return                              Serializer for flags of this enum, the port of
     *                                      {@code MM_DEFINE_FLAGS_SERIALIZATION_FUNCTIONS}.
     */
    public FlagsSerializer<E> flags(String typeName) {
        assert isUsableWithFlags();
        return new FlagsSerializer<>(typeName, table);
    }

    public static final class Builder<E extends IntEnum> {
        private final Class<E> type;
        private final EnumSerializationTable table;
        private final Map<Long, E> enumByValue = new HashMap<>();

        private Builder(Class<E> type, CaseSensitivity caseSensitivity) {
            this.type = type;
            table = new EnumSerializationTable(caseSensitivity);
        }

        public Builder<E> add(E value, String name) {
            enumByValue.putIfAbsent((long) value.value(), value);
            table.insert(value.value(), name);
            return this;
        }

        /**
         * @return                          Serializer that isn't known to {@link Serialization}.
         */
        public EnumSerializer<E> build() {
            table.polish();
            return new EnumSerializer<>(type, table, Map.copyOf(enumByValue));
        }

        /**
         * @return                          Serializer that is registered in {@link Serialization} for the enum class.
         */
        public EnumSerializer<E> register() {
            EnumSerializer<E> result = build();
            Serialization.register(type, result);
            return result;
        }
    }
}
