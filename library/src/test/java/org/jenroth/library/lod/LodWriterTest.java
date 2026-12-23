package org.jenroth.library.lod;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;

class LodWriterTest {
    @Test
    void testWrite() {
        LodInfo info = new LodInfo();
        info.version = LodVersion.LOD_VERSION_MM7;
        info.description = "Some LOD";
        info.rootName = "data";

        byte[] file4 = new byte[1_000_000];
        Arrays.fill(file4, (byte) '0');

        Blob[] lod = new Blob[1];
        try (BlobOutputStream stream = new BlobOutputStream(blob -> lod[0] = blob, "some.lod")) {
            LodWriter writer = new LodWriter(stream, info);
            writer.write("1", Blob.fromString("123"));
            writer.write("2", Blob.fromString("a"));
            writer.write("3", Blob.fromString(""));
            writer.write("4", Blob.view(file4));
            writer.close();
        }

        LodReader reader = new LodReader(lod[0]);
        assertEquals(List.of("1", "2", "3", "4"), reader.ls());
        assertEquals(info.rootName, reader.info().rootName);
        assertEquals(info.description, reader.info().description);
        assertEquals(info.version, reader.info().version);
        assertTrue(reader.exists("1"));
        assertTrue(reader.exists("2"));
        assertTrue(reader.exists("3"));
        assertTrue(reader.exists("4"));
        assertEquals("123", reader.read("1").str());
        assertEquals("a", reader.read("2").str());
        assertEquals("", reader.read("3").str());
        assertArrayEquals(file4, reader.read("4").toByteArray());
    }

    @Test
    void mm8LongNames() {
        // MM8 LOD entry names should keep all their characters, not just the first 16. EnglishD.lod has 23 groups of
        // names that match in their first 16 characters.
        LodInfo info = new LodInfo();
        info.version = LodVersion.LOD_VERSION_MM8;
        info.rootName = "language";

        Blob[] lod = new Blob[1];
        try (BlobOutputStream stream = new BlobOutputStream(blob -> lod[0] = blob, "englishd.lod")) {
            LodWriter writer = new LodWriter(stream, info);
            writer.write("bedraggled peasant death.wav", Blob.fromString("death"));
            writer.write("bedraggled peasant wince.wav", Blob.fromString("wince"));
            writer.close();
        }

        LodReader reader = new LodReader(lod[0]);
        assertEquals(List.of("bedraggled peasant death.wav", "bedraggled peasant wince.wav"), reader.ls());
        assertEquals("death", reader.read("bedraggled peasant death.wav").str());
        assertEquals("wince", reader.read("bedraggled peasant wince.wav").str());
    }
}
