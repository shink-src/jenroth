package org.jenroth.library.lodformats;

import java.util.Arrays;

/** Glyph metrics and pixel offsets of a LOD font, indexed by character code. */
public final class LodFontAtlas {
    public final LodFontMetrics[] metrics = new LodFontMetrics[256];
    public final int[] offsets = new int[256];

    public LodFontAtlas() {
        Arrays.fill(metrics, new LodFontMetrics());
    }

    public LodFontAtlas copy() {
        LodFontAtlas result = new LodFontAtlas();
        System.arraycopy(metrics, 0, result.metrics, 0, metrics.length);
        System.arraycopy(offsets, 0, result.offsets, 0, offsets.length);
        return result;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof LodFontAtlas atlas
                && Arrays.equals(metrics, atlas.metrics) && Arrays.equals(offsets, atlas.offsets);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(metrics) * 31 + Arrays.hashCode(offsets);
    }
}
