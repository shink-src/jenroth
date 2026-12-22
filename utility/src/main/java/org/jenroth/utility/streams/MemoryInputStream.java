package org.jenroth.utility.streams;

import java.lang.foreign.MemorySegment;

/** Input stream that reads from a byte array. */
public class MemoryInputStream extends InputStream {
    public MemoryInputStream() {}

    public MemoryInputStream(byte[] data) {
        open(data, "");
    }

    public MemoryInputStream(byte[] data, String displayPath) {
        open(data, displayPath);
    }

    /** Re-initializes the stream from a new array, which must not be modified while the stream is open. */
    public void open(byte[] data, String displayPath) {
        open(MemorySegment.ofArray(data), data.length, displayPath);
    }

    public void open(byte[] data) {
        open(data, "");
    }
}
