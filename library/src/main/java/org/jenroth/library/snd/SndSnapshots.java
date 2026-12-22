package org.jenroth.library.snd;

import org.jenroth.library.snapshots.CommonSnapshots;

public final class SndSnapshots {
    private SndSnapshots() {}

    public static void reconstruct(SndEntry_MM6 src, SndEntry dst) {
        dst.name = CommonSnapshots.reconstruct(src.name);
        dst.offset = src.offset;
        dst.size = src.size;
        dst.decompressedSize = src.decompressedSize;
    }
}
