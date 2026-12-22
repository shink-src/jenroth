package org.jenroth.library.serialization;

import org.jenroth.utility.OeException;

public final class SerializationExceptions {
    private SerializationExceptions() {}

    public static OeException enumSerializationError(long value, String typeName, boolean isFlags) {
        return new OeException("Cannot serialize provided {} value `{}` of type {} to string",
                isFlags ? "flags" : "enum", value, typeName);
    }

    public static OeException deserializationError(String value, String typeName) {
        return new OeException("Cannot deserialize '{}' as type {}", value, typeName);
    }

    public static OeException notANumberError(String value) {
        return new OeException("'{}' is not a number", value);
    }

    public static OeException outOfRangeError(String value, String typeName) {
        return new OeException("'{}' does not fit in the range of {}", value, typeName);
    }
}
