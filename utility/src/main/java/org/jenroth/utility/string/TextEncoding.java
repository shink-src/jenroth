package org.jenroth.utility.string;

import org.jenroth.utility.IntEnum;

public enum TextEncoding implements IntEnum {
    ENCODING_BYTES(0), // Not-a-text = passthrough encoding.

    ENCODING_ASCII(1),

    // Unicode.
    ENCODING_UTF8(2),
    ENCODING_UTF16_BE(3),
    ENCODING_UTF16_LE(4),
    ENCODING_UTF32_BE(5),
    ENCODING_UTF32_LE(6),

    // ISO-8859 family.
    ENCODING_ISO_8859_1(7),
    ENCODING_ISO_8859_2(8),
    ENCODING_ISO_8859_3(9),
    ENCODING_ISO_8859_4(10),
    ENCODING_ISO_8859_5(11),
    ENCODING_ISO_8859_6(12),
    ENCODING_ISO_8859_7(13),
    ENCODING_ISO_8859_8(14),
    ENCODING_ISO_8859_10(15),
    ENCODING_ISO_8859_13(16),
    ENCODING_ISO_8859_15(17),
    ENCODING_ISO_8859_16(18),

    // Windows codepages.
    ENCODING_WINDOWS_1251(19),
    ENCODING_WINDOWS_1252(20),
    ENCODING_WINDOWS_1253(21),
    ENCODING_WINDOWS_1255(22),
    ENCODING_WINDOWS_1256(23),
    ENCODING_WINDOWS_1257(24),
    ENCODING_WINDOWS_1258(25),

    // IBM codepages.
    ENCODING_IBM865(26),
    ENCODING_IBM866(27),

    // CJK encodings.
    ENCODING_BIG5(28),
    ENCODING_EUC_KR(29),
    ENCODING_GB18030(30),
    ENCODING_SHIFT_JIS(31),

    // Other encodings.
    ENCODING_KOI8_R(32);

    public static final TextEncoding ENCODING_FIRST = ENCODING_ASCII;
    public static final TextEncoding ENCODING_LAST = ENCODING_KOI8_R;

    private final int value;

    TextEncoding(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static TextEncoding of(int value) {
        return IntEnum.of(TextEncoding.class, value);
    }
}
