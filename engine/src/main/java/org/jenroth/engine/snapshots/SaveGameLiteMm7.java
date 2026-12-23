package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BlobSerialization;
import org.jenroth.library.lod.LodOpenFlag;
import org.jenroth.library.lod.LodReader;
import org.jenroth.utility.memory.Blob;

/**
 * The parts of a savegame file that the save/load menu shows.
 */
public final class SaveGameLiteMm7 {
    public SaveGameHeaderMm7 header = new SaveGameHeaderMm7();
    public Blob thumbnail = new Blob();

    public static SaveGameLiteMm7 deserialize(Blob src) {
        SaveGameLiteMm7 result = new SaveGameLiteMm7();
        try (LodReader lodReader = new LodReader(src, LodOpenFlag.LOD_ALLOW_DUPLICATES)) {
            result.header = BlobSerialization.deserialize(lodReader.read("header.bin"), SaveGameHeaderMm7::read);
            result.thumbnail = lodReader.read("image.pcx");
        }
        return result;
    }
}
