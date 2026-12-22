package org.jenroth.media;

import static org.bytedeco.ffmpeg.global.avformat.av_dump_format;
import static org.bytedeco.ffmpeg.global.avformat.avformat_alloc_context;
import static org.bytedeco.ffmpeg.global.avformat.avformat_open_input;
import static org.jenroth.library.logger.Logger.MM_WARNING;

import org.bytedeco.ffmpeg.avformat.AVInputFormat;
import org.bytedeco.ffmpeg.avutil.AVDictionary;
import org.jenroth.utility.memory.Blob;

/**
 * Audio data source that decodes an audio file held in memory.
 */
public class AudioBufferDataSource extends AudioBaseDataSource {
    private final Blob _blob;
    private final FFmpegBlobIoContext _ioContext = new FFmpegBlobIoContext();

    public AudioBufferDataSource(Blob buffer) {
        _blob = buffer;
    }

    @Override
    public boolean Open() {
        if (bOpened)
            return true;

        pFormatContext = avformat_alloc_context();
        if (pFormatContext == null)
            return false;

        // We need to keep the blob alive because every open builds a fresh AVIOContext from it. A context that went
        // through avformat_open_input keeps state from that call, and with some mp3s that state makes the next open
        // read freed memory.
        _ioContext.reset(Blob.share(_blob));

        pFormatContext.pb(_ioContext.avioContext());

        // Open audio file
        if (avformat_open_input(pFormatContext, _blob.displayPath(), (AVInputFormat) null, (AVDictionary) null) < 0) {
            MM_WARNING("ffmpeg: Unable to open input buffer");
            pFormatContext = null; // Freed by avformat_open_input.
            return false;
        }

        // Dump information about buffer onto standard error
        av_dump_format(pFormatContext, 0, (String) null, 0);

        return super.Open();
    }

    @Override
    public void close() {
        Close();
        _ioContext.close();
    }

    public static IAudioDataSource CreateAudioBufferDataSource(Blob buffer) {
        return new AudioBufferDataSource(buffer);
    }
}
