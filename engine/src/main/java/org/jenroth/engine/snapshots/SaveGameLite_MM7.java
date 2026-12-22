package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BlobSerialization;
import org.jenroth.library.lod.LodOpenFlag;
import org.jenroth.library.lod.LodReader;
import org.jenroth.utility.memory.Blob;

/**
 * The parts of a savegame file that the save/load menu shows.
 */
public final class SaveGameLite_MM7 {
    public SaveGameHeader_MM7 header = new SaveGameHeader_MM7();
    public Blob thumbnail = new Blob();

    public static SaveGameLite_MM7 deserialize(Blob src) {
        SaveGameLite_MM7 result = new SaveGameLite_MM7();
        try (LodReader lodReader = new LodReader(src, LodOpenFlag.LOD_ALLOW_DUPLICATES)) {
            result.header = BlobSerialization.deserialize(lodReader.read("header.bin"), SaveGameHeader_MM7::read);
            result.thumbnail = lodReader.read("image.pcx");
        }
        return result;
    }
}
