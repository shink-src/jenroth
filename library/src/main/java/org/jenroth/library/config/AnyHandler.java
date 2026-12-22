package org.jenroth.library.config;

import java.lang.invoke.MethodType;

import org.jenroth.library.serialization.Serialization;
import org.jenroth.library.serialization.StringSerializer;

/** Type-erased serialization and comparison of config values. */
public interface AnyHandler {
    String serialize(Object value);

    Object deserialize(String value);

    boolean equals(Object l, Object r);

    Class<?> type();

    /**
     * @param type                          Value type, which must have a serializer registered in
     *                                      {@link Serialization}.
     */
    static <T> AnyHandler forType(Class<T> type) {
        @SuppressWarnings("unchecked")
        Class<T> boxed = (Class<T>) MethodType.methodType(type).wrap().returnType();
        StringSerializer<T> serializer = Serialization.serializer(boxed);

        return new AnyHandler() {
            @Override
            public String serialize(Object value) {
                return serializer.serialize(boxed.cast(value));
            }

            @Override
            public Object deserialize(String value) {
                return serializer.deserialize(value);
            }

            @Override
            public boolean equals(Object l, Object r) {
                // Floating point values compare like in C++, where NaN != NaN and 0.0 == -0.0.
                if (l instanceof Float x && r instanceof Float y)
                    return x.floatValue() == y.floatValue();
                if (l instanceof Double x && r instanceof Double y)
                    return x.doubleValue() == y.doubleValue();
                return l.equals(r);
            }

            @Override
            public Class<?> type() {
                return boxed;
            }
        };
    }
}
