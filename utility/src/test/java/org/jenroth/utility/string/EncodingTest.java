package org.jenroth.utility.string;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.jenroth.utility.string.TextEncoding.*;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.Segment;

class EncodingTest {
    private static byte[] bytes(int... values) {
        byte[] result = new byte[values.length];
        for (int i = 0; i < values.length; i++)
            result[i] = (byte) values[i];
        return result;
    }

    // Java takes UTF-8 input as a String.
    private static byte[] encodedFromUtf8(byte[] utf8, TextEncoding encoding) {
        return Encoding.utf8ToEncoded(Encoding.utf8ToUtf16(utf8), encoding);
    }

    private static void checkBothWays(TextEncoding encoding, String text, int... encoded) {
        assertEquals(text, Encoding.encodedToUtf8(bytes(encoded), encoding));
        assertArrayEquals(bytes(encoded), Encoding.utf8ToEncoded(text, encoding));
    }

    private static void checkUnmappable(TextEncoding encoding, String text) {
        assertArrayEquals(bytes('?'), Encoding.utf8ToEncoded(text, encoding));
    }

    private static void checkDecode(TextEncoding encoding, String text, int... encoded) {
        assertEquals(text, Encoding.encodedToUtf8(bytes(encoded), encoding));
    }

    @Test
    void Utf16InvalidUtf8() {
        assertEquals("\ufffd(", Encoding.utf8ToUtf16(bytes(0xc3, 0x28)));
    }

    @Test
    void Utf16Invalid() {
        // \uDC00 is an unpaired surrogate, and UTF-8 can't represent it.
        assertArrayEquals(bytes(0xef, 0xbf, 0xbd, '('), Encoding.utf16ToUtf8("\udc00("));
    }

    @Test
    void Wtf8RoundTripExhaustive() {
        // Every char round-trips.
        StringBuilder str = new StringBuilder(0x10000);
        for (int i = 0; i <= 0xFFFF; i++)
            str.append((char) i);

        assertEquals(str.toString(), Encoding.wtf8ToWtf16(Encoding.wtf16ToWtf8(str.toString())));
    }

    @Test
    void Wtf8TrailingLeadSurrogate() {
        // Nothing follows a lead surrogate at the end of the input, and the decoder used to call that an incomplete
        // sequence instead of encoding it.
        assertArrayEquals(bytes(0xed, 0xa0, 0x80), Encoding.wtf16ToWtf8("\ud800"));
        assertEquals("lol\ud800", Encoding.wtf8ToWtf16(Encoding.wtf16ToWtf8("lol\ud800")));
    }

    @Test
    void Wtf8RoundTripSurrogatePairs() {
        // lead/lead, lead/trail, trail/lead and trail/trail - only the 2nd is a valid pair, and all round-trip.
        for (int i = 0xD800; i <= 0xDFFF; i++) {
            for (int j : new int[] {0xD800, 0xDBFF, 0xDC00, 0xDFFF}) {
                String str = new String(new char[] {(char) i, (char) j});
                assertEquals(str, Encoding.wtf8ToWtf16(Encoding.wtf16ToWtf8(str)), i + ", " + j);

                str = new String(new char[] {(char) j, (char) i});
                assertEquals(str, Encoding.wtf8ToWtf16(Encoding.wtf16ToWtf8(str)), j + ", " + i);
            }
        }
    }

    @Test
    void Wtf8AgreesWithUtf8() {
        // Valid UTF-8 is also valid WTF-8, encoded exactly the same way, in both directions.
        assertArrayEquals(Encoding.utf16ToUtf8("lol"), Encoding.wtf16ToWtf8("lol"));
        assertArrayEquals(Encoding.utf16ToUtf8("\u043b"), Encoding.wtf16ToWtf8("\u043b"));
        assertEquals(Encoding.utf8ToUtf16(bytes('l', 'o', 'l')), Encoding.wtf8ToWtf16(bytes('l', 'o', 'l')));
        // The BOM is a valid code point, not an error.
        assertArrayEquals(bytes(0xef, 0xbb, 0xbf), Encoding.wtf16ToWtf8("\ufeff"));

        // A pair is a single astral code point, so it encodes the same way in both.
        assertArrayEquals(Encoding.utf16ToUtf8("\ud83d\ude00"), Encoding.wtf16ToWtf8("\ud83d\ude00"));
        assertArrayEquals(bytes(0xf0, 0x9f, 0x98, 0x80), Encoding.wtf16ToWtf8("\ud83d\ude00"));
        assertEquals("\ud83d\ude00", Encoding.wtf8ToWtf16(bytes(0xf0, 0x9f, 0x98, 0x80)));

        // An unpaired surrogate is encoded like any other code point in that range, which is just what UTF-8 forbids.
        assertArrayEquals(bytes(0xed, 0xa0, 0x80), Encoding.wtf16ToWtf8("\ud800"));
        assertArrayEquals(bytes(0xed, 0xb0, 0x80), Encoding.wtf16ToWtf8("\udc00"));
        assertArrayEquals(bytes(0xef, 0xbf, 0xbd), Encoding.utf16ToUtf8("\udc00"));
        assertEquals("\ufffd", Encoding.utf8ToUtf16(bytes(0xed, 0xb0, 0x80)));
    }

    @Test
    void Utf16Empty() {
        assertEquals("", Encoding.utf8ToUtf16(bytes()));
        assertArrayEquals(bytes(), Encoding.utf16ToUtf8(""));
    }

    @Test
    void Utf16Substring() {
        // Test that transcoding a substring (part of a longer string) works correctly.
        String substring = "Hello, World!".substring(0, 5); // "Hello"
        assertEquals("Hello", Encoding.utf8ToUtf16(Encoding.utf16ToUtf8(substring)));
        assertArrayEquals(bytes('H', 'e', 'l', 'l', 'o'), Encoding.utf16ToUtf8(substring));
    }

    @Test
    void Ascii() {
        String ascii = "Hello, World!";
        byte[] asciiBytes = Encoding.utf16ToUtf8(ascii);
        assertEquals(ascii, Encoding.encodedToUtf8(asciiBytes, ENCODING_ASCII));
        assertArrayEquals(asciiBytes, Encoding.utf8ToEncoded(ascii, ENCODING_ASCII));

        // Non-ASCII characters should be replaced with '?'
        checkUnmappable(ENCODING_ASCII, "\u00e4");
        checkUnmappable(ENCODING_ASCII, "\u4e2d");

        // Invalid ASCII bytes (>= 0x80) should produce replacement character
        checkDecode(ENCODING_ASCII, "\ufffd", 0x80);
    }

    @Test
    void Utf8Roundtrip() {
        String utf8 = "Hello, \u00e4\u00f6\u00fc!";
        byte[] utf8Bytes = bytes('H', 'e', 'l', 'l', 'o', ',', ' ', 0xc3, 0xa4, 0xc3, 0xb6, 0xc3, 0xbc, '!');
        assertEquals(utf8, Encoding.encodedToUtf8(utf8Bytes, ENCODING_UTF8));
        assertArrayEquals(utf8Bytes, Encoding.utf8ToEncoded(utf8, ENCODING_UTF8));

        // Invalid UTF-8 sequences should produce replacement character
        checkDecode(ENCODING_UTF8, "\ufffd(", 0xc3, 0x28);
    }

    @Test
    void Utf16BE() {
        checkBothWays(ENCODING_UTF16_BE, "Hi", 0x00, 0x48, 0x00, 0x69);

        // Unpaired high surrogate (0xD800) should produce replacement character
        checkDecode(ENCODING_UTF16_BE, "\ufffdA", 0xd8, 0x00, 0x00, 0x41);

        // Truncated UTF-8 -> UTF-16 BE should produce replacement character
        assertArrayEquals(bytes(0xff, 0xfd), encodedFromUtf8(bytes(0xe4, 0xb8), ENCODING_UTF16_BE));
    }

    @Test
    void Utf16LE() {
        checkBothWays(ENCODING_UTF16_LE, "Hi", 0x48, 0x00, 0x69, 0x00);

        // Unpaired high surrogate (0xD800) should produce replacement character
        checkDecode(ENCODING_UTF16_LE, "\ufffdA", 0x00, 0xd8, 0x41, 0x00);

        // Truncated UTF-8 -> UTF-16 LE should produce replacement character
        assertArrayEquals(bytes(0xfd, 0xff), encodedFromUtf8(bytes(0xe4, 0xb8), ENCODING_UTF16_LE));
    }

    @Test
    void Utf32BE() {
        checkBothWays(ENCODING_UTF32_BE, "A", 0x00, 0x00, 0x00, 0x41);

        // Surrogate code point (0xD800) followed by valid 'A' (0x41)
        checkDecode(ENCODING_UTF32_BE, "\ufffdA", 0x00, 0x00, 0xd8, 0x00, 0x00, 0x00, 0x00, 0x41);

        // Truncated UTF-8 -> UTF-32 BE should produce replacement character
        assertArrayEquals(bytes(0x00, 0x00, 0xff, 0xfd), encodedFromUtf8(bytes(0xe4, 0xb8), ENCODING_UTF32_BE));
    }

    @Test
    void Utf32LE() {
        checkBothWays(ENCODING_UTF32_LE, "A", 0x41, 0x00, 0x00, 0x00);

        // Surrogate code point (0xD800) followed by valid 'A' (0x41)
        checkDecode(ENCODING_UTF32_LE, "\ufffdA", 0x00, 0xd8, 0x00, 0x00, 0x41, 0x00, 0x00, 0x00);

        // Truncated UTF-8 -> UTF-32 LE should produce replacement character
        assertArrayEquals(bytes(0xfd, 0xff, 0x00, 0x00), encodedFromUtf8(bytes(0xe4, 0xb8), ENCODING_UTF32_LE));
    }

    @Test
    void Iso8859_1() {
        checkBothWays(ENCODING_ISO_8859_1, "\u00e4\u00f6\u00fc", 0xe4, 0xf6, 0xfc);

        // Characters outside ISO-8859-1 (U+0100+) should be replaced with '?'
        checkUnmappable(ENCODING_ISO_8859_1, "\u0105");
        checkUnmappable(ENCODING_ISO_8859_1, "\u4e2d");
    }

    @Test
    void Iso8859_2() {
        checkBothWays(ENCODING_ISO_8859_2, "\u0105", 0xb1);
        checkUnmappable(ENCODING_ISO_8859_2, "\u0430");
        checkUnmappable(ENCODING_ISO_8859_2, "\u4e2d");
    }

    @Test
    void Iso8859_3() {
        checkBothWays(ENCODING_ISO_8859_3, "\u0125", 0xb6);
        checkUnmappable(ENCODING_ISO_8859_3, "\u0430");
        checkUnmappable(ENCODING_ISO_8859_3, "\u4e2d");
    }

    @Test
    void Iso8859_4() {
        checkBothWays(ENCODING_ISO_8859_4, "\u0157", 0xb3);
        checkUnmappable(ENCODING_ISO_8859_4, "\u0430");
        checkUnmappable(ENCODING_ISO_8859_4, "\u4e2d");
    }

    @Test
    void Iso8859_5() {
        checkBothWays(ENCODING_ISO_8859_5, "\u0430", 0xd0);
        checkUnmappable(ENCODING_ISO_8859_5, "\u0105");
        checkUnmappable(ENCODING_ISO_8859_5, "\u4e2d");
    }

    @Test
    void Iso8859_6() {
        checkBothWays(ENCODING_ISO_8859_6, "\u0621", 0xc1);
        checkUnmappable(ENCODING_ISO_8859_6, "\u0430");
        checkUnmappable(ENCODING_ISO_8859_6, "\u4e2d");
    }

    @Test
    void Iso8859_7() {
        checkBothWays(ENCODING_ISO_8859_7, "\u03b1", 0xe1);
        checkUnmappable(ENCODING_ISO_8859_7, "\u0430");
        checkUnmappable(ENCODING_ISO_8859_7, "\u4e2d");
    }

    @Test
    void Iso8859_8() {
        checkBothWays(ENCODING_ISO_8859_8, "\u05d0", 0xe0);
        checkUnmappable(ENCODING_ISO_8859_8, "\u0430");
        checkUnmappable(ENCODING_ISO_8859_8, "\u4e2d");
    }

    @Test
    void Iso8859_10() {
        checkBothWays(ENCODING_ISO_8859_10, "\u014b", 0xbf);
        checkUnmappable(ENCODING_ISO_8859_10, "\u0430");
        checkUnmappable(ENCODING_ISO_8859_10, "\u4e2d");
    }

    @Test
    void Iso8859_13() {
        checkBothWays(ENCODING_ISO_8859_13, "\u0161", 0xf0);
        checkUnmappable(ENCODING_ISO_8859_13, "\u0430");
        checkUnmappable(ENCODING_ISO_8859_13, "\u4e2d");
    }

    @Test
    void Iso8859_15() {
        checkBothWays(ENCODING_ISO_8859_15, "\u20ac", 0xa4);
        checkUnmappable(ENCODING_ISO_8859_15, "\u0430");
        checkUnmappable(ENCODING_ISO_8859_15, "\u4e2d");
    }

    @Test
    void Iso8859_16() {
        checkBothWays(ENCODING_ISO_8859_16, "\u20ac", 0xa4);
        checkUnmappable(ENCODING_ISO_8859_16, "\u0430");
        checkUnmappable(ENCODING_ISO_8859_16, "\u4e2d");
    }

    @Test
    void Windows1251() {
        checkBothWays(ENCODING_WINDOWS_1251, "\u0430\u0431\u0432", 0xe0, 0xe1, 0xe2);
        checkUnmappable(ENCODING_WINDOWS_1251, "\u03b1");
        checkUnmappable(ENCODING_WINDOWS_1251, "\u4e2d");

        // Undefined byte 0x98 maps to the C1 control U+0098 both ways, as on Windows
        checkBothWays(ENCODING_WINDOWS_1251, "\u0098", 0x98);
        checkUnmappable(ENCODING_WINDOWS_1251, "\uffff");
    }

    @Test
    void Windows1252() {
        checkBothWays(ENCODING_WINDOWS_1252, "\u20ac", 0x80);
        checkUnmappable(ENCODING_WINDOWS_1252, "\u0430");
        checkUnmappable(ENCODING_WINDOWS_1252, "\u4e2d");
    }

    @Test
    void Windows1253() {
        checkBothWays(ENCODING_WINDOWS_1253, "\u03b1", 0xe1);
        checkUnmappable(ENCODING_WINDOWS_1253, "\u0430");
        checkUnmappable(ENCODING_WINDOWS_1253, "\u4e2d");

        // Unassigned byte 0x81 maps to the C1 control U+0081 both ways, as in the WHATWG index
        checkBothWays(ENCODING_WINDOWS_1253, "\u0081", 0x81);

        // Undefined byte 0xAA decodes into the replacement character
        checkDecode(ENCODING_WINDOWS_1253, "\ufffd", 0xaa);
        checkUnmappable(ENCODING_WINDOWS_1253, "\uffff");
    }

    @Test
    void Windows1255() {
        checkBothWays(ENCODING_WINDOWS_1255, "\u05d0", 0xe0);
        checkUnmappable(ENCODING_WINDOWS_1255, "\u0430");
        checkUnmappable(ENCODING_WINDOWS_1255, "\u4e2d");

        // 0xCA is U+05BA (Hebrew point holam haser for vav) both ways, as in the WHATWG index
        checkBothWays(ENCODING_WINDOWS_1255, "\u05ba", 0xca);

        // Unassigned byte 0x8A maps to the C1 control U+008A both ways, as in the WHATWG index
        checkBothWays(ENCODING_WINDOWS_1255, "\u008a", 0x8a);

        // Undefined byte 0xD9 decodes into the replacement character
        checkDecode(ENCODING_WINDOWS_1255, "\ufffd", 0xd9);
    }

    @Test
    void Windows1256() {
        checkBothWays(ENCODING_WINDOWS_1256, "\u0621", 0xc1);
        checkUnmappable(ENCODING_WINDOWS_1256, "\u0430");
        checkUnmappable(ENCODING_WINDOWS_1256, "\u4e2d");
    }

    @Test
    void Windows1257() {
        checkBothWays(ENCODING_WINDOWS_1257, "\u0105", 0xe0);
        checkUnmappable(ENCODING_WINDOWS_1257, "\u0430");
        checkUnmappable(ENCODING_WINDOWS_1257, "\u4e2d");

        // Unassigned byte 0x98 maps to the C1 control U+0098 both ways, as in the WHATWG index
        checkBothWays(ENCODING_WINDOWS_1257, "\u0098", 0x98);

        // Undefined byte 0xA1 decodes into the replacement character
        checkDecode(ENCODING_WINDOWS_1257, "\ufffd", 0xa1);
    }

    @Test
    void Windows1258() {
        checkBothWays(ENCODING_WINDOWS_1258, "\u00c0", 0xc0);
        checkUnmappable(ENCODING_WINDOWS_1258, "\u0430");
        checkUnmappable(ENCODING_WINDOWS_1258, "\u4e2d");

        // Unassigned byte 0x8A maps to the C1 control U+008A both ways, as in the WHATWG index
        checkBothWays(ENCODING_WINDOWS_1258, "\u008a", 0x8a);
    }

    @Test
    void Ibm865() {
        checkBothWays(ENCODING_IBM865, "\u00c7\u00fc\u00e9\u00e2\u00e4\u00e0\u00e5\u00e7\u00e6\u00c6",
                0x80, 0x81, 0x82, 0x83, 0x84, 0x85, 0x86, 0x87, 0x91, 0x92);
        checkUnmappable(ENCODING_IBM865, "\u0430");
        checkUnmappable(ENCODING_IBM865, "\u4e2d");
    }

    @Test
    void Ibm866() {
        checkBothWays(ENCODING_IBM866, "\u0430\u0431\u0432", 0xa0, 0xa1, 0xa2);
        checkUnmappable(ENCODING_IBM866, "\u03b1");
        checkUnmappable(ENCODING_IBM866, "\u4e2d");
    }

    @Test
    void Big5() {
        checkBothWays(ENCODING_BIG5, "\u4e2d", 0xa4, 0xa4);
        checkUnmappable(ENCODING_BIG5, "\u0627");

        // Truncated multi-byte sequence should produce replacement character
        checkDecode(ENCODING_BIG5, "\ufffd", 0xa4);
    }

    @Test
    void EucKr() {
        checkBothWays(ENCODING_EUC_KR, "\uac00", 0xb0, 0xa1);
        checkUnmappable(ENCODING_EUC_KR, "\u0627");

        // Truncated multi-byte sequence should produce replacement character
        checkDecode(ENCODING_EUC_KR, "\ufffd", 0xb0);
    }

    @Test
    void Gb18030() {
        checkBothWays(ENCODING_GB18030, "\u4e2d", 0xd6, 0xd0);

        // GB18030 can encode all Unicode characters (unlike other CJK encodings)
        checkBothWays(ENCODING_GB18030, "\u0430", 0xa7, 0xd1);

        // Arabic: U+0627 -> 4-byte sequence in GB18030
        byte[] arabicGb = Encoding.utf8ToEncoded("\u0627", ENCODING_GB18030);
        assertEquals("\u0627", Encoding.encodedToUtf8(arabicGb, ENCODING_GB18030)); // Roundtrip

        // Truncated GB18030 -> UTF-8 should produce replacement character
        checkDecode(ENCODING_GB18030, "\ufffd", 0xd6); // Truncated 2-byte
        checkDecode(ENCODING_GB18030, "\ufffd", 0x81, 0x30); // Truncated 4-byte (after byte 2)
        checkDecode(ENCODING_GB18030, "\ufffd", 0x81, 0x30, 0x81); // Truncated 4-byte (after byte 3)

        // Truncated UTF-8 -> GB18030 should produce replacement character
        // GB18030 encodes U+FFFD as 0x84 0x31 0xA4 0x37
        assertArrayEquals(bytes(0x84, 0x31, 0xa4, 0x37), encodedFromUtf8(bytes(0xe4, 0xb8), ENCODING_GB18030));
    }

    @Test
    void ShiftJis() {
        checkBothWays(ENCODING_SHIFT_JIS, "\u3042", 0x82, 0xa0);
        checkUnmappable(ENCODING_SHIFT_JIS, "\u0627");

        // Truncated multi-byte sequence should produce replacement character
        checkDecode(ENCODING_SHIFT_JIS, "\ufffd", 0x82);
    }

    @Test
    void Koi8r() {
        checkBothWays(ENCODING_KOI8_R, "\u0430\u0431\u0432", 0xc1, 0xc2, 0xd7);
        checkUnmappable(ENCODING_KOI8_R, "\u03b1");
        checkUnmappable(ENCODING_KOI8_R, "\u4e2d");
    }

    @Test
    void EmptyEncodedStrings() {
        // Test empty strings for all supported encodings.
        for (TextEncoding encoding : Segment.of(ENCODING_FIRST, ENCODING_LAST)) {
            assertEquals("", Encoding.encodedToUtf8(bytes(), encoding), "encoding: " + encoding);
            assertArrayEquals(bytes(), Encoding.utf8ToEncoded("", encoding), "encoding: " + encoding);
        }
    }

    @Test
    void AsciiSubset() {
        // ASCII subset (0x00-0x7F) should be preserved in all single-byte and CJK encodings.
        // UTF-16/UTF-32 excluded as they use different byte representations.
        String ascii = "Hello123";
        byte[] asciiBytes = Encoding.utf16ToUtf8(ascii);
        for (TextEncoding encoding : Segment.of(ENCODING_FIRST, ENCODING_LAST)) {
            if (encoding == ENCODING_UTF16_BE || encoding == ENCODING_UTF16_LE
                    || encoding == ENCODING_UTF32_BE || encoding == ENCODING_UTF32_LE)
                continue;
            assertEquals(ascii, Encoding.encodedToUtf8(asciiBytes, encoding), "encoding: " + encoding);
        }
    }

    @Test
    void StackSize() throws InterruptedException {
        AtomicReference<String> result = new AtomicReference<>();
        Thread thread = new Thread(() -> result.set(Encoding.encodedToUtf8(bytes('1', '2', '3'), ENCODING_ASCII)));
        thread.start();
        thread.join();
        assertEquals("123", result.get());
    }

    @Test
    void Iso8859UnmappedByteTerminates() {
        // ISO-8859-3 (Latin-3) has undefined byte positions, e.g. 0xA5. Decoding such a byte must terminate with a
        // replacement character, not loop forever.
        checkDecode(ENCODING_ISO_8859_3, "\ufffd", 0xa5);
        assertEquals(Unicode.REPLACEMENT_CHARACTER, Encoding.encodedToChar32((byte) 0xa5, ENCODING_ISO_8859_3));

        // A byte just below the hole still decodes fine.
        assertEquals(0x00A3, Encoding.encodedToChar32((byte) 0xa3, ENCODING_ISO_8859_3)); // POUND SIGN, mapped.
    }

    @Test
    void Utf8InvalidLeadByteTerminates() {
        // 0xF5-0xFF are byte values that only ever start out-of-range or malformed UTF-8 sequences. Decoding one must
        // terminate with a replacement character.
        checkDecode(ENCODING_UTF8, "\ufffd", 0xf5);
        assertEquals(Unicode.REPLACEMENT_CHARACTER, Encoding.encodedToChar32((byte) 0xf5, ENCODING_UTF8));
        assertEquals(Unicode.REPLACEMENT_CHARACTER, Encoding.encodedToChar32((byte) 0xff, ENCODING_UTF8));

        // A valid ASCII byte after the bad one is still decoded.
        checkDecode(ENCODING_UTF8, "\ufffdA", 0xf5, 'A');
    }

    @Test
    void SingleByteEncodingsDecodeEveryByte() {
        // Decoding a single byte must yield exactly one code point - the character, or U+FFFD if the byte is unmapped -
        // and give the same result through both decode entry points.
        TextEncoding[] singleByteEncodings = {
            ENCODING_ASCII,
            ENCODING_ISO_8859_1, ENCODING_ISO_8859_2, ENCODING_ISO_8859_3, ENCODING_ISO_8859_4,
            ENCODING_ISO_8859_5, ENCODING_ISO_8859_6, ENCODING_ISO_8859_7, ENCODING_ISO_8859_8,
            ENCODING_ISO_8859_10, ENCODING_ISO_8859_13, ENCODING_ISO_8859_15, ENCODING_ISO_8859_16,
            ENCODING_WINDOWS_1251, ENCODING_WINDOWS_1252, ENCODING_WINDOWS_1253, ENCODING_WINDOWS_1255,
            ENCODING_WINDOWS_1256, ENCODING_WINDOWS_1257, ENCODING_WINDOWS_1258,
            ENCODING_IBM865, ENCODING_IBM866, ENCODING_KOI8_R,
        };
        for (TextEncoding encoding : singleByteEncodings) {
            for (int b = 0; b < 256; b++) {
                int[] utf32 = Encoding.encodedToUtf32(bytes(b), encoding);
                assertEquals(1, utf32.length, "encoding " + encoding + ", byte " + b);
                assertEquals(utf32[0], Encoding.encodedToChar32((byte) b, encoding),
                        "encoding " + encoding + ", byte " + b);
            }
        }
    }
}
