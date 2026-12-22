package org.jenroth.library.color;

import java.util.Optional;

import org.jenroth.library.serialization.Serialization;
import org.jenroth.library.serialization.StringSerializer;
import org.jenroth.utility.string.Format;

/**
 * Color in A8B8G8R8 format. Components are in [0, 255].
 */
public record Color(int r, int g, int b, int a) {
    /**
     * Serializes as {@code #rrggbb}, or as {@code #rrggbbaa} if the color isn't opaque.
     */
    public static final StringSerializer<Color> SERIALIZER =
            StringSerializer.of("Color", Color::serialize, Color::deserialize);

    static {
        Serialization.register(Color.class, SERIALIZER);
    }

    public Color {
        r &= 0xFF;
        g &= 0xFF;
        b &= 0xFF;
        a &= 0xFF;
    }

    public Color(int r, int g, int b) {
        this(r, g, b, 255);
    }

    public Color() {
        this(0, 0, 0, 0);
    }

    public static Color fromC16(int color) {
        return new Color((((color & 0xFFFF) >> 11) & 31) * 8, ((color >> 5) & 63) * 4, (color & 31) * 8);
    }

    public static Color fromC32(int color) {
        return new Color(color, color >>> 8, color >>> 16, color >>> 24);
    }

    public int c16() {
        return (b >> (8 - 5)) | (0x7E0 & (g << (6 + 5 - 8))) | (0xF800 & (r << (6 + 5 + 5 - 8)));
    }

    public int c32() {
        return r | (g << 8) | (b << 16) | (a << 24);
    }

    public Colorf toColorf() {
        return new Colorf(r / 255.0f, g / 255.0f, b / 255.0f, a / 255.0f);
    }

    public HsvColorf toHsvColorf() {
        return toColorf().toHsvColorf();
    }

    /**
     * Returns a tag that can be used in {@link Format#format} calls to print out a color introducer.
     *
     * <p>For example:
     * <pre>{@code
     * String s = Format.format("{::}{}{::} more text", new Color(255, 255, 255).tag(), "text", new Color().tag());
     * }</pre>
     *
     * <p>The code above sets {@code s} to {@code "\f65535text\f00000 more text"}.
     *
     * <p>The only supported format specifier for color tags is {@code "{::}"}. This is done intentionally so that the
     * user won't accidentally mix up color introducers with other format arguments.
     */
    public ColorTag tag() {
        return new ColorTag(this);
    }

    public Color withR(int newR) {
        return new Color(newR, g, b, a);
    }

    public Color withG(int newG) {
        return new Color(r, newG, b, a);
    }

    public Color withB(int newB) {
        return new Color(r, g, newB, a);
    }

    public Color withA(int newA) {
        return new Color(r, g, b, newA);
    }

    private static String serialize(Color color) {
        if (color.a != 255)
            return Format.format("#{:02x}{:02x}{:02x}{:02x}", color.r, color.g, color.b, color.a);
        return Format.format("#{:02x}{:02x}{:02x}", color.r, color.g, color.b);
    }

    private static Optional<Color> deserialize(String string) {
        if (string.isEmpty() || string.charAt(0) != '#')
            return Optional.empty();

        if (string.length() != 7 && string.length() != 9) // #RRGGBB or #RRGGBBAA.
            return Optional.empty();

        int r = parseByte(string.charAt(1), string.charAt(2));
        int g = parseByte(string.charAt(3), string.charAt(4));
        int b = parseByte(string.charAt(5), string.charAt(6));
        int a = string.length() == 9 ? parseByte(string.charAt(7), string.charAt(8)) : 255;
        if (r < 0 || g < 0 || b < 0 || a < 0)
            return Optional.empty();
        return Optional.of(new Color(r, g, b, a));
    }

    private static int parseHex(char c) {
        if (c >= '0' && c <= '9') return c - '0';
        if (c >= 'a' && c <= 'f') return c - 'a' + 10;
        if (c >= 'A' && c <= 'F') return c - 'A' + 10;
        return -1;
    }

    private static int parseByte(char hi, char lo) {
        int h = parseHex(hi);
        int l = parseHex(lo);
        if (h < 0 || l < 0) return -1;
        return (h << 4) | l;
    }
}
