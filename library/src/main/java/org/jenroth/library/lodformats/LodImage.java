package org.jenroth.library.lodformats;

import org.jenroth.library.image.GrayscaleImage;
import org.jenroth.library.image.Palette;

public final class LodImage {
    public GrayscaleImage image = new GrayscaleImage();
    public Palette palette = new Palette();

    /**
     * Supposedly means that zero palette entry should be treated as transparent. This, however, is not respected by the
     * LOD data. We have icons that have no transparency but have this flag set to {@code true}, and icons that have
     * transparency that have this flag set to {@code false}.
     */
    public boolean zeroIsTransparent = false;

    public LodImage copy() {
        LodImage result = new LodImage();
        result.image = GrayscaleImage.copy(image);
        result.palette = palette.copy();
        result.zeroIsTransparent = zeroIsTransparent;
        return result;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof LodImage lodImage && image.equals(lodImage.image) && palette.equals(lodImage.palette)
                && zeroIsTransparent == lodImage.zeroIsTransparent;
    }

    @Override
    public int hashCode() {
        return (image.hashCode() * 31 + palette.hashCode()) * 31 + Boolean.hashCode(zeroIsTransparent);
    }
}
