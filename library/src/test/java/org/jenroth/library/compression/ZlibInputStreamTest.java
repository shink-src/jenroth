package org.jenroth.library.compression;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.jenroth.library.compression.ZlibTestData.zlibTestData;
import static org.jenroth.utility.streams.InPlaceTests.testInPlaceMixed;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobInputStream;
import org.jenroth.utility.streams.UnsizedInputStream;

class ZlibInputStreamTest {
    private static class FailOnceInputStream extends UnsizedInputStream {
        private int _calls = 0;

        FailOnceInputStream(byte[] data, int chunkSize) {
            super(data, chunkSize);
        }

        @Override
        protected long _underflow(byte[] data, int offset, long size) {
            if (++_calls == 2)
                throw new OeException("Cannot read");
            return super._underflow(data, offset, size);
        }
    }

    private static byte[] ascii(String s) {
        return s.getBytes(StandardCharsets.US_ASCII);
    }

    private static byte[] compress(String s) {
        return Zlib.compress(Blob.fromString(s)).toByteArray();
    }

    @Test
    void Read() {
        // Reads of any size should give back the original data, whatever the buffer size.
        byte[] data = zlibTestData();
        Blob compressed = Zlib.compress(Blob.view(data));
        for (int bufferSize : new int[] {0, 100, 1000000}) {
            for (int readSize : new int[] {1, 37, 5000}) {
                BlobInputStream source = new BlobInputStream(compressed);
                ZlibInputStream in = new ZlibInputStream(source, bufferSize);
                ByteArrayOutputStream result = new ByteArrayOutputStream();
                byte[] chunk = new byte[readSize];
                for (int bytesRead = in.read(chunk); bytesRead > 0; bytesRead = in.read(chunk))
                    result.write(chunk, 0, bytesRead);

                assertArrayEquals(data, result.toByteArray());
            }
        }
    }

    @Test
    void ReadFromSmallSourceBuffer() {
        // Reading should give back the original data when the source hands out the compressed data a few bytes at a
        // time.
        byte[] data = zlibTestData();
        Blob compressed = Zlib.compress(Blob.view(data));
        UnsizedInputStream source = new UnsizedInputStream(compressed.toByteArray(), 7);
        ZlibInputStream in = new ZlibInputStream(source);
        assertArrayEquals(data, in.readAll());
    }

    @Test
    void ReadInPlace() {
        // readInPlace mixed with plain reads should give back the original data, whatever the buffer size.
        byte[] data = zlibTestData();
        Blob compressed = Zlib.compress(Blob.view(data));
        for (int bufferSize : new int[] {0, 100}) {
            BlobInputStream source = new BlobInputStream(compressed);
            ZlibInputStream in = new ZlibInputStream(source, bufferSize);
            testInPlaceMixed(in, data);
        }
    }

    @Test
    void SkipAndReadUntil() {
        // Skips and reads up to a delimiter should land where they would in the original data, whatever the buffer
        // size.
        byte[] data = zlibTestData();
        Blob compressed = Zlib.compress(Blob.view(data));
        for (int bufferSize : new int[] {0, 1, 100, 1000000}) {
            BlobInputStream source = new BlobInputStream(compressed);
            ZlibInputStream in = new ZlibInputStream(source, bufferSize);

            assertEquals(1000, in.skip(1000));
            int delimiter = 1000;
            while (data[delimiter] != 0)
                delimiter++;
            assertArrayEquals(Arrays.copyOfRange(data, 1000, delimiter), in.readUntil((byte) 0));
            assertEquals(60000, in.skip(60000));
            assertArrayEquals(Arrays.copyOfRange(data, delimiter + 1 + 60000, data.length), in.readAll());
            assertEquals(0, in.skip(1));
        }
    }

    @Test
    void SkipPastEnd() {
        // A skip past the end of the stream should skip what's left and stop there, whatever the buffer size.
        byte[] data = zlibTestData();
        Blob compressed = Zlib.compress(Blob.view(data));
        for (int bufferSize : new int[] {0, 100, 1000000}) {
            BlobInputStream source = new BlobInputStream(compressed);
            ZlibInputStream in = new ZlibInputStream(source, bufferSize);
            assertEquals(500, in.skip(500));
            byte[] read = new byte[10];
            in.readOrFail(read);
            assertArrayEquals(Arrays.copyOfRange(data, 500, 510), read);
            assertEquals(data.length - 510, in.skip(data.length));
        }
    }

    @Test
    void Empty() {
        // An empty zlib stream should read as empty.
        BlobInputStream source = new BlobInputStream(Zlib.compress(new Blob()));
        ZlibInputStream in = new ZlibInputStream(source);
        assertEquals("", in.readAllString());
    }

    @Test
    void TrailingData() {
        // Data after the end of the zlib stream should stay unread in the source.
        Blob compressed = Zlib.compress(Blob.fromString("hello"));
        BlobInputStream source = new BlobInputStream(Blob.concat(compressed, Blob.fromString("garbage")));
        ZlibInputStream in = new ZlibInputStream(source);
        assertEquals("hello", in.readAllString());
        assertEquals("garbage", source.readAllString());
    }

    @Test
    void Broken() {
        // A broken header, a broken checksum or a stream cut short should make reading to the end throw.
        byte[] compressed = Zlib.compress(Blob.view(zlibTestData())).toByteArray();
        byte[] brokenHeader = compressed.clone();
        brokenHeader[0] ^= (byte) 0xFF;
        byte[] brokenChecksum = compressed.clone();
        brokenChecksum[brokenChecksum.length - 1] ^= (byte) 0xFF; // The last 4 bytes are the adler32.
        byte[] truncated = Arrays.copyOf(compressed, compressed.length / 2);

        for (byte[] broken : new byte[][] {brokenHeader, brokenChecksum, truncated}) {
            BlobInputStream source = new BlobInputStream(Blob.view(broken));
            ZlibInputStream in = new ZlibInputStream(source);
            assertThrows(OeException.class, in::readAll);
        }
    }

    @Test
    void SourceThrows() {
        // A read that the source fails partway should throw, and so should every read after it.
        byte[] compressed = compress("hello");
        int refillSize = (compressed.length + 1) / 2; // Two refills for the whole stream, and the second one throws.
        FailOnceInputStream source = new FailOnceInputStream(compressed, refillSize);
        ZlibInputStream in = new ZlibInputStream(source);
        byte[] read = new byte[5];
        assertThrows(OeException.class, () -> in.read(read));
        assertThrows(OeException.class, () -> in.read(read));
    }

    @Test
    void BrokenStaysBroken() {
        // After a read finds the zlib stream broken, reads should keep throwing, and closing should not throw again.
        byte[] compressed = compress("hello");
        compressed[0] ^= (byte) 0xFF;
        BlobInputStream source = new BlobInputStream(Blob.view(compressed));
        ZlibInputStream in = new ZlibInputStream(source);
        assertThrows(OeException.class, in::readAll);
        assertThrows(OeException.class, in::readAll);
        assertDoesNotThrow(in::close);
    }

    @Test
    void CloseChecksChecksum() {
        // Closing after reading all the data should check the checksum, close the stream and leave the source after the
        // zlib stream.
        byte[] compressed = compress("hello");
        for (boolean corrupt : new boolean[] {false, true}) {
            byte[] payload = Blob.concat(Blob.view(compressed), Blob.fromString("tail")).toByteArray();
            if (corrupt)
                payload[compressed.length - 1] ^= (byte) 0xFF; // The last 4 bytes of the zlib stream are the adler32.
            UnsizedInputStream source = new UnsizedInputStream(payload, 1); // The read stops before the checksum.
            ZlibInputStream in = new ZlibInputStream(source);
            byte[] read = new byte[5];
            in.readOrFail(read);
            assertArrayEquals(ascii("hello"), read);
            if (corrupt) {
                assertThrows(OeException.class, in::close);
            } else {
                assertDoesNotThrow(in::close);
            }
            assertFalse(in.isOpen());
            assertEquals("tail", source.readAllString());
        }
    }

    @Test
    void CloseWithDataLeft() {
        // Closing with data left unread should not check the checksum, also when the stream's buffer holds the rest.
        byte[] compressed = compress("hello");
        compressed[compressed.length - 1] ^= (byte) 0xFF; // The last 4 bytes are the adler32.
        for (int bufferSize : new int[] {0, 5}) {
            // One byte per refill, so a 5-byte buffer fills up before zlib reaches the checksum.
            UnsizedInputStream source = new UnsizedInputStream(compressed, 1);
            ZlibInputStream in = new ZlibInputStream(source, bufferSize);
            byte[] c = new byte[1];
            in.readOrFail(c);
            assertEquals('h', c[0]);
            assertDoesNotThrow(in::close);
        }
    }

    @Test
    void CloseWithDataBeforeCut() {
        // Closing with data left should not throw when the source is cut after that data.
        byte[] compressed = compress("hello");
        BlobInputStream source = new BlobInputStream(Blob.view(compressed, 0, 5)); // Holds the codes for "he".
        ZlibInputStream in = new ZlibInputStream(source);
        byte[] c = new byte[1];
        in.readOrFail(c);
        assertEquals('h', c[0]);
        assertDoesNotThrow(in::close);
    }

    @Test
    void ReopenAfterClose() {
        // A stream reopened after reading to the end should read the new source from its start.
        BlobInputStream first = new BlobInputStream(Zlib.compress(Blob.fromString("first")));
        BlobInputStream second = new BlobInputStream(Zlib.compress(Blob.fromString("second")));
        ZlibInputStream in = new ZlibInputStream();
        in.open(first);
        assertEquals("first", in.readAllString());
        in.close();
        in.open(second);
        assertEquals("second", in.readAllString());
    }
}
