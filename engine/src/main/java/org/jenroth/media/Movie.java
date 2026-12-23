package org.jenroth.media;

import static org.bytedeco.ffmpeg.global.avcodec.av_packet_alloc;
import static org.bytedeco.ffmpeg.global.avcodec.av_packet_free;
import static org.bytedeco.ffmpeg.global.avcodec.av_packet_unref;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_alloc_context3;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_free_context;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_open2;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_parameters_to_context;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_receive_frame;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_send_packet;
import static org.bytedeco.ffmpeg.global.avformat.AVSEEK_FLAG_BACKWARD;
import static org.bytedeco.ffmpeg.global.avformat.av_dump_format;
import static org.bytedeco.ffmpeg.global.avformat.av_find_best_stream;
import static org.bytedeco.ffmpeg.global.avformat.av_read_frame;
import static org.bytedeco.ffmpeg.global.avformat.avformat_alloc_context;
import static org.bytedeco.ffmpeg.global.avformat.avformat_close_input;
import static org.bytedeco.ffmpeg.global.avformat.avformat_find_stream_info;
import static org.bytedeco.ffmpeg.global.avformat.avformat_open_input;
import static org.bytedeco.ffmpeg.global.avformat.avformat_seek_file;
import static org.bytedeco.ffmpeg.global.avutil.AVMEDIA_TYPE_AUDIO;
import static org.bytedeco.ffmpeg.global.avutil.AVMEDIA_TYPE_VIDEO;
import static org.bytedeco.ffmpeg.global.avutil.AV_PIX_FMT_BGR32;
import static org.bytedeco.ffmpeg.global.avutil.AV_PIX_FMT_NONE;
import static org.bytedeco.ffmpeg.global.avutil.AV_PIX_FMT_RGB32;
import static org.bytedeco.ffmpeg.global.avutil.AV_SAMPLE_FMT_S16;
import static org.bytedeco.ffmpeg.global.avutil.av_channel_layout_default;
import static org.bytedeco.ffmpeg.global.avutil.av_frame_alloc;
import static org.bytedeco.ffmpeg.global.avutil.av_frame_free;
import static org.bytedeco.ffmpeg.global.avutil.av_image_fill_linesizes;
import static org.bytedeco.ffmpeg.global.avutil.av_q2d;
import static org.bytedeco.ffmpeg.global.swresample.swr_alloc_set_opts2;
import static org.bytedeco.ffmpeg.global.swresample.swr_convert;
import static org.bytedeco.ffmpeg.global.swresample.swr_free;
import static org.bytedeco.ffmpeg.global.swresample.swr_init;
import static org.bytedeco.ffmpeg.global.swscale.SWS_BICUBIC;
import static org.bytedeco.ffmpeg.global.swscale.sws_freeContext;
import static org.bytedeco.ffmpeg.global.swscale.sws_getContext;
import static org.bytedeco.ffmpeg.global.swscale.sws_scale;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.library.logger.Logger.mmError;
import static org.jenroth.library.logger.Logger.mmTrace;
import static org.jenroth.library.logger.Logger.mmWarning;

import java.util.ArrayDeque;
import org.bytedeco.ffmpeg.avcodec.AVCodec;
import org.bytedeco.ffmpeg.avcodec.AVCodecContext;
import org.bytedeco.ffmpeg.avcodec.AVPacket;
import org.bytedeco.ffmpeg.avformat.AVFormatContext;
import org.bytedeco.ffmpeg.avformat.AVInputFormat;
import org.bytedeco.ffmpeg.avformat.AVStream;
import org.bytedeco.ffmpeg.avutil.AVChannelLayout;
import org.bytedeco.ffmpeg.avutil.AVDictionary;
import org.bytedeco.ffmpeg.avutil.AVFrame;
import org.bytedeco.ffmpeg.swresample.SwrContext;
import org.bytedeco.ffmpeg.swscale.SwsContext;
import org.bytedeco.ffmpeg.swscale.SwsFilter;
import org.bytedeco.javacpp.BytePointer;
import org.bytedeco.javacpp.DoublePointer;
import org.bytedeco.javacpp.IntPointer;
import org.bytedeco.javacpp.Pointer;
import org.bytedeco.javacpp.PointerPointer;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.media.audio.OpenALSoundProvider;
import org.jenroth.utility.math.MathUtils;
import org.jenroth.utility.memory.Blob;

/**
 * Video decoded through FFmpeg, with its audio streamed into {@link MPlayer#provider}.
 */
class Movie implements IMovie {
    private int width = 0;
    private int height = 0;
    private AVFormatContext format_ctx = null;
    private double playback_time = 0.0;

    private final AVAudioStream audio = new AVAudioStream();
    private OpenALSoundProvider.StreamingTrackBuffer audio_data_in_device = null;

    private final AVVideoStream video = new AVVideoStream();
    private int last_resampled_frame_num = -1;

    // TODO(captainurist): movie timing should go through platform->tickCount().
    private long start_time = 0;
    private boolean playing = false;

    private final FFmpegBlobIoContext ioContext = new FFmpegBlobIoContext();

    private GraphicsImage texture = null;

    // Bink video properties
    private AVPacket binkPacket = av_packet_alloc();
    // Bink decoded audio buffer
    private final ArrayDeque<Blob> binkBuffer = new ArrayDeque<>();
    private int lastVideoPts = -1;
    private int audioUpdateRate = 0;

    @Override
    public void close() {
        playing = false;
        binkBuffer.clear();
        closeStream();
        ioContext.close();
        if (texture != null) {
            texture.close();
            texture = null;
        }
        if (binkPacket != null) {
            av_packet_free(binkPacket);
            binkPacket = null;
        }
    }

    boolean loadFromLOD(Blob blob) {
        ioContext.reset(Blob.share(blob));

        if (format_ctx == null)
            format_ctx = avformat_alloc_context();
        format_ctx.pb(ioContext.avioContext());
        return load(blob.displayPath());
    }

    @Override
    public Blob getFrame() {
        if (!playing)
            return new Blob();

        long current_time = System.currentTimeMillis();
        playback_time += current_time - start_time;
        start_time = current_time;

        int desired_frame_number = (int) MathUtils.round(playback_time / video.frame_len);
        if (last_resampled_frame_num == desired_frame_number)
            return Blob.share(video.last_frame);
        last_resampled_frame_num++;
        if (last_resampled_frame_num == video.stream.duration()) {
            playing = false;
            return new Blob();
        }

        AVPacket avpacket = av_packet_alloc();
        try {
            // keep reading packets until we hit the end or find a video packet
            do {
                av_packet_unref(avpacket);
                if (av_read_frame(format_ctx, avpacket) < 0) {
                    // probably movie is finished
                    playing = false;
                    return new Blob();
                }

                if (avpacket.stream_index() == audio.stream_idx) {
                    Blob buffer = audio.decodeFrame(avpacket);
                    if (!buffer.isEmpty())
                        stream16(buffer);
                } else if (avpacket.stream_index() == video.stream_idx) {
                    video.decodeFrame(avpacket);
                }
            } while (avpacket.stream_index() != video.stream_idx || avpacket.pts() <= desired_frame_number);
        } finally {
            av_packet_free(avpacket);
        }

        return Blob.share(video.last_frame);
    }

    @Override
    public void playBink() {
        // fix for #39 - choppy sound with bink
        ArrayDeque<Blob> buffq = new ArrayDeque<>();
        if (!queueAudioAndRewind(buffq))
            return;

        int lastvideopts = -1;
        int audioupdaterate = (int) ((30.0f * video.frame_len) / 1000.0f);
        GraphicsImage tex = null;
        AVPacket packet = av_packet_alloc();

        // loop through and do video
        while (av_read_frame(format_ctx, packet) >= 0) {
            waitForNextFrame(lastvideopts);

            // ignore audio packets
            if (packet.stream_index() == audio.stream_idx) {
                av_packet_unref(packet);
                continue;
            }

            if (packet.stream_index() == video.stream_idx) {
                streamAudio(buffq, audioupdaterate);

                // Decode video frame and show
                lastvideopts = (int) packet.pts();
                video.decodeFrame(packet);

                if (!video.last_frame.isEmpty()) {
                    render.beginScene2D();
                    tex = replaceTexture(tex, video.last_frame, width, height);
                    render.drawImage(tex, MPlayer.calculateVideoRectangle(this));
                    render.present();
                }
            }

            MPlayer.deps.messageLoopWithWait();

            av_packet_unref(packet);

            // exit movie
            if (!playing)
                break;
        }
        av_packet_free(packet);

        // hold for frame length at end of packets
        MPlayer.sleep((int) video.frame_len);

        if (tex != null)
            tex.close();
    }

    @Override
    public String getFormat() {
        return format_ctx.iformat().name().getString();
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public void play() {
        start_time = System.currentTimeMillis();
        playing = true;
    }

    @Override
    public boolean stop() {
        playing = false;
        return false;
    }

    @Override
    public boolean isPlaying() {
        return playing;
    }

    @Override
    public boolean prepare() {
        if (texture != null)
            texture.close();
        texture = GraphicsImage.create(getWidth(), getHeight());
        if (getFormat().equals("bink")) {
            if (!queueAudioAndRewind(binkBuffer))
                return false;

            lastVideoPts = -1;
            audioUpdateRate = (int) ((30.0f * video.frame_len) / 1000.0f);
        }
        return true;
    }

    @Override
    public boolean renderFrame() {
        if (getFormat().equals("bink")) {
            if (av_read_frame(format_ctx, binkPacket) >= 0) {
                waitForNextFrame(lastVideoPts);

                if (binkPacket.stream_index() != video.stream_idx) { // prepare() decoded all the audio up front, and no other stream plays.
                    if (!video.last_frame.isEmpty())
                        renderTexture(video.last_frame);
                    av_packet_unref(binkPacket);
                    return false;
                }

                streamAudio(binkBuffer, audioUpdateRate);

                // Decode video frame and show
                lastVideoPts = (int) binkPacket.pts();
                video.decodeFrame(binkPacket);
                if (!video.last_frame.isEmpty())
                    renderTexture(video.last_frame);

                av_packet_unref(binkPacket);

                // exit movie
                if (!playing)
                    return true;
            } else {
                // hold for frame length at end of packets
                MPlayer.sleep((int) video.frame_len);
                return true;
            }
        } else {
            MPlayer.sleep(2);

            Blob buffer = getFrame();
            if (!playing)
                return true;

            if (!buffer.isEmpty())
                renderTexture(buffer);
        }

        return false;
    }

    /**
     * @param texture                       Texture of the previous frame, closed here. Can be null.
     * @param frame                         RGBA pixels of the frame, rows without padding.
     * @param width                         Frame width.
     * @param height                        Frame height.
     * @return                              Texture of the frame.
     */
    static GraphicsImage replaceTexture(GraphicsImage texture, Blob frame, int width, int height) {
        // TODO(captainurist): no need to copy here.
        int[] pixels = new int[width * height];
        frame.asByteBuffer().asIntBuffer().get(pixels);
        GraphicsImage result = GraphicsImage.create(RgbaImage.copy(pixels, width, height));
        if (texture != null)
            texture.close();
        return result;
    }

    private void closeStream() {
        releaseAVCodec();

        if (audio_data_in_device != null && MPlayer.provider != null)
            MPlayer.provider.deleteStreamingTrack(audio_data_in_device);
        audio_data_in_device = null;
    }

    private void releaseAVCodec() {
        audio.close();
        video.close();

        if (format_ctx != null) {
            // Close the video file
            avformat_close_input(format_ctx);
            mmTrace("close video format context file");
            format_ctx = null;
        }
    }

    private boolean load(String fileName) {
        // Open video file
        if (avformat_open_input(format_ctx, fileName, (AVInputFormat) null, (AVDictionary) null) < 0) {
            mmWarning("ffmpeg: Unable to open input file");
            format_ctx = null; // Freed by avformat_open_input.
            closeStream();
            return false;
        }

        // Retrieve stream information
        if (avformat_find_stream_info(format_ctx, (AVDictionary) null) < 0) {
            mmWarning("ffmpeg: Unable to find stream info");
            closeStream();
            return false;
        }

        // Dump information about file onto standard error
        av_dump_format(format_ctx, 0, fileName, 0);

        audio.open(format_ctx);

        if (!video.open(format_ctx)) {
            mmError("Cannot open video stream: {}", fileName);
            closeStream();
            return false;
        }

        width = video.width;
        height = video.height;

        if (audio.stream_idx >= 0)
            audio_data_in_device = MPlayer.provider.createStreamingTrack16(2, audio.dec_ctx.sample_rate(), 2);

        return true;
    }

    private void stream16(Blob buffer) {
        MPlayer.provider.stream16(audio_data_in_device, buffer.size() / 2, buffer.asByteBuffer());
    }

    /**
     * Decodes the audio of the whole movie ahead of the video, then rewinds.
     *
     * @param queue                         Receives the decoded audio.
     * @return                              False if the rewind failed.
     */
    private boolean queueAudioAndRewind(ArrayDeque<Blob> queue) {
        AVPacket packet = av_packet_alloc();
        while (av_read_frame(format_ctx, packet) >= 0) {
            if (packet.stream_index() == audio.stream_idx) {
                Blob buffer = audio.decodeFrame(packet);
                if (!buffer.isEmpty())
                    queue.add(buffer);
            }
            av_packet_unref(packet);
        }
        av_packet_free(packet);
        mmTrace("Audio Packets Queued");

        // reset video to start
        if (avformat_seek_file(format_ctx, -1, 0, 0, 0, AVSEEK_FLAG_BACKWARD) < 0) {
            mmWarning("Seek to start failed! - Exit Movie");
            return false;
        }
        start_time = System.currentTimeMillis();
        mmTrace("Video stream reset");
        return true;
    }

    private void waitForNextFrame(int lastPts) {
        int desired_frame_number;
        do {
            playback_time = System.currentTimeMillis() - start_time;
            desired_frame_number = (int) (playback_time / video.frame_len);
            MPlayer.sleep(5);
        } while (lastPts == desired_frame_number);
    }

    private void streamAudio(ArrayDeque<Blob> queue, int chunks) {
        // check if anymore sound frames still in decoder
        Blob flushed = audio.decodeFrame(null);
        if (!flushed.isEmpty())
            queue.add(flushed);

        // nwc and intro are 15fps vid but need 30fps sound
        // jvc is 10fps video but need 30 fps sound
        for (int i = 0; i < chunks && !queue.isEmpty(); i++)
            stream16(queue.remove());
    }

    private void renderTexture(Blob buffer) {
        texture = replaceTexture(texture, buffer, width, height);
        render.drawImage(texture, MPlayer.calculateVideoRectangle(this));
    }

    private static class AVStreamWrapper implements AutoCloseable {
        int stream_idx = -1;
        AVStream stream = null;
        AVCodec dec = null;
        AVCodecContext dec_ctx = null;
        final ArrayDeque<Blob> queue = new ArrayDeque<>();

        @Override
        public void close() {
            stream_idx = -1;
            stream = null;
            dec = null;
            if (dec_ctx != null) {
                // Close the codec and free the context.
                avcodec_free_context(dec_ctx);
                dec_ctx = null;
                mmTrace("ffmpeg: close decoder context file");
            }
        }

        boolean open(AVFormatContext format_ctx, int type) {
            dec = new AVCodec((Pointer) null);
            stream_idx = av_find_best_stream(format_ctx, type, -1, -1, dec, 0);
            if (stream_idx < 0) {
                close();
                return false;
            }

            stream = format_ctx.streams(stream_idx);
            dec_ctx = avcodec_alloc_context3(dec);
            if (dec_ctx == null) {
                close();
                return false;
            }

            if (avcodec_parameters_to_context(dec_ctx, stream.codecpar()) < 0) {
                close();
                return false;
            }
            if (avcodec_open2(dec_ctx, dec, (AVDictionary) null) < 0) {
                close();
                return false;
            }

            return true;
        }
    }

    private static final class AVAudioStream extends AVStreamWrapper {
        private SwrContext converter = null;

        @Override
        public void close() {
            if (converter != null) {
                swr_free(converter);
                converter = null;
            }
            super.close();
        }

        boolean open(AVFormatContext format_ctx) {
            if (!open(format_ctx, AVMEDIA_TYPE_AUDIO))
                return false;

            try (AVChannelLayout stereoLayout = new AVChannelLayout()) {
                av_channel_layout_default(stereoLayout, 2);

                converter = new SwrContext();
                int status = swr_alloc_set_opts2(converter,
                        stereoLayout, AV_SAMPLE_FMT_S16, dec_ctx.sample_rate(),
                        dec_ctx.ch_layout(), dec_ctx.sample_fmt(), dec_ctx.sample_rate(), 0, null);
                if (status < 0) {
                    mmWarning("ffmpeg: swr_alloc_set_opts2 failed");
                    close();
                    return false;
                }
            }
            if (swr_init(converter) < 0) {
                mmWarning("ffmpeg: swr_init failed");
                close();
                return false;
            }

            return true;
        }

        Blob decodeFrame(AVPacket avpacket) {
            if (dec_ctx == null)
                return new Blob();

            Blob result = queue.isEmpty() ? new Blob() : queue.remove();

            AVFrame frame = av_frame_alloc();
            if (avcodec_send_packet(dec_ctx, avpacket) >= 0) {
                while (avcodec_receive_frame(dec_ctx, frame) >= 0) {
                    int tmp_size = frame.nb_samples() * 2 * 2;
                    try (BytePointer tmp_buf = new BytePointer(tmp_size);
                            PointerPointer<BytePointer> dst_channels = new PointerPointer<BytePointer>(1)) {
                        dst_channels.put(0, tmp_buf);
                        int got_samples = swr_convert(converter, dst_channels, frame.nb_samples(),
                                frame.extended_data(), frame.nb_samples());
                        if (got_samples > 0) {
                            byte[] data = new byte[tmp_size];
                            tmp_buf.get(data);
                            if (result.isEmpty()) {
                                result = Blob.view(data);
                            } else {
                                queue.add(Blob.view(data));
                            }
                        }
                    }
                }
            }
            av_frame_free(frame);

            return result;
        }
    }

    private static final class AVVideoStream extends AVStreamWrapper {
        Blob last_frame = new Blob();
        double frame_len = 0;
        int width = 0;
        int height = 0;
        private SwsContext converter = null;
        private int format = AV_PIX_FMT_NONE;
        private final int[] linesizes = new int[4];

        @Override
        public void close() {
            if (converter != null) {
                sws_freeContext(converter);
                converter = null;
            }
            super.close();
        }

        boolean open(AVFormatContext format_ctx) {
            if (!open(format_ctx, AVMEDIA_TYPE_VIDEO))
                return false;

            width = dec_ctx.width();
            height = dec_ctx.height();
            format = dec_ctx.pix_fmt();

            frame_len = av_q2d(stream.time_base()) * 1000.;

            converter = sws_getContext(width, height, format, width, height, AV_PIX_FMT_BGR32, SWS_BICUBIC,
                    (SwsFilter) null, (SwsFilter) null, (DoublePointer) null);
            if (converter == null || av_image_fill_linesizes(linesizes, AV_PIX_FMT_RGB32, width) < 0) {
                close();
                return false;
            }

            return true;
        }

        void decodeFrame(AVPacket avpacket) {
            Blob result = queue.isEmpty() ? new Blob() : queue.remove();

            AVFrame frame = av_frame_alloc();
            if (avcodec_send_packet(dec_ctx, avpacket) >= 0) {
                while (avcodec_receive_frame(dec_ctx, frame) >= 0) {
                    if (frame.width() != width || frame.height() != height || frame.format() != format)
                        continue;

                    int size = height * linesizes[0];
                    try (BytePointer tmp_buf = new BytePointer(size * 2L);
                            PointerPointer<BytePointer> data = new PointerPointer<BytePointer>(4);
                            IntPointer dst_linesizes = new IntPointer(linesizes)) {
                        data.put(0, tmp_buf).put(1, (Pointer) null).put(2, (Pointer) null).put(3, (Pointer) null);
                        if (sws_scale(converter, frame.data(), frame.linesize(), 0, frame.height(), data,
                                dst_linesizes) < 0)
                            continue;

                        byte[] pixels = new byte[size];
                        tmp_buf.get(pixels);
                        if (result.isEmpty()) {
                            result = Blob.view(pixels);
                        } else {
                            queue.add(Blob.view(pixels));
                        }
                    }
                }
            }
            av_frame_free(frame);

            if (!result.isEmpty())
                last_frame = result;
        }
    }
}
