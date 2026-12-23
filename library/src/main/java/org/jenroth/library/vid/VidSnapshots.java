package org.jenroth.library.vid;

import org.jenroth.library.snapshots.CommonSnapshots;

public final class VidSnapshots {
    private VidSnapshots() {}

    public static VidEntry reconstruct(VidEntryMm6 src) {
        return new VidEntry(CommonSnapshots.reconstruct(src.name), src.offset);
    }
}
