package org.jenroth.utility.streams;

import java.lang.foreign.MemorySegment;

/** Input stream that reads a byte array without reporting its size. A refill hands out at most one chunk. */
@SuppressWarnings("this-escape")
public class UnsizedInputStream extends InputStream {
    private final byte[] data;
    private final int chunkSize;
    private int pos = 0;

    public UnsizedInputStream(byte[] data) {
        this(data, 128);
    }

    /**
     * @param data                          Data to read, must not be modified while the stream is open.
     * @param chunkSize                     Most bytes one refill hands out.
     */
    public UnsizedInputStream(byte[] data, int chunkSize) {
        this.data = data;
        this.chunkSize = chunkSize;
        open(MemorySegment.ofArray(new byte[0]), -1, "");
    }

    @Override
    protected long underflow(byte[] data, int offset, long size) {
        int bytesAvailable = this.data.length - pos;
        if (bytesAvailable == 0) {
            resetBuffer();
            return 0;
        }

        if (data != null) {
            // Read path.
            int bytesRead = (int) Math.min(size, bytesAvailable);
            System.arraycopy(this.data, pos, data, offset, bytesRead);
            pos += bytesRead;
            resetBuffer();
            return bytesRead;
        } else if (size > 0) {
            // Skip path.
            int bytesSkipped = (int) Math.min(size, bytesAvailable);
            pos += bytesSkipped;
            resetBuffer();
            return bytesSkipped;
        } else {
            // Refill path.
            int bufSize = Math.min(bytesAvailable, chunkSize);
            setBuffer(MemorySegment.ofArray(this.data).asSlice(pos, bufSize), 0);
            pos += bufSize;
            return 0;
        }
    }
}
