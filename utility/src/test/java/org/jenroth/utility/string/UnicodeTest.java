package org.jenroth.utility.string;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class UnicodeTest {
    @Test
    void isScalarValue() {
        // Code points up to U+10FFFF should be scalar values, except the surrogates.
        assertTrue(Unicode.isScalarValue(0));
        assertTrue(Unicode.isScalarValue(0xD7FF));
        assertFalse(Unicode.isScalarValue(0xD800));
        assertFalse(Unicode.isScalarValue(0xDFFF));
        assertTrue(Unicode.isScalarValue(0xE000));
        assertTrue(Unicode.isScalarValue(Unicode.MAX_CODE_POINT));
        assertFalse(Unicode.isScalarValue(Unicode.MAX_CODE_POINT + 1));
    }
}
