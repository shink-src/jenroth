package org.jenroth.library.color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.library.color.ColorTable.colorTable;

import org.junit.jupiter.api.Test;
import org.jenroth.library.serialization.Serialization;
import org.jenroth.utility.string.Format;

class ColorTest {
    @Test
    void tags() {
        assertThrows(Exception.class, () -> Format.format("{}", colorTable.Anakiwa.tag()));
        assertThrows(Exception.class, () -> Format.format("{:}", colorTable.Anakiwa.tag()));
        assertThrows(Exception.class, () -> Format.format("{: }", colorTable.Anakiwa.tag()));
        assertThrows(Exception.class, () -> Format.format("{:_}", colorTable.Anakiwa.tag()));
        assertThrows(Exception.class, () -> Format.format("{:!}", colorTable.Anakiwa.tag()));
        assertThrows(Exception.class, () -> Format.format("{::", colorTable.Anakiwa.tag()));

        assertEquals("\f65535", Format.format("{::}", colorTable.White.tag()));
        assertEquals("\f00000", Format.format("{::}", colorTable.Black.tag()));
        assertEquals("\f00031", Format.format("{::}", colorTable.Blue.tag()));
    }

    @Test
    void deserializeRGB() {
        // Valid RGB colors
        assertDeserializes(new Color(0, 0, 0), "#000000");
        assertDeserializes(new Color(255, 255, 255), "#ffffff");
        assertDeserializes(new Color(255, 255, 255), "#FFFFFF");
        assertDeserializes(new Color(255, 0, 255), "#ff00ff");
        assertDeserializes(new Color(0x12, 0x34, 0x56), "#123456");
    }

    @Test
    void deserializeRGBA() {
        // Valid RGBA colors
        assertDeserializes(new Color(0, 0, 0, 0), "#00000000");
        assertDeserializes(new Color(255, 255, 255, 255), "#ffffffff");
        assertDeserializes(new Color(255, 255, 255, 255), "#FFFFFFFF");
        assertDeserializes(new Color(255, 0, 255, 128), "#ff00ff80");
        assertDeserializes(new Color(0x12, 0x34, 0x56, 0x78), "#12345678");
    }

    @Test
    void deserializeInvalid() {
        // Empty string
        assertInvalid("");

        // Missing #
        assertInvalid("ffffff");
        assertInvalid("ffffffff");

        // Wrong length
        assertInvalid("#");
        assertInvalid("#f");
        assertInvalid("#ff");
        assertInvalid("#fff");
        assertInvalid("#ffff");
        assertInvalid("#fffff");
        assertInvalid("#fffffff");
        assertInvalid("#fffffffff");

        // Invalid hex characters
        assertInvalid("#gggggg");
        assertInvalid("#12345g");
        assertInvalid("#1234567g");
        assertInvalid("#zzzzzz");

        // Special characters
        assertInvalid("#12-456");
        assertInvalid("#12 456");
    }

    @Test
    void colorfToColorClamping() {
        // Normal in-range values should convert correctly.
        assertEquals(new Color(0, 0, 0, 0), new Colorf(0.0f, 0.0f, 0.0f, 0.0f).toColor());
        assertEquals(new Color(255, 255, 255, 255), new Colorf(1.0f, 1.0f, 1.0f, 1.0f).toColor());
        assertEquals(new Color(128, 128, 128, 128), new Colorf(0.5f, 0.5f, 0.5f, 0.5f).toColor());

        // Values slightly above 1.0 should clamp to 255.
        Color above = new Colorf(1.1f, 1.01f, 1.001f, 2.0f).toColor();
        assertEquals(255, above.r());
        assertEquals(255, above.g());
        assertEquals(255, above.b());
        assertEquals(255, above.a());

        // Negative values should clamp to 0.
        Color below = new Colorf(-0.1f, -1.0f, -0.001f, -0.5f).toColor();
        assertEquals(0, below.r());
        assertEquals(0, below.g());
        assertEquals(0, below.b());
        assertEquals(0, below.a());
    }

    @Test
    void serializeDeserializeRoundTrip() {
        // RGB color (alpha = 255)
        Color rgb = new Color(0x12, 0x34, 0x56);
        assertDeserializes(rgb, Color.SERIALIZER.trySerialize(rgb).orElseThrow());

        // RGBA color (alpha != 255)
        Color rgba = new Color(0x12, 0x34, 0x56, 0x78);
        assertDeserializes(rgba, Color.SERIALIZER.trySerialize(rgba).orElseThrow());
    }

    @Test
    void serialization() {
        Color red = new Color(255, 0, 0, 255);
        Color green = new Color(0, 255, 0, 255);
        Color blue = new Color(0, 0, 255, 255);
        Color white = new Color(255, 255, 255, 255);
        Color gray = new Color(128, 128, 128, 255);
        Color transparentGray = new Color(128, 128, 128, 128);
        Color black = new Color(0, 0, 0, 255);
        Color invisibleBlack = new Color(0, 0, 0, 0);

        assertEquals("#ff0000", Serialization.toString(red));
        assertEquals("#00ff00", Serialization.toString(green));
        assertEquals("#0000ff", Serialization.toString(blue));
        assertEquals("#ffffff", Serialization.toString(white));
        assertEquals("#808080", Serialization.toString(gray));
        assertEquals("#80808080", Serialization.toString(transparentGray));
        assertEquals("#000000", Serialization.toString(black));
        assertEquals("#00000000", Serialization.toString(invisibleBlack));

        assertEquals(red, fromString("#ff0000"));
        assertEquals(red, fromString("#ff0000ff"));
        assertEquals(green, fromString(Serialization.toString(green)));
        assertEquals(blue, fromString(Serialization.toString(blue)));
        assertEquals(white, fromString(Serialization.toString(white)));
        assertEquals(gray, fromString(Serialization.toString(gray)));
        assertEquals(transparentGray, fromString(Serialization.toString(transparentGray)));
        assertEquals(black, fromString(Serialization.toString(black)));
        assertEquals(invisibleBlack, fromString(Serialization.toString(invisibleBlack)));

        // assertThrows(Exception.class, () -> fromString("0xffccffccff"));
        assertThrows(Exception.class, () -> fromString("0xfcf"));
        assertThrows(Exception.class, () -> fromString("red"));
        assertThrows(Exception.class, () -> fromString(""));
        assertThrows(Exception.class, () -> fromString(";"));
        assertThrows(Exception.class, () -> fromString("="));
        assertThrows(Exception.class, () -> fromString("."));
        assertThrows(Exception.class, () -> fromString("3.14"));
        assertThrows(Exception.class, () -> fromString("-1"));
        assertThrows(Exception.class, () -> fromString("i"));
    }

    private static Color fromString(String string) {
        return Serialization.fromString(Color.class, string);
    }

    private static void assertDeserializes(Color expected, String string) {
        assertTrue(Color.SERIALIZER.tryDeserialize(string).isPresent(), string);
        assertEquals(expected, Color.SERIALIZER.tryDeserialize(string).orElseThrow(), string);
    }

    private static void assertInvalid(String string) {
        assertFalse(Color.SERIALIZER.tryDeserialize(string).isPresent(), string);
    }
}
