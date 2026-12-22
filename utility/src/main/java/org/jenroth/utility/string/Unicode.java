package org.jenroth.utility.string;

public final class Unicode {
    public static final int MAX_CODE_POINT = 0x10FFFF;
    public static final int REPLACEMENT_CHARACTER = 0xFFFD;

    /**
     * @param c                             Unicode code point.
     * @return                              Whether {@code c} is a Unicode scalar value, a code point up to
     *                                      {@code MAX_CODE_POINT} that isn't a surrogate.
     */
    public static boolean isScalarValue(int c) {
        return c >= 0 && c <= MAX_CODE_POINT && (c < 0xD800 || c > 0xDFFF);
    }

    /**
     * @param c                             Unicode code point.
     * @return                              Whether the character is a whitespace.
     */
    public static boolean isSpace(int c) {
        return switch (c) {
            case 0x0020, // SPACE
                 0x00A0, // NO-BREAK SPACE
                 0x1680, // OGHAM SPACE MARK
                 0x2000, // EN QUAD
                 0x2001, // EM QUAD
                 0x2002, // EN SPACE
                 0x2003, // EM SPACE
                 0x2004, // THREE-PER-EM SPACE
                 0x2005, // FOUR-PER-EM SPACE
                 0x2006, // SIX-PER-EM SPACE
                 0x2007, // FIGURE SPACE
                 0x2008, // PUNCTUATION SPACE
                 0x2009, // THIN SPACE
                 0x200A, // HAIR SPACE
                 0x202F, // NARROW NO-BREAK SPACE
                 0x205F, // MEDIUM MATHEMATICAL SPACE
                 0x3000 // IDEOGRAPHIC SPACE
                    -> true;
            default -> false;
        };
    }

    private Unicode() {
    }
}
