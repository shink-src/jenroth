package org.jenroth.library.vid;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.utility.memory.Blob;

/** The port of the C++ {@code vid} namespace. */
public final class Vid {
    private Vid() {}

    /**
     * @param data                          Data to check.
     * @return                              Whether {@code data} looks like a VID file.
     */
    public static boolean detect(Blob data) {
        if (data.size() < 4)
            return false;

        BinaryReader reader = BinaryReader.of(data);

        long entryCount = reader.u32();
        if (entryCount == 0)
            return false; // Empty vid file is not valid.

        long headerSize = 4 + entryCount * VidEntry_MM6.SIZE;
        if (data.size() < headerSize)
            return false;

        // Just check up to 16 entries and we're good.
        long lastOffset = 0;
        for (long i = 0, count = Math.min(entryCount, 16); i < count; i++) {
            VidEntry_MM6 entry = VidEntry_MM6.read(reader);

            if (entry.offset < headerSize)
                return false;

            if (entry.offset > data.size())
                return false;

            if (entry.offset < lastOffset)
                return false;

            lastOffset = entry.offset;
        }

        return true;
    }
}
