package org.jenroth.media;

import static org.bytedeco.ffmpeg.global.avutil.AV_LOG_DEBUG;
import static org.bytedeco.ffmpeg.global.avutil.AV_LOG_ERROR;
import static org.bytedeco.ffmpeg.global.avutil.AV_LOG_FATAL;
import static org.bytedeco.ffmpeg.global.avutil.AV_LOG_INFO;
import static org.bytedeco.ffmpeg.global.avutil.AV_LOG_QUIET;
import static org.bytedeco.ffmpeg.global.avutil.AV_LOG_TRACE;
import static org.bytedeco.ffmpeg.global.avutil.AV_LOG_WARNING;
import static org.bytedeco.ffmpeg.global.avutil.av_log_get_level;
import static org.bytedeco.ffmpeg.global.avutil.av_log_set_level;

import org.jenroth.library.logger.LogLevel;
import org.jenroth.library.logger.LogSource;

public class FFmpegLogSource implements LogSource {
    @Override
    public LogLevel level() {
        return translateFFmpegLogLevel(av_log_get_level());
    }

    @Override
    public void setLevel(LogLevel level) {
        av_log_set_level(translateLoggerLogLevel(level));
    }

    public static LogLevel translateFFmpegLogLevel(int level) {
        // Best effort translation here.
        if (level <= AV_LOG_QUIET) {
            return LogLevel.LOG_NONE;
        } else if (level <= AV_LOG_FATAL) {
            return LogLevel.LOG_CRITICAL; // AV_LOG_PANIC & AV_LOG_FATAL are both translated into LOG_CRITICAL.
        } else if (level <= AV_LOG_ERROR) {
            return LogLevel.LOG_ERROR;
        } else if (level <= AV_LOG_WARNING) {
            return LogLevel.LOG_WARNING;
        } else if (level <= AV_LOG_INFO) {
            return LogLevel.LOG_INFO;
        } else if (level <= AV_LOG_DEBUG) {
            return LogLevel.LOG_DEBUG; // AV_LOG_DEBUG & AV_LOG_VERBOSE are both translated into LOG_DEBUG.
        } else {
            return LogLevel.LOG_TRACE;
        }
    }

    public static int translateLoggerLogLevel(LogLevel level) {
        return switch (level) {
            case LOG_TRACE -> AV_LOG_TRACE;
            case LOG_DEBUG -> AV_LOG_DEBUG; // max(AV_LOG_DEBUG, AV_LOG_VERBOSE)
            case LOG_INFO -> AV_LOG_INFO;
            case LOG_WARNING -> AV_LOG_WARNING;
            case LOG_ERROR -> AV_LOG_ERROR;
            case LOG_CRITICAL -> AV_LOG_FATAL; // max(AV_LOG_PANIC, AV_LOG_FATAL)
            case LOG_NONE -> AV_LOG_QUIET;
        };
    }
}
