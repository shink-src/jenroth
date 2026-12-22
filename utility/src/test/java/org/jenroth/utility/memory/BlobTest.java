package org.jenroth.utility.memory;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.jenroth.utility.OeException;
import org.jenroth.utility.streams.FileInputStream;
import org.jenroth.utility.streams.FileOutputStream;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

class BlobTest {
    @TempDir
    Path tmp;

    private OePath testFile(String name, String contents) throws IOException {
        return OePath.fromNio(Files.writeString(tmp.resolve(name), contents));
    }

    @Test
    void FromFile() {
        OePath fileName = OePath.fromNio(tmp.resolve("abcdefghijklmnopqrstuvwxyz.tmp"));
        String fileContents = "abcd";

        assertThrows(OeException.class, () -> Blob.fromFile(fileName));

        try (FileOutputStream output = new FileOutputStream(fileName)) {
            output.write(fileContents);
        }

        Blob blob = Blob.fromFile(fileName);
        assertEquals(fileContents, blob.str());
    }

    @Test
    void FromEmptyFile() throws IOException {
        OePath fileName = testFile("1.txt", "");

        Blob blob = Blob.fromFile(fileName); // Shouldn't throw.
        assertEquals(0, blob.size());
        assertTrue(blob.isEmpty());
    }

    @Test
    void FromFileNonAscii() throws IOException {
        // Non-ASCII file names have to open through both Blob and FileInputStream.
        OePath fileName = testFile("\u043b\u043e\u043b.tmp", "lol");

        assertEquals("lol", Blob.fromFile(fileName).str());
        try (FileInputStream input = new FileInputStream(fileName)) {
            assertArrayEquals("lol".getBytes(StandardCharsets.UTF_8), input.readAll());
        }
    }

    @Test
    void SharedFromFile() throws IOException {
        String fileContents = "0123456789";
        OePath fileName = testFile("abcdefghijklmnopqrstuvwxyz1.tmp", fileContents);

        Blob blob = Blob.fromFile(fileName);
        assertEquals(fileContents, blob.str());

        Blob subBlob = blob.subBlob(5, 5);
        assertEquals("56789", subBlob.str());

        blob = new Blob(); // Release original blob.
        assertEquals("56789", subBlob.str());
        assertTrue(blob.isEmpty());
    }

    @Test
    void DisplayPathCopyShare() {
        Blob blob = Blob.fromString("123").withDisplayPath("1.bin");

        assertEquals("1.bin", blob.displayPath());
        assertEquals("1.bin", Blob.copy(blob).displayPath());
        assertEquals("1.bin", Blob.share(blob).displayPath());
    }

    @Test
    void DisplayPathFromFile() throws IOException {
        OePath fileName = testFile("1.bin", "123");

        String displayPath = Blob.fromFile(fileName).displayPath();
        // On Windows the OS spells the directory with backslashes.
        assertEquals(fileName.normalized(), OePath.of(displayPath).normalized());
    }

    @Test
    void DisplayPathFromEmptyFile() throws IOException {
        OePath fileName = testFile("1.txt", "");

        String displayPath = Blob.fromFile(fileName).displayPath();
        // On Windows the OS spells the directory with backslashes.
        assertEquals(fileName.normalized(), OePath.of(displayPath).normalized());
    }

    @Test
    void DisplayPathFromStream() throws IOException {
        OePath fileName = testFile("1.bin", "123");

        try (FileInputStream in = new FileInputStream(fileName)) {
            String displayPath = Blob.read(in, 2).displayPath();
            // On Windows the OS spells the directory with backslashes.
            assertEquals(fileName.normalized(), OePath.of(displayPath).normalized());
        }
    }

    @Test
    void ExceptionMessages() {
        OePath fileName = OePath.of("lknjdfgsbiuherqbhvdfnjkkvsdhjkweqguy.txt");

        assertFalse(Fs.exists(fileName));
        OeException e = assertThrows(OeException.class, () -> Blob.fromFile(fileName));
        assertTrue(e.getMessage().contains(fileName.str()), e.getMessage());
    }

    @Test
    void SubBlobAndConcat() {
        Blob blob = Blob.fromString("0123456789").withDisplayPath("digits");

        assertEquals("789", blob.subBlob(7).str());
        assertEquals("89", blob.subBlob(8, 100).str());
        assertTrue(blob.subBlob(10, 1).isEmpty());
        assertTrue(blob.subBlob(100).isEmpty());
        assertTrue(blob.subBlob(0, 0).isEmpty());
        assertEquals("", blob.subBlob(1, 2).displayPath());

        assertEquals("0123456789ab", Blob.concat(blob, Blob.fromString("ab")).str());
        assertEquals("digits", Blob.concat(blob, new Blob()).displayPath());
        assertEquals("digits", Blob.concat(new Blob(), blob).displayPath());
        assertTrue(Blob.concat(new Blob(), new Blob()).isEmpty());
    }
}
