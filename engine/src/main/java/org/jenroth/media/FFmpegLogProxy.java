package org.jenroth.media;

import static org.jenroth.library.logger.Logger.MM_LOG_IN;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.bytedeco.ffmpeg.avutil.LogCallback;
import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacpp.BytePointer;
import org.jenroth.library.logger.LogCategory;

/**
 * Forwards FFmpeg log messages into the logger, under the {@code ffmpeg} category. Only one instance can exist at a
 * time.
 */
public class FFmpegLogProxy implements AutoCloseable {
    // Category should be a global so that it's registered at program startup.
    private static final FFmpegLogSource globalFFmpegLogSource = new FFmpegLogSource();
    private static final LogCategory globalFFmpegLogCategory = new LogCategory("ffmpeg", globalFFmpegLogSource);

    // Access to global logger ptr must be serialized, so we need a global mutex.
    private static final Object globalFFmpegLogMutex = new Object();
    private static FFmpegLogProxy globalFFmpegLogger = null;

    // Bytedeco's LogCallback formats the va_list in native code, avoiding ABI mismatches passing va_list across JNI.
    private static final LogCallback ffmpegLogCallback = new LogCallback() {
        @Override
        public void call(int level, BytePointer msg) {
            synchronized (globalFFmpegLogMutex) {
                if (globalFFmpegLogger != null)
                    globalFFmpegLogger.log(level, msg == null || msg.isNull() ? "" : msg.getString(StandardCharsets.UTF_8));
            }
        }
    };

    private final Map<Long, StringBuilder> _messageByThreadId = new HashMap<>();

    public FFmpegLogProxy() {
        synchronized (globalFFmpegLogMutex) {
            assert globalFFmpegLogger == null;
            globalFFmpegLogger = this;
        }

        avutil.logCallback(ffmpegLogCallback);
        avutil.setLogCallback(ffmpegLogCallback);
    }

    @Override
    public void close() {
        org.bytedeco.ffmpeg.presets.avutil.av_log_set_callback(
                org.bytedeco.ffmpeg.presets.avutil.av_log_default_callback());

        synchronized (globalFFmpegLogMutex) {
            assert globalFFmpegLogger == this;
            globalFFmpegLogger = null;
        }
    }

    public void log(int level, String text) {
        long threadId = Thread.currentThread().threadId();
        StringBuilder message = _messageByThreadId.computeIfAbsent(threadId, id -> new StringBuilder());

        message.append(text);
        int end = message.length() - 1;
        if (end >= 0 && message.charAt(end) == '\n') {
            message.setLength(end); // Drop the '\n'.
            MM_LOG_IN(globalFFmpegLogCategory, FFmpegLogSource.translateFFmpegLogLevel(level), "{}",
                    message.toString());
            message.setLength(0);
        }

        if (message.isEmpty())
            _messageByThreadId.remove(threadId);
    }
}
