package org.jenroth.library.serialization;

import java.util.Optional;
import java.util.function.Function;

/**
 * Lexical serialization of one type, the port of the C++ {@code serialize} / {@code trySerialize} /
 * {@code deserialize} / {@code tryDeserialize} function set.
 *
 * @param <T>                               Serialized type.
 */
public interface StringSerializer<T> {
    /**
     * @return                              String form of {@code value}, or an empty optional if it has none.
     */
    Optional<String> trySerialize(T value);

    /**
     * @return                              Value represented by {@code string}, or an empty optional if there is none.
     */
    Optional<T> tryDeserialize(String string);

    /**
     * @return                              C++ name of the type, as used in error messages.
     */
    String typeName();

    /**
     * @throws org.jenroth.utility.OeException   If {@code value} can't be serialized.
     */
    String serialize(T value);

    /**
     * @throws org.jenroth.utility.OeException   If {@code string} doesn't represent a value.
     */
    default T deserialize(String string) {
        return tryDeserialize(string).orElseThrow(
                () -> SerializationExceptions.deserializationError(string, typeName()));
    }

    /**
     * @param typeName                      C++ name of the type.
     * @param trySerialize                  Serialization function.
     * @param tryDeserialize                Deserialization function.
     * @return                              Serializer made of the two functions, for types that serialize every value.
     */
    static <T> StringSerializer<T> of(String typeName, Function<T, String> serialize,
                                      Function<String, Optional<T>> tryDeserialize) {
        return new StringSerializer<>() {
            @Override
            public Optional<String> trySerialize(T value) {
                return Optional.of(serialize.apply(value));
            }

            @Override
            public String serialize(T value) {
                return serialize.apply(value);
            }

            @Override
            public Optional<T> tryDeserialize(String string) {
                return tryDeserialize.apply(string);
            }

            @Override
            public String typeName() {
                return typeName;
            }
        };
    }
}
