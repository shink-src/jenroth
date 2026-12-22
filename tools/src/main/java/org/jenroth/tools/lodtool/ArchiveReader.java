package org.jenroth.tools.lodtool;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import org.jenroth.library.lod.LodOpenFlag;
import org.jenroth.library.lod.LodReader;
import org.jenroth.library.magic.Magic;
import org.jenroth.library.snd.SndReader;
import org.jenroth.library.vid.VidReader;
import org.jenroth.utility.Flags;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;

public interface ArchiveReader {
    Blob read(String filename);

    List<String> ls();

    /**
     * @param data                          Contents of a LOD, VID or SND archive.
     * @return                              Reader for the archive.
     * @throws OeException                  If {@code data} is not an archive.
     */
    static ArchiveReader createArchiveReader(Blob data) {
        switch (Magic.magic(data)) {
            case MAGIC_LOD: {
                LodReader reader = new LodReader(data, Flags.of(LodOpenFlag.LOD_ALLOW_DUPLICATES));
                return of(reader::read, reader::ls);
            }
            case MAGIC_VID: {
                VidReader reader = new VidReader(data);
                return of(reader::read, reader::ls);
            }
            case MAGIC_SND: {
                SndReader reader = new SndReader(data);
                return of(reader::read, reader::ls);
            }
            default:
                throw new OeException("File '{}' is not a LOD, VID or SND archive", data.displayPath());
        }
    }

    private static ArchiveReader of(Function<String, Blob> read, Supplier<List<String>> ls) {
        return new ArchiveReader() {
            @Override
            public Blob read(String filename) {
                return read.apply(filename);
            }

            @Override
            public List<String> ls() {
                return ls.get();
            }
        };
    }
}
