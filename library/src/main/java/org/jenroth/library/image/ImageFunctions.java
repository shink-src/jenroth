package org.jenroth.library.image;

public final class ImageFunctions {
    private ImageFunctions() {}

    public static RgbaImage makeRgbaImage(GrayscaleImage indexedImage, Palette palette) {
        if (indexedImage.isEmpty())
            return new RgbaImage();

        RgbaImage result = RgbaImage.uninitialized(indexedImage.width(), indexedImage.height());
        byte[] srcPixels = indexedImage.pixels();
        int[] dstPixels = result.pixels();

        for (int i = 0; i < srcPixels.length; i++)
            dstPixels[i] = palette.colors[srcPixels[i] & 0xFF].c32();

        return result;
    }

    public static RgbaImage flipVertically(RgbaImage image) {
        if (image.isEmpty())
            return new RgbaImage();

        RgbaImage result = RgbaImage.uninitialized(image.width(), image.height());
        for (int y = 0, h = image.height(); y < h; y++)
            System.arraycopy(image.pixels(), image.rowOffset(y), result.pixels(), result.rowOffset(h - y - 1),
                    image.width());
        return result;
    }
}
