package org.jenroth.library.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.jenroth.library.magic.Magic.magic;
import static org.jenroth.library.magic.MagicFileFormat.*;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;

class MagicTest {
    private static Blob header(String signature, long a, long b, int size) {
        Blob[] result = new Blob[1];
        try (BlobOutputStream stream = new BlobOutputStream(blob -> result[0] = blob)) {
            BinaryWriter writer = new BinaryWriter(stream);
            writer.bytes(signature.getBytes(StandardCharsets.ISO_8859_1));
            writer.u32(a);
            writer.u32(b);
            writer.zeros(size - 12);
        }
        return result[0];
    }

    @Test
    void Smacker() {
        // Smacker videos are recognized by their signature and a non-empty frame size.
        assertEquals(MAGIC_SMK, magic(header("SMK2", 640, 480, 104)));
        assertEquals(MAGIC_SMK, magic(header("SMK4", 640, 480, 104)));
        assertEquals(MAGIC_UNRECOGNIZED, magic(header("SMK2", 0, 480, 104)));
        assertEquals(MAGIC_UNRECOGNIZED, magic(header("SMK2", 640, 480, 103)));
        assertEquals(MAGIC_UNRECOGNIZED, magic(header("SMK3", 640, 480, 104)));
    }

    @Test
    void Bink() {
        // Bink 1 and Bink 2 videos are recognized by their signature and a file size that matches the header.
        assertEquals(MAGIC_BIK, magic(header("BIKf", 92, 0, 100)));
        assertEquals(MAGIC_BIK, magic(header("BIKh", 92, 0, 100)));
        assertEquals(MAGIC_BIK, magic(header("BIKb", 92, 0, 100)));
        assertEquals(MAGIC_BIK, magic(header("KB2a", 92, 0, 100)));
        assertEquals(MAGIC_BIK, magic(header("KB2j", 92, 0, 100)));
        assertEquals(MAGIC_UNRECOGNIZED, magic(header("BIK1", 92, 0, 100)));
        assertEquals(MAGIC_UNRECOGNIZED, magic(header("KB2b", 92, 0, 100)));
        assertEquals(MAGIC_UNRECOGNIZED, magic(header("BIGf", 92, 0, 100)));
        assertEquals(MAGIC_UNRECOGNIZED, magic(header("BIKf", 93, 0, 100)));
        assertEquals(MAGIC_UNRECOGNIZED, magic(header("BIKf", 35, 0, 43)));
    }
}
