package org.jenroth.library.compression;

import org.jenroth.utility.IntEnum;

/** Errors that {@link Zlib#uncompressWithErrors} finds. */
public enum ZlibError implements IntEnum {
    /** The adler32 checksum after the deflate stream doesn't match the data, or is missing. */
    ZLIB_CHECKSUM_ERROR(0x1),
    /** The zlib header or the deflate stream is broken or cut short. */
    ZLIB_STREAM_ERROR(0x2);

    private final int value;

    ZlibError(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }
}
