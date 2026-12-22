package org.jenroth.library.snd;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.utility.memory.Blob;

/** The port of the C++ {@code snd} namespace. */
public final class Snd {
    private Snd() {}

    public static boolean detect(Blob data) {
        if (data.size() < 4)
            return false;

        BinaryReader reader = BinaryReader.of(data);

        long entryCount = reader.u32();
        if (entryCount == 0)
            return false; // Empty snd file is not valid.

        long headerSize = 4 + entryCount * SndEntry_MM6.SIZE;
        if (data.size() < headerSize)
            return false;

        // Just check up to 16 entries and we're good.
        for (long i = 0, count = Math.min(entryCount, 16); i < count; i++) {
            SndEntry_MM6 entry = SndEntry_MM6.read(reader);

            if (entry.offset < headerSize)
                return false;

            if (entry.offset + entry.size > data.size())
                return false;

            // For compressed entries, zlib's max compression ratio is 1032:1, so anything beyond that is clearly
            // garbage. See https://zlib.net/zlib_tech.html.
            if (entry.size != 0 && entry.decompressedSize > entry.size * 1032)
                return false;
        }

        return true;
    }
}
