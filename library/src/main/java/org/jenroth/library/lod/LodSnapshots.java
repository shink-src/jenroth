package org.jenroth.library.lod;

import java.util.Arrays;

import org.jenroth.library.snapshots.CommonSnapshots;

public final class LodSnapshots {
    private LodSnapshots() {}

    public static void snapshot(LodHeader src, LodHeaderMm6 dst) {
        CommonSnapshots.snapshot(src.signature, dst.signature);
        CommonSnapshots.snapshot(src.version, dst.version);
        CommonSnapshots.snapshot(src.description, dst.description);
        dst.size = 100;
        dst.unk_0 = 0;
        dst.numDirectories = src.numDirectories & 0xFFFFFFFFL;
        Arrays.fill(dst.unk_1, (byte) 0);
    }

    public static void reconstruct(LodHeaderMm6 src, LodHeader dst) {
        dst.signature = CommonSnapshots.reconstruct(src.signature);
        dst.version = CommonSnapshots.reconstruct(src.version);
        dst.description = CommonSnapshots.reconstruct(src.description);
        dst.numDirectories = src.numDirectories;
    }

    public static void snapshot(LodEntry src, LodEntryMm6 dst) {
        CommonSnapshots.snapshot(src.name, dst.name);
        dst.dataOffset = src.dataOffset & 0xFFFFFFFFL;
        dst.dataSize = src.dataSize & 0xFFFFFFFFL;
        dst.unk_0 = 0;
        dst.numItems = (int) (src.numItems & 0xFFFF);
        dst.priority = 0;
    }

    public static void reconstruct(LodEntryMm6 src, LodEntry dst) {
        dst.name = CommonSnapshots.reconstruct(src.name);
        dst.dataOffset = src.dataOffset;
        dst.dataSize = src.dataSize;
        dst.numItems = src.numItems;
    }

    public static void snapshot(LodEntry src, LodFileEntryMm8 dst) {
        assert src.numItems == 0; // Only for file entries.

        CommonSnapshots.snapshot(src.name, dst.name);
        dst.dataOffset = src.dataOffset & 0xFFFFFFFFL;
        dst.dataSize = src.dataSize & 0xFFFFFFFFL;
        dst.unk_0 = 0;
    }

    public static void reconstruct(LodFileEntryMm8 src, LodEntry dst) {
        dst.name = CommonSnapshots.reconstruct(src.name);
        dst.dataOffset = src.dataOffset;
        dst.dataSize = src.dataSize;
        dst.numItems = 0;
    }

    public static int fileEntrySize(LodVersion version) {
        return switch (version) {
            case LOD_VERSION_MM6, LOD_VERSION_MM6_GAME, LOD_VERSION_MM7 -> LodEntryMm6.SIZE;
            case LOD_VERSION_MM8 -> LodFileEntryMm8.SIZE;
        };
    }
}
