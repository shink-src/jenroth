package org.jenroth.media;

import static org.bytedeco.ffmpeg.global.avformat.AVSEEK_FORCE;
import static org.bytedeco.ffmpeg.global.avformat.AVSEEK_SIZE;
import static org.bytedeco.ffmpeg.global.avformat.avio_alloc_context;
import static org.bytedeco.ffmpeg.global.avformat.avio_context_free;
import static org.bytedeco.ffmpeg.global.avutil.AVERROR_EIO;
import static org.bytedeco.ffmpeg.global.avutil.AVERROR_EOF;
import static org.bytedeco.ffmpeg.global.avutil.av_free;
import static org.bytedeco.ffmpeg.global.avutil.av_malloc;

import org.bytedeco.ffmpeg.avformat.AVIOContext;
import org.bytedeco.ffmpeg.avformat.Read_packet_Pointer_BytePointer_int;
import org.bytedeco.ffmpeg.avformat.Seek_Pointer_long_int;
import org.bytedeco.javacpp.BytePointer;
import org.bytedeco.javacpp.Loader;
import org.bytedeco.javacpp.Pointer;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobInputStream;

/**
 * FFmpeg IO context that reads from a {@link Blob}.
 */
public class FFmpegBlobIoContext implements AutoCloseable {
    private static final int SEEK_SET = 0;
    private static final int SEEK_CUR = 1;
    private static final int SEEK_END = 2;

    private static final Read_packet_Pointer_BytePointer_int ffRead = new Read_packet_Pointer_BytePointer_int() {
        @Override
        public int call(Pointer opaque, BytePointer buf, int size) {
            FFmpegBlobIoContext ctx = (FFmpegBlobIoContext) Loader.accessGlobalRef(opaque);
            byte[] data = new byte[size];
            int bytes = ctx._stream.read(data);
            if (bytes == 0)
                return AVERROR_EOF;
            buf.capacity(size).put(data, 0, bytes);
            return bytes;
        }
    };

    private static final Seek_Pointer_long_int ffSeek = new Seek_Pointer_long_int() {
        @Override
        public long call(Pointer opaque, long offset, int whence) {
            FFmpegBlobIoContext ctx = (FFmpegBlobIoContext) Loader.accessGlobalRef(opaque);

            if ((whence & AVSEEK_SIZE) != 0)
                return ctx._blob.size();

            long pos = ctx._stream.position();

            switch (whence & ~AVSEEK_FORCE) {
                case SEEK_SET -> pos = clampPosition(offset, ctx._blob.size());
                case SEEK_CUR -> pos = clampPosition(pos + offset, ctx._blob.size());
                case SEEK_END -> pos = clampPosition(ctx._blob.size() + offset, ctx._blob.size());
                default -> {
                    assert false;
                    return AVERROR_EIO();
                }
            }

            // Reopen stream and skip to the new position.
            ctx._stream.close();
            ctx._stream.open(ctx._blob);
            return ctx._stream.skip(pos);
        }
    };

    private Blob _blob = new Blob();
    private final BlobInputStream _stream = new BlobInputStream();
    private AVIOContext _ctx = null;
    private Pointer _opaque = null;

    public void reset(Blob blob) {
        destroyAvioContext();
        _blob = blob;
        _stream.open(_blob);
        createAvioContext();
    }

    public AVIOContext avioContext() {
        return _ctx;
    }

    @Override
    public void close() {
        destroyAvioContext();
    }

    private static long clampPosition(long pos, long size) {
        return Long.compareUnsigned(pos, size) > 0 ? size : pos; // A negative position lands at the end.
    }

    private void createAvioContext() {
        // avio_alloc_context docs suggest a cache-page-sized buffer. Buffer size doesn't really matter for us anyway
        // as we're reading from an in-memory blob.
        final int bufferSize = 4096;
        BytePointer buffer = new BytePointer(av_malloc(bufferSize));
        _opaque = Loader.newGlobalRef(this);
        _ctx = avio_alloc_context(buffer, bufferSize, 0, _opaque, ffRead, null, ffSeek);
    }

    private void destroyAvioContext() {
        if (_ctx == null)
            return;

        av_free(_ctx.buffer());
        avio_context_free(_ctx);
        _ctx = null;
        Loader.deleteGlobalRef(_opaque);
        _opaque = null;
        _stream.close();
    }
}
