package org.jenroth.utility.streams;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;

class BlobInputStreamTest {
    private static BlobInputStream stream(String data) {
        return new BlobInputStream(Blob.fromString(data));
    }

    @Test
    void mixedBlobAndNonBlobReads() {
        BlobInputStream stream = stream("HelloWorldFoo");

        Blob hello = stream.readAsBlob(5);
        assertEquals("Hello", hello.str());

        byte[] buf = new byte[5];
        assertEquals(5, stream.read(buf, 0, 5));
        assertArrayEquals("World".getBytes(StandardCharsets.UTF_8), buf);

        Blob rest = stream.readAllAsBlob();
        assertEquals("Foo", rest.str());

        assertEquals(0, stream.read(buf, 0, 1)); // Stream exhausted.
    }

    @Test
    void skipThenReadAsBlob() {
        BlobInputStream stream = stream("HeaderPayload");

        assertEquals(6, stream.skip(6));

        Blob payload = stream.readAsBlobOrFail(7);
        assertEquals("Payload", payload.str());
    }

    @Test
    void readAsBlobThenReadAll() {
        BlobInputStream stream = stream("PrefixSuffix");

        Blob prefix = stream.readAsBlob(6);
        assertEquals("Prefix", prefix.str());

        String rest = stream.readAllString();
        assertEquals("Suffix", rest);
    }

    @Test
    void readAllAsBlobEmpty() {
        BlobInputStream stream = stream("");

        Blob result = stream.readAllAsBlob();
        assertEquals(0, result.size());
    }

    @Test
    void readAllAsBlobAfterExhausting() {
        BlobInputStream stream = stream("abc");

        assertEquals(3, stream.skip(3));
        Blob result = stream.readAllAsBlob();
        assertEquals(0, result.size());
    }

    @Test
    void readAsBlobOrFailThrows() {
        BlobInputStream stream = stream("short");

        OeException e = assertThrows(OeException.class, () -> stream.readAsBlobOrFail(100));
        assertTrue(e.getMessage().contains("100"), e.getMessage());
    }

    @Test
    void readAsBlobShort() {
        BlobInputStream stream = stream("abc");

        Blob result = stream.readAsBlob(100);
        assertEquals("abc", result.str());
    }

    @Test
    void closeIdempotent() {
        BlobInputStream stream = stream("hello");
        stream.close();
        assertFalse(stream.isOpen());
        assertDoesNotThrow(stream::close); // Double close is fine.
        assertFalse(stream.isOpen());
    }

    @Test
    void reopenAfterClose() {
        BlobInputStream stream = stream("first");
        assertEquals("first", stream.readAllString());
        stream.close();

        stream.open(Blob.fromString("second"));
        assertTrue(stream.isOpen());
        assertEquals("second", stream.readAllString());
    }

    @Test
    void sizeMatchesBlobSize() {
        BlobInputStream stream = stream("hello world");
        assertEquals(11, stream.size());
    }

    @Test
    void positionStartsAtZero() {
        BlobInputStream stream = stream("hello");
        assertEquals(0, stream.position());
    }

    @Test
    void positionAdvancesOnRead() {
        BlobInputStream stream = stream("hello world");

        stream.readAsBlob(5);
        assertEquals(5, stream.position());

        byte[] buf = new byte[3];
        stream.readOrFail(buf, 0, 3);
        assertEquals(8, stream.position());
    }

    @Test
    void positionAfterReadAllAsBlob() {
        BlobInputStream stream = stream("data");

        stream.readAllAsBlob();
        assertEquals(4, stream.position());
        assertEquals(stream.size(), stream.position());
    }

    @Test
    void positionResetsOnReopen() {
        BlobInputStream stream = stream("first");
        stream.skip(3);
        assertEquals(3, stream.position());

        stream.close();
        stream.open(Blob.fromString("second!"));
        assertEquals(0, stream.position());
        assertEquals(7, stream.size());
    }
}
