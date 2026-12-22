package org.jenroth.library.lod;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.serialization.Serialization;
import org.jenroth.utility.memory.Blob;

/** The port of the C++ {@code lod} namespace. */
public final class Lod {
    private Lod() {}

    public static boolean detect(Blob data) {
        if (data.size() < LodHeader_MM6.SIZE + LodEntry_MM6.SIZE) // Header + directory entry.
            return false;

        LodHeader header = new LodHeader();
        LodSnapshots.reconstruct(LodHeader_MM6.read(BinaryReader.of(data)), header);

        if (!header.signature.equals("LOD"))
            return false;

        if (Serialization.tryDeserialize(LodVersion.class, header.version).isEmpty())
            return false;

        // While LOD structure itself support multiple directories, all LOD files associated with
        // vanilla MM6/7/8 games use a single directory.
        if (header.numDirectories != 1)
            return false;

        return true;
    }
}
