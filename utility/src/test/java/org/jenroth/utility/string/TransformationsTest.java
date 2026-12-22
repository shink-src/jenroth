package org.jenroth.utility.string;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class TransformationsTest {
    private static byte[] b(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void toHexDump() {
        assertEquals("3132 3334", Transformations.toHexDump(b("1234"), 2));
        assertEquals("30303030", Transformations.toHexDump(b("0000")));
    }

    @Test
    void replaceAll() {
        assertEquals("12323", Transformations.replaceAll("123", "1", "123"));
        assertEquals("123", Transformations.replaceAll("123", "10", "100"));
        assertEquals("zz123zz", Transformations.replaceAll("ab123ab", "ab", "zz"));
        assertEquals("AAZAAAAZAA", Transformations.replaceAll("AAAA", "AA", "AAZAA"));
    }

    @Test
    void unquote() {
        // Quoted fields: outer quotes stripped, inner doubled quotes collapsed.
        assertEquals("hello", Transformations.unquote("\"hello\""));
        assertEquals("", Transformations.unquote("\"\""));
        assertEquals("say \"hi\"", Transformations.unquote("\"say \"\"hi\"\"\""));
        assertEquals("a, \"b\" and \"c\".", Transformations.unquote("\"a, \"\"b\"\" and \"\"c\"\".\""));

        // Unquoted fields are returned verbatim - the "" escaping doesn't apply.
        assertEquals("hello", Transformations.unquote("hello"));
        assertEquals("a\"\"b", Transformations.unquote("a\"\"b"));
        assertEquals("", Transformations.unquote(""));
    }
}
