package org.jenroth.library.lodformats;

import org.jenroth.library.binary.BinaryWritable;

/** A header that's followed by data that may be zlib compressed, with the packed and unpacked sizes of the data. */
public abstract sealed class LodPayloadHeader implements BinaryWritable
        permits LodCompressionHeaderMm6, LodCompressionHeaderMm7, LodImageHeader {
    public long dataSize;
    public long decompressedSize;
}
