package org.jenroth.utility.string;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Conversions between encoded bytes and Java strings, the port of C++ {@code txt} functions. Where C++ takes or
 * returns UTF-8, Java takes or returns a {@code String}. Single byte and Windows codepages follow the WHATWG tables,
 * as in C++.
 */
public final class Encoding {
    /**
     * @param str                           UTF-16 string to convert.
     * @return                              UTF-8 bytes, unpaired surrogates become U+FFFD.
     */
    public static byte[] utf16ToUtf8(String str) {
        return encode(str, StandardCharsets.UTF_8, "\ufffd".getBytes(StandardCharsets.UTF_8));
    }

    /**
     * @param str                           UTF-8 bytes to convert.
     * @return                              UTF-16 string, invalid sequences become U+FFFD.
     */
    public static String utf8ToUtf16(byte[] str) {
        return new String(str, StandardCharsets.UTF_8);
    }

    /**
     * Encodes a string that may contain unpaired surrogates, round-tripping through {@link #wtf8ToWtf16}.
     *
     * @param str                           WTF-16 string to convert.
     * @return                              WTF-8 bytes.
     */
    public static byte[] wtf16ToWtf8(String str) {
        ByteArrayOutputStream result = new ByteArrayOutputStream(str.length());
        str.codePoints().forEach(c -> {
            if (c < 0x80) {
                result.write(c);
            } else if (c < 0x800) {
                result.write(0xC0 | (c >> 6));
                result.write(0x80 | (c & 0x3F));
            } else if (c < 0x10000) {
                result.write(0xE0 | (c >> 12));
                result.write(0x80 | ((c >> 6) & 0x3F));
                result.write(0x80 | (c & 0x3F));
            } else {
                result.write(0xF0 | (c >> 18));
                result.write(0x80 | ((c >> 12) & 0x3F));
                result.write(0x80 | ((c >> 6) & 0x3F));
                result.write(0x80 | (c & 0x3F));
            }
        });
        return result.toByteArray();
    }

    /**
     * @param str                           WTF-8 bytes to convert. UTF-8 is valid WTF-8.
     * @return                              WTF-16 string, invalid sequences become U+FFFD.
     */
    public static String wtf8ToWtf16(byte[] str) {
        StringBuilder result = new StringBuilder(str.length);
        int i = 0;
        while (i < str.length) {
            int lead = str[i] & 0xFF;
            int length = lead < 0x80 ? 1 : lead < 0xC2 ? 0 : lead < 0xE0 ? 2 : lead < 0xF0 ? 3 : lead < 0xF5 ? 4 : 0;
            if (length == 0) {
                result.append('\ufffd');
                i++;
                continue;
            }

            int c = length == 1 ? lead : lead & (0x7F >> length);
            int consumed = 1;
            for (; consumed < length && i + consumed < str.length; consumed++) {
                int next = str[i + consumed] & 0xFF;
                int min = consumed == 1 && lead == 0xE0 ? 0xA0 : consumed == 1 && lead == 0xF0 ? 0x90 : 0x80;
                int max = consumed == 1 && lead == 0xF4 ? 0x8F : 0xBF;
                if (next < min || next > max)
                    break;
                c = (c << 6) | (next & 0x3F);
            }

            if (consumed == length) {
                result.appendCodePoint(c);
            } else {
                result.append('\ufffd');
            }
            i += consumed;
        }
        return result.toString();
    }

    /**
     * @param str                           Bytes in the source encoding.
     * @param encoding                      Source encoding, {@code ENCODING_BYTES} is treated as UTF-8.
     * @return                              Decoded string, invalid or incomplete sequences become U+FFFD.
     */
    public static String encodedToUtf8(byte[] str, TextEncoding encoding) {
        return switch (encoding) {
            case ENCODING_BYTES, ENCODING_UTF8 -> new String(str, StandardCharsets.UTF_8);
            case ENCODING_ASCII -> decodeAscii(str);
            case ENCODING_UTF16_BE -> decodeUtf16(str, true);
            case ENCODING_UTF16_LE -> decodeUtf16(str, false);
            case ENCODING_UTF32_BE -> decodeUtf32(str, true);
            case ENCODING_UTF32_LE -> decodeUtf32(str, false);
            case ENCODING_BIG5, ENCODING_EUC_KR, ENCODING_GB18030, ENCODING_SHIFT_JIS ->
                    new String(str, multiByteCharset(encoding));
            default -> SingleByteTable.of(encoding).decode(str);
        };
    }

    /**
     * @param str                           String to encode.
     * @param encoding                      Target encoding, {@code ENCODING_BYTES} is treated as UTF-8.
     * @return                              Encoded bytes. Unrepresentable characters become {@code ?} or U+FFFD.
     */
    public static byte[] utf8ToEncoded(String str, TextEncoding encoding) {
        return switch (encoding) {
            case ENCODING_BYTES, ENCODING_UTF8 -> utf16ToUtf8(str);
            case ENCODING_ASCII -> encodeAscii(str);
            case ENCODING_UTF16_BE -> encodeUtf16(str, true);
            case ENCODING_UTF16_LE -> encodeUtf16(str, false);
            case ENCODING_UTF32_BE -> encodeUtf32(str, true);
            case ENCODING_UTF32_LE -> encodeUtf32(str, false);
            case ENCODING_BIG5, ENCODING_EUC_KR, ENCODING_GB18030, ENCODING_SHIFT_JIS ->
                    encode(str, multiByteCharset(encoding), new byte[] {'?'});
            default -> SingleByteTable.of(encoding).encode(str);
        };
    }

    public static int[] encodedToUtf32(byte[] str, TextEncoding encoding) {
        return encodedToUtf8(str, encoding).codePoints().toArray();
    }

    public static byte[] utf32ToEncoded(int[] str, TextEncoding encoding) {
        StringBuilder result = new StringBuilder(str.length);
        for (int c : str)
            result.appendCodePoint(Unicode.isScalarValue(c) ? c : Unicode.REPLACEMENT_CHARACTER);
        return utf8ToEncoded(result.toString(), encoding);
    }

    /**
     * @param c                             Byte to decode.
     * @param encoding                      Source encoding.
     * @return                              Decoded code point, or U+FFFD if the byte doesn't decode into exactly one
     *                                      code point.
     */
    public static int encodedToChar32(byte c, TextEncoding encoding) {
        int[] result = encodedToUtf32(new byte[] {c}, encoding);
        return result.length == 1 ? result[0] : Unicode.REPLACEMENT_CHARACTER;
    }

    private static Charset multiByteCharset(TextEncoding encoding) {
        return Charset.forName(switch (encoding) {
            case ENCODING_BIG5 -> "Big5-HKSCS";
            case ENCODING_EUC_KR -> "x-windows-949";
            case ENCODING_GB18030 -> "GB18030";
            case ENCODING_SHIFT_JIS -> "windows-31j";
            default -> throw new AssertionError(encoding);
        });
    }

    private static byte[] encode(String str, Charset charset, byte[] replacement) {
        CharsetEncoder encoder = charset.newEncoder()
                .onMalformedInput(CodingErrorAction.REPLACE)
                .onUnmappableCharacter(CodingErrorAction.REPLACE)
                .replaceWith(replacement);
        try {
            ByteBuffer buffer = encoder.encode(CharBuffer.wrap(str));
            byte[] result = new byte[buffer.remaining()];
            buffer.get(result);
            return result;
        } catch (CharacterCodingException e) {
            throw new AssertionError(e); // Unreachable, errors are replaced.
        }
    }

    private static String decodeAscii(byte[] str) {
        char[] result = new char[str.length];
        for (int i = 0; i < str.length; i++)
            result[i] = str[i] >= 0 ? (char) str[i] : '\ufffd';
        return new String(result);
    }

    private static byte[] encodeAscii(String str) {
        return str.codePoints().map(c -> c < 0x80 ? c : '?')
                .collect(ByteArrayOutputStream::new, ByteArrayOutputStream::write,
                        (a, b) -> a.writeBytes(b.toByteArray()))
                .toByteArray();
    }

    private static String decodeUtf16(byte[] str, boolean bigEndian) {
        StringBuilder result = new StringBuilder(str.length / 2 + 1);
        int i = 0;
        for (; i + 2 <= str.length; i += 2) {
            char unit = utf16Unit(str, i, bigEndian);
            if (!Character.isSurrogate(unit)) {
                result.append(unit);
            } else if (Character.isHighSurrogate(unit) && i + 4 <= str.length
                    && Character.isLowSurrogate(utf16Unit(str, i + 2, bigEndian))) {
                result.append(unit).append(utf16Unit(str, i + 2, bigEndian));
                i += 2;
            } else {
                result.append('\ufffd');
            }
        }
        if (i < str.length)
            result.append('\ufffd');
        return result.toString();
    }

    private static char utf16Unit(byte[] str, int pos, boolean bigEndian) {
        int a = str[pos] & 0xFF;
        int b = str[pos + 1] & 0xFF;
        return (char) (bigEndian ? (a << 8) | b : (b << 8) | a);
    }

    private static byte[] encodeUtf16(String str, boolean bigEndian) {
        ByteArrayOutputStream result = new ByteArrayOutputStream(str.length() * 2);
        str.codePoints().forEach(c -> {
            for (char unit : Character.toChars(Unicode.isScalarValue(c) ? c : Unicode.REPLACEMENT_CHARACTER)) {
                result.write(bigEndian ? unit >> 8 : unit);
                result.write(bigEndian ? unit : unit >> 8);
            }
        });
        return result.toByteArray();
    }

    private static String decodeUtf32(byte[] str, boolean bigEndian) {
        StringBuilder result = new StringBuilder(str.length / 4 + 1);
        int i = 0;
        for (; i + 4 <= str.length; i += 4) {
            int c = 0;
            for (int j = 0; j < 4; j++)
                c |= (str[i + j] & 0xFF) << (8 * (bigEndian ? 3 - j : j));
            result.appendCodePoint(Unicode.isScalarValue(c) ? c : Unicode.REPLACEMENT_CHARACTER);
        }
        if (i < str.length)
            result.append('\ufffd');
        return result.toString();
    }

    private static byte[] encodeUtf32(String str, boolean bigEndian) {
        ByteArrayOutputStream result = new ByteArrayOutputStream(str.length() * 4);
        str.codePoints().forEach(codePoint -> {
            int c = Unicode.isScalarValue(codePoint) ? codePoint : Unicode.REPLACEMENT_CHARACTER;
            for (int j = 0; j < 4; j++)
                result.write(c >>> (8 * (bigEndian ? 3 - j : j)));
        });
        return result.toByteArray();
    }

    /** Lookup tables of a single byte encoding. */
    private static final class SingleByteTable {
        private static final SingleByteTable[] TABLES = new SingleByteTable[TextEncoding.values().length];
        // Bytes 0xA0 to 0xFF of ISO-8859-10, which the JDK doesn't have.
        private static final String ISO_8859_10_HIGH =
                "\u00a0\u0104\u0112\u0122\u012a\u0128\u0136\u00a7\u013b\u0110\u0160\u0166\u017d\u00ad\u016a\u014a"
                + "\u00b0\u0105\u0113\u0123\u012b\u0129\u0137\u00b7\u013c\u0111\u0161\u0167\u017e\u2015\u016b\u014b"
                + "\u0100\u00c1\u00c2\u00c3\u00c4\u00c5\u00c6\u012e\u010c\u00c9\u0118\u00cb\u0116\u00cd\u00ce\u00cf"
                + "\u00d0\u0145\u014c\u00d3\u00d4\u00d5\u00d6\u0168\u00d8\u0172\u00da\u00db\u00dc\u00dd\u00de\u00df"
                + "\u0101\u00e1\u00e2\u00e3\u00e4\u00e5\u00e6\u012f\u010d\u00e9\u0119\u00eb\u0117\u00ed\u00ee\u00ef"
                + "\u00f0\u0146\u014d\u00f3\u00f4\u00f5\u00f6\u0169\u00f8\u0173\u00fa\u00fb\u00fc\u00fd\u00fe\u0138";

        private final char[] _decode = new char[256];
        private final Map<Integer, Byte> _encode = new HashMap<>();

        static synchronized SingleByteTable of(TextEncoding encoding) {
            SingleByteTable result = TABLES[encoding.ordinal()];
            if (result == null)
                result = TABLES[encoding.ordinal()] = new SingleByteTable(encoding);
            return result;
        }

        private SingleByteTable(TextEncoding encoding) {
            if (encoding == TextEncoding.ENCODING_ISO_8859_10) {
                for (int b = 0; b < 0xA0; b++)
                    _decode[b] = (char) b;
                ISO_8859_10_HIGH.getChars(0, ISO_8859_10_HIGH.length(), _decode, 0xA0);
            } else {
                Charset charset = Charset.forName(charsetName(encoding));
                for (int b = 0; b < 256; b++) {
                    String decoded = new String(new byte[] {(byte) b}, charset);
                    _decode[b] = decoded.length() == 1 ? decoded.charAt(0) : '\ufffd';
                }
                if (charset.name().startsWith("windows-")) {
                    // Unassigned bytes in the C1 range map to the C1 controls in the WHATWG tables.
                    for (int b = 0x80; b < 0xA0; b++)
                        if (_decode[b] == '\ufffd')
                            _decode[b] = (char) b;
                }
                if (encoding == TextEncoding.ENCODING_WINDOWS_1255)
                    _decode[0xCA] = '\u05ba';
            }

            for (int b = 0; b < 256; b++)
                if (_decode[b] != '\ufffd')
                    _encode.putIfAbsent((int) _decode[b], (byte) b);
        }

        private static String charsetName(TextEncoding encoding) {
            return switch (encoding) {
                case ENCODING_IBM865 -> "IBM865";
                case ENCODING_IBM866 -> "IBM866";
                case ENCODING_KOI8_R -> "KOI8-R";
                case ENCODING_WINDOWS_1251, ENCODING_WINDOWS_1252, ENCODING_WINDOWS_1253, ENCODING_WINDOWS_1255,
                     ENCODING_WINDOWS_1256, ENCODING_WINDOWS_1257, ENCODING_WINDOWS_1258 ->
                        "windows-" + encoding.name().substring("ENCODING_WINDOWS_".length());
                default -> "ISO-8859-" + encoding.name().substring("ENCODING_ISO_8859_".length());
            };
        }

        String decode(byte[] str) {
            char[] result = new char[str.length];
            for (int i = 0; i < str.length; i++)
                result[i] = _decode[str[i] & 0xFF];
            return new String(result);
        }

        byte[] encode(String str) {
            return str.codePoints().map(c -> _encode.getOrDefault(c, (byte) '?'))
                    .collect(ByteArrayOutputStream::new, ByteArrayOutputStream::write,
                            (a, b) -> a.writeBytes(b.toByteArray()))
                    .toByteArray();
        }
    }

    private Encoding() {
    }
}
