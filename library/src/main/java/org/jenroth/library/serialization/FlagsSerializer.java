package org.jenroth.library.serialization;

import java.util.Optional;
import java.util.OptionalLong;

import org.jenroth.utility.Flags;
import org.jenroth.utility.IntEnum;

/**
 * Serialization of {@link Flags}, created through {@link EnumSerializer#flags(String)}. Flags types aren't distinct at
 * runtime, so {@link Serialization} can't find these on its own.
 *
 * @param <E>                               Enum of the flag bits.
 */
public final class FlagsSerializer<E extends IntEnum> implements StringSerializer<Flags<E>> {
    private final String typeName;
    private final EnumSerializationTable table;

    FlagsSerializer(String typeName, EnumSerializationTable table) {
        this.typeName = typeName;
        this.table = table;
    }

    @Override
    public Optional<String> trySerialize(Flags<E> value) {
        return table.trySerializeFlags(value.value());
    }

    @Override
    public String serialize(Flags<E> value) {
        return trySerialize(value).orElseThrow(
                () -> SerializationExceptions.enumSerializationError(value.value(), typeName, true));
    }

    @Override
    public Optional<Flags<E>> tryDeserialize(String string) {
        OptionalLong value = table.tryDeserializeFlags(string);
        return value.isEmpty() ? Optional.empty() : Optional.of(Flags.fromValue((int) value.getAsLong()));
    }

    @Override
    public String typeName() {
        return typeName;
    }
}
