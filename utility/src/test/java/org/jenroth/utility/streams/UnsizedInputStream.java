package org.jenroth.utility.streams;

import java.lang.foreign.MemorySegment;

/** Input stream that reads a byte array without reporting its size. A refill hands out at most one chunk. */
@SuppressWarnings("this-escape")
public class UnsizedInputStream extends InputStream {
    private final byte[] _data;
    private final int _chunkSize;
    private int _pos = 0;

    public UnsizedInputStream(byte[] data) {
        this(data, 128);
    }

    /**
     * @param data                          Data to read, must not be modified while the stream is open.
     * @param chunkSize                     Most bytes one refill hands out.
     */
    public UnsizedInputStream(byte[] data, int chunkSize) {
        _data = data;
        _chunkSize = chunkSize;
        open(MemorySegment.ofArray(new byte[0]), -1, "");
    }

    @Override
    protected long _underflow(byte[] data, int offset, long size) {
        int bytesAvailable = _data.length - _pos;
        if (bytesAvailable == 0) {
            resetBuffer();
            return 0;
        }

        if (data != null) {
            // Read path.
            int bytesRead = (int) Math.min(size, bytesAvailable);
            System.arraycopy(_data, _pos, data, offset, bytesRead);
            _pos += bytesRead;
            resetBuffer();
            return bytesRead;
        } else if (size > 0) {
            // Skip path.
            int bytesSkipped = (int) Math.min(size, bytesAvailable);
            _pos += bytesSkipped;
            resetBuffer();
            return bytesSkipped;
        } else {
            // Refill path.
            int bufSize = Math.min(bytesAvailable, _chunkSize);
            setBuffer(MemorySegment.ofArray(_data).asSlice(_pos, bufSize), 0);
            _pos += bufSize;
            return 0;
        }
    }
}
