package org.jenroth.library.binary;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.geometry.Vec3s;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobInputStream;
import org.jenroth.utility.streams.BlobOutputStream;

class BinaryTest {
    @Test
    void GarbageSizeThrowsInsteadOfBadAlloc() {
        // Craft a stream with a garbage uint32_t size prefix that claims more elements than the stream contains.
        // This should throw a descriptive serialization error, not run out of memory.
        Blob[] blob = new Blob[1];
        try (BlobOutputStream out = new BlobOutputStream(result -> blob[0] = result)) {
            BinaryWriter writer = new BinaryWriter(out);
            writer.u32(2_000_000_000L); // Claims 2B ints, but stream only has 4+4=8 bytes total.
            writer.i32(42);
        }

        BinaryReader reader = new BinaryReader(new BlobInputStream(blob[0]));
        OeException e = assertThrows(OeException.class, () -> reader.vector(BinaryReader::i32));
        assertTrue(e.getMessage().contains("expected"));
        assertThrows(OeException.class, () -> BinaryReader.of(blob[0]).i32Array(1_000_000_000));
    }

    @Test
    void RoundTrip() {
        Blob blob = BlobSerialization.serialize(writer -> {
            writer.u8(200);
            writer.i16(-2);
            writer.u16(65535);
            writer.u32(0xFFFFFFFFL);
            writer.i64(-3);
            writer.f32(1.5f);
            writer.vec3s(new Vec3s(1, -2, 3));
            writer.vec3f(new Vec3f(0.5f, 1, -1));
            writer.vector(List.of(7, 8), BinaryWriter::i32);
            writer.u32Array(new long[] {0x80000000L});
            writer.bytes("ab\0cd".getBytes());
        });

        BinaryReader reader = BinaryReader.of(blob);
        assertEquals(200, reader.u8());
        assertEquals(-2, reader.i16());
        assertEquals(65535, reader.u16());
        assertEquals(0xFFFFFFFFL, reader.u32());
        assertEquals(-3, reader.i64());
        assertEquals(1.5f, reader.f32());
        assertEquals(new Vec3s(1, -2, 3), reader.vec3s());
        assertEquals(new Vec3f(0.5f, 1, -1), reader.vec3f());
        List<Integer> ints = new ArrayList<>(List.of(6));
        reader.appendVector(ints, BinaryReader::i32);
        assertEquals(List.of(6, 7, 8), ints);
        assertArrayEquals(new long[] {0x80000000L}, reader.u32Array(1));
        assertEquals("ab", reader.nullTerminatedString());
        assertEquals("cd", reader.nullTerminatedString());
        assertThrows(OeException.class, reader::u8);
    }

    @Test
    void LeftoverData() {
        Blob blob = BlobSerialization.serialize(writer -> writer.i64(1));
        OeException e = assertThrows(OeException.class,
                () -> BlobSerialization.deserialize(blob, BinaryReader::i32));
        assertEquals("Unexpected data left in binary stream after reading 'Integer': 4 bytes read, 4 bytes left",
                e.getMessage());
    }
}
