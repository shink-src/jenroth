package org.jenroth.library.image;

import java.util.Arrays;

import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

/**
 * A 2d image of 8-bit pixels, C++ {@code Image<uint8_t>}. Used for grayscale and palette indexed images. An image with
 * zero width or height holds no pixels and has a size of {@code 0x0}.
 *
 * <p>There's no separate view type, images are passed by reference.
 */
public final class GrayscaleImage {
    private static final byte[] NO_PIXELS = new byte[0];

    private int width = 0;
    private int height = 0;
    private byte[] pixels = NO_PIXELS;

    public GrayscaleImage() {}

    private GrayscaleImage(int width, int height, byte[] pixels) {
        this.width = width;
        this.height = height;
        this.pixels = pixels;
    }

    /**
     * @param width                     Required image width.
     * @param height                    Required image height.
     * @return                          Image of given size, to be filled by the caller. If width or height is zero,
     *                                  then returns an empty image.
     */
    public static GrayscaleImage uninitialized(int width, int height) {
        assert width >= 0 && height >= 0;
        if (width == 0 || height == 0)
            return new GrayscaleImage();
        return new GrayscaleImage(width, height, new byte[Math.multiplyExact(width, height)]);
    }

    public static GrayscaleImage uninitialized(Sizei size) {
        return uninitialized(size.w(), size.h());
    }

    public static GrayscaleImage solid(int color, int width, int height) {
        GrayscaleImage result = uninitialized(width, height);
        result.fill(color);
        return result;
    }

    public static GrayscaleImage solid(int color, Sizei size) {
        return solid(color, size.w(), size.h());
    }

    /**
     * @param pixels                    Row-major pixels, at least {@code width * height} of them.
     * @param width                     Pixel buffer width.
     * @param height                    Pixel buffer height.
     * @return                          Image containing a copy of the provided pixel buffer.
     */
    public static GrayscaleImage copy(byte[] pixels, int width, int height) {
        GrayscaleImage result = uninitialized(width, height);
        System.arraycopy(pixels, 0, result.pixels, 0, result.pixels.length);
        return result;
    }

    public static GrayscaleImage copy(byte[] pixels, Sizei size) {
        return copy(pixels, size.w(), size.h());
    }

    public static GrayscaleImage copy(GrayscaleImage other) {
        return copy(other.pixels, other.width, other.height);
    }

    /**
     * @return                          The row-major pixel array of this image, pixels are unsigned. Writes go through
     *                                  to the image.
     */
    public byte[] pixels() {
        return pixels;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public Sizei size() {
        return new Sizei(width, height);
    }

    public Recti geometry() {
        return new Recti(0, 0, width, height);
    }

    /**
     * @return                          Index in {@link #pixels()} of the first pixel of row {@code y}.
     */
    public int rowOffset(int y) {
        assert y >= 0 && y < height;
        return y * width;
    }

    public int get(int x, int y) {
        assert x >= 0 && x < width;
        return pixels[rowOffset(y) + x] & 0xFF;
    }

    public int get(Vec2i point) {
        return get(point.x(), point.y());
    }

    public void set(int x, int y, int color) {
        assert x >= 0 && x < width;
        pixels[rowOffset(y) + x] = (byte) color;
    }

    public void set(Vec2i point, int color) {
        set(point.x(), point.y(), color);
    }

    public boolean isEmpty() {
        return pixels.length == 0;
    }

    public void reset() {
        width = 0;
        height = 0;
        pixels = NO_PIXELS;
    }

    public void fill(int color) {
        Arrays.fill(pixels, (byte) color);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof GrayscaleImage image
                && width == image.width && height == image.height && Arrays.equals(pixels, image.pixels);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(pixels);
    }

    @Override
    public String toString() {
        return "GrayscaleImage[" + width + "x" + height + "]";
    }
}
