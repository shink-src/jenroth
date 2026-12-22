package org.jenroth.library.image;

import java.util.Arrays;

import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

/**
 * A 2d image of RGBA pixels, C++ {@code Image<Color>}. Pixels are stored row by row as {@link Color#c32()} values.
 * An image with zero width or height holds no pixels and has a size of {@code 0x0}.
 *
 * <p>There's no separate view type, images are passed by reference.
 */
public final class RgbaImage {
    private static final int[] NO_PIXELS = new int[0];

    private int width = 0;
    private int height = 0;
    private int[] pixels = NO_PIXELS;

    public RgbaImage() {}

    private RgbaImage(int width, int height, int[] pixels) {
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
    public static RgbaImage uninitialized(int width, int height) {
        assert width >= 0 && height >= 0;
        if (width == 0 || height == 0)
            return new RgbaImage();
        return new RgbaImage(width, height, new int[Math.multiplyExact(width, height)]);
    }

    public static RgbaImage uninitialized(Sizei size) {
        return uninitialized(size.w(), size.h());
    }

    public static RgbaImage solid(Color color, int width, int height) {
        RgbaImage result = uninitialized(width, height);
        result.fill(color);
        return result;
    }

    public static RgbaImage solid(Color color, Sizei size) {
        return solid(color, size.w(), size.h());
    }

    /**
     * @param pixels                    Row-major pixels as {@link Color#c32()} values, at least
     *                                  {@code width * height} of them.
     * @param width                     Pixel buffer width.
     * @param height                    Pixel buffer height.
     * @return                          Image containing a copy of the provided pixel buffer.
     */
    public static RgbaImage copy(int[] pixels, int width, int height) {
        RgbaImage result = uninitialized(width, height);
        System.arraycopy(pixels, 0, result.pixels, 0, result.pixels.length);
        return result;
    }

    public static RgbaImage copy(int[] pixels, Sizei size) {
        return copy(pixels, size.w(), size.h());
    }

    public static RgbaImage copy(Color[] pixels, int width, int height) {
        RgbaImage result = uninitialized(width, height);
        for (int i = 0; i < result.pixels.length; i++)
            result.pixels[i] = pixels[i].c32();
        return result;
    }

    public static RgbaImage copy(RgbaImage other) {
        return copy(other.pixels, other.width, other.height);
    }

    /**
     * @return                          The row-major pixel array of this image as {@link Color#c32()} values. Writes
     *                                  go through to the image.
     */
    public int[] pixels() {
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

    public Color get(int x, int y) {
        assert x >= 0 && x < width;
        return Color.fromC32(pixels[rowOffset(y) + x]);
    }

    public Color get(Vec2i point) {
        return get(point.x(), point.y());
    }

    public void set(int x, int y, Color color) {
        assert x >= 0 && x < width;
        pixels[rowOffset(y) + x] = color.c32();
    }

    public void set(Vec2i point, Color color) {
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

    public void fill(Color color) {
        Arrays.fill(pixels, color.c32());
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RgbaImage image
                && width == image.width && height == image.height && Arrays.equals(pixels, image.pixels);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(pixels);
    }

    @Override
    public String toString() {
        return "RgbaImage[" + width + "x" + height + "]";
    }
}
