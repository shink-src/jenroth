package org.jenroth.library.binary;

import static org.jenroth.library.binary.BinaryExceptions.throwBinarySerializationLeftoverDataError;

import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;
import org.jenroth.utility.streams.InputStream;

public final class BlobSerialization {
    private BlobSerialization() {}

    public static Blob serialize(BinaryWritable src) {
        Blob[] result = new Blob[1];
        try (BlobOutputStream stream = new BlobOutputStream(blob -> result[0] = blob)) {
            src.write(new BinaryWriter(stream));
        }
        return result[0];
    }

    /** Reads one value that takes up the whole blob. */
    public static <T> T deserialize(Blob src, BinaryReadable<T> type) {
        BinaryReader reader = BinaryReader.of(src);
        T result = type.read(reader);
        InputStream stream = reader.stream();
        if (stream.position() != stream.size())
            throwBinarySerializationLeftoverDataError(stream.position(), stream.size() - stream.position(),
                    result.getClass().getSimpleName());
        return result;
    }
}
