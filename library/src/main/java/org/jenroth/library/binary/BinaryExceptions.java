package org.jenroth.library.binary;

import org.jenroth.utility.OeException;

public final class BinaryExceptions {
    private BinaryExceptions() {}

    public static void throwBinarySerializationNoMoreDataError(long bytesRead, long bytesExpected, String typeName) {
        throw new OeException("Could not read '{}' from binary stream: expected {} bytes, got only {}", typeName,
                bytesExpected, bytesRead);
    }

    public static void throwBinarySerializationLeftoverDataError(long bytesRead, long bytesLeft, String typeName) {
        throw new OeException("Unexpected data left in binary stream after reading '{}': {} bytes read, {} bytes left",
                typeName, bytesRead, bytesLeft);
    }
}
