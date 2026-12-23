package org.jenroth.library.lod;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;

class LodReaderTest {
    // Each string is padded with zeros to the size of the field that it fills.
    private static byte[] brokenLod() {
        StringBuilder result = new StringBuilder();
        field(result, "LOD", 4);
        field(result, "GameMMVI", 80); // Version.
        field(result, "Maps for MMVI", 80); // Description.
        field(result, "\u0064", 4); // size = 100.
        field(result, "", 4); // unk_0 = 0.
        field(result, "\u0001", 4); // numDirectories = 1.
        field(result, "I", 80); // unk_1.

        field(result, "maps", 16); // name
        field(result, "\u0020\u0001", 4); // dataOffset = 288
        field(result, "\u0021", 4); // dataSize = 33, the actual data size is 48
        field(result, "", 4); // unk_0 = 0
        field(result, "\u0001", 4); // numItems = 1, priority = 0

        field(result, "lolkek", 16); // name
        field(result, "\u0020", 4); // dataOffset = 32
        field(result, "\u0010", 4); // dataSize = 16
        field(result, "", 4); // unk_0 = 0
        field(result, "", 4); // numItems = 0, priority = 0
        result.append("datadatadatadata");
        result.append('\0'); // The terminating zero of the C++ string literal.
        return result.toString().getBytes(StandardCharsets.ISO_8859_1);
    }

    private static void field(StringBuilder dst, String value, int size) {
        dst.append(value).append("\0".repeat(size - value.length()));
    }

    private static Blob russianLod() {
        return Blob.view(brokenLod()).withDisplayPath("russian.lod");
    }

    @Test
    void testRussianLod() {
        // Opening a LOD with invalid directory dataSize should just work.
        LodReader reader = new LodReader(russianLod(), LodOpenFlag.LOD_ALLOW_DUPLICATES);
        assertTrue(reader.isOpen());
        assertEquals(List.of("lolkek"), reader.ls());
        assertEquals("maps", reader.info().rootName);
        assertEquals("Maps for MMVI", reader.info().description);
        assertEquals(LodVersion.LOD_VERSION_MM6_GAME, reader.info().version);
        assertTrue(reader.exists("lolkek"));
        assertFalse(reader.exists("lolkek1"));
        assertFalse(reader.exists("lolke"));
        assertEquals("datadatadatadata", reader.read("lolkek").str());

        // LODs are case-insensitive.
        assertTrue(reader.exists("lolKEK"));
        assertEquals("datadatadatadata", reader.read("LOLkek").str());

        // Check that we throw when accessing non-existent files.
        assertThrows(OeException.class, () -> reader.read("lolke"));
    }

    @Test
    void errorMessage() {
        String name = "XXXXXXXXXXX";
        Blob blob = new Blob().withDisplayPath(name);

        OeException exception = assertThrows(OeException.class, () -> new LodReader(blob));
        assertTrue(exception.getMessage().contains(name));
    }

    @Test
    void displayPath() {
        LodReader reader = new LodReader(russianLod(), LodOpenFlag.LOD_ALLOW_DUPLICATES);
        assertEquals("russian.lod/lolkek", reader.read("lolkek").displayPath());
        assertEquals("russian.lod/LOLKEK", reader.read("LOLKEK").displayPath());
    }

    @Test
    void detect() {
        assertTrue(Lod.detect(Blob.view(brokenLod())));
        assertFalse(Lod.detect(Blob.view(Arrays.copyOf(brokenLod(), 287))));
    }
}
