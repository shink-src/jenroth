package org.jenroth.media;

import static org.bytedeco.ffmpeg.global.avcodec.av_packet_alloc;
import static org.bytedeco.ffmpeg.global.avcodec.av_packet_free;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_alloc_context3;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_free_context;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_open2;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_parameters_to_context;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_receive_frame;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_send_packet;
import static org.bytedeco.ffmpeg.global.avformat.av_find_best_stream;
import static org.bytedeco.ffmpeg.global.avformat.av_read_frame;
import static org.bytedeco.ffmpeg.global.avformat.avformat_close_input;
import static org.bytedeco.ffmpeg.global.avformat.avformat_find_stream_info;
import static org.bytedeco.ffmpeg.global.avutil.AVMEDIA_TYPE_AUDIO;
import static org.bytedeco.ffmpeg.global.avutil.AV_SAMPLE_FMT_S16;
import static org.bytedeco.ffmpeg.global.avutil.AV_TIME_BASE;
import static org.bytedeco.ffmpeg.global.avutil.av_frame_alloc;
import static org.bytedeco.ffmpeg.global.avutil.av_frame_free;
import static org.bytedeco.ffmpeg.global.swresample.swr_alloc_set_opts2;
import static org.bytedeco.ffmpeg.global.swresample.swr_convert;
import static org.bytedeco.ffmpeg.global.swresample.swr_free;
import static org.bytedeco.ffmpeg.global.swresample.swr_init;
import static org.jenroth.library.logger.Logger.mmWarning;

import java.util.ArrayDeque;
import org.bytedeco.ffmpeg.avcodec.AVCodec;
import org.bytedeco.ffmpeg.avcodec.AVCodecContext;
import org.bytedeco.ffmpeg.avcodec.AVPacket;
import org.bytedeco.ffmpeg.avformat.AVFormatContext;
import org.bytedeco.ffmpeg.avformat.AVStream;
import org.bytedeco.ffmpeg.avutil.AVDictionary;
import org.bytedeco.ffmpeg.avutil.AVFrame;
import org.bytedeco.ffmpeg.swresample.SwrContext;
import org.bytedeco.javacpp.BytePointer;
import org.bytedeco.javacpp.Pointer;
import org.bytedeco.javacpp.PointerPointer;
import org.jenroth.utility.memory.Blob;

/**
 * Audio data source that decodes through FFmpeg. Subclasses open {@code pFormatContext} before calling {@link #open}.
 */
public class AudioBaseDataSource implements IAudioDataSource {
    protected AVFormatContext pFormatContext = null;
    protected int iStreamIndex = -1;
    protected AVCodecContext pCodecContext = null;
    protected SwrContext pConverter = null;
    protected boolean bOpened = false;
    protected final ArrayDeque<Blob> queue = new ArrayDeque<>();

    protected float _savedDuration = 0;

    private int channelCount = 0;

    @Override
    public boolean open() {
        // Retrieve stream information
        if (avformat_find_stream_info(pFormatContext, (AVDictionary) null) < 0) {
            closeSource();
            mmWarning("ffmpeg: Unable to find stream info");
            return false;
        }

        AVCodec codec = new AVCodec((Pointer) null);
        iStreamIndex = av_find_best_stream(pFormatContext, AVMEDIA_TYPE_AUDIO, -1, -1, codec, 0);
        if (iStreamIndex < 0) {
            closeSource();
            mmWarning("ffmpeg: Unable to find audio stream");
            return false;
        }

        AVStream stream = pFormatContext.streams(iStreamIndex);
        pCodecContext = avcodec_alloc_context3(codec);
        if (pCodecContext == null) {
            closeSource();
            return false;
        }

        if (avcodec_parameters_to_context(pCodecContext, stream.codecpar()) < 0) {
            closeSource();
            return false;
        }
        if (avcodec_open2(pCodecContext, codec, (AVDictionary) null) < 0) {
            closeSource();
            return false;
        }

        pConverter = new SwrContext();
        int status = swr_alloc_set_opts2(pConverter,
                pCodecContext.ch_layout(), AV_SAMPLE_FMT_S16, pCodecContext.sample_rate(),
                pCodecContext.ch_layout(), pCodecContext.sample_fmt(), pCodecContext.sample_rate(), 0, null);
        if (status < 0) {
            closeSource();
            mmWarning("ffmpeg: Failed to set converter options");
            return false;
        }
        if (swr_init(pConverter) < 0) {
            closeSource();
            mmWarning("ffmpeg: Failed to create converter");
            return false;
        }

        bOpened = true;
        _savedDuration = (float) pFormatContext.duration() / AV_TIME_BASE;
        channelCount = pCodecContext.ch_layout().nb_channels();

        return true;
    }

    @Override
    public void closeSource() {
        if (pConverter != null) {
            swr_free(pConverter);
            pConverter = null;
        }

        if (pCodecContext != null) {
            avcodec_free_context(pCodecContext);
            pCodecContext = null;
        }

        iStreamIndex = -1;

        if (pFormatContext != null) {
            avformat_close_input(pFormatContext);
            pFormatContext = null;
        }

        queue.clear();
        bOpened = false;
    }

    @Override
    public int getSampleRate() {
        if (pCodecContext == null)
            return 0;

        return pCodecContext.sample_rate();
    }

    @Override
    public int getChannelCount() {
        return channelCount;
    }

    @Override
    public Blob getNextBuffer() {
        while (queue.isEmpty() && decodeNextPacket()) {}

        if (queue.isEmpty())
            return new Blob();

        return queue.poll();
    }

    @Override
    public float getDuration() {
        return _savedDuration;
    }

    private boolean decodeNextPacket() {
        AVPacket packet = av_packet_alloc();
        AVFrame frame = av_frame_alloc();
        try {
            if (av_read_frame(pFormatContext, packet) < 0)
                return false;

            if (packet.stream_index() != iStreamIndex)
                return true; // E.g. an mp3's cover picture.

            if (avcodec_send_packet(pCodecContext, packet) < 0)
                return true;

            while (avcodec_receive_frame(pCodecContext, frame) >= 0) {
                if (frame.ch_layout().nb_channels() != channelCount)
                    continue; // The converter only takes its own channel count, and an mp3 can switch mid-stream.

                int bufferSize = frame.nb_samples() * channelCount * 2;
                try (BytePointer buffer = new BytePointer(bufferSize);
                        PointerPointer<BytePointer> outputPlanes = new PointerPointer<BytePointer>(1)) {
                    outputPlanes.put(0, buffer);
                    int convertedSamples = swr_convert(pConverter, outputPlanes, frame.nb_samples(),
                            frame.extended_data(), frame.nb_samples());

                    if (convertedSamples > 0) {
                        byte[] data = new byte[bufferSize];
                        buffer.get(data);
                        queue.add(Blob.view(data));
                    }
                }
            }

            return true;
        } finally {
            av_frame_free(frame);
            av_packet_free(packet);
        }
    }
}
