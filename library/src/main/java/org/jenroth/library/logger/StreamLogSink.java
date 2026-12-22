package org.jenroth.library.logger;

import org.jenroth.utility.streams.OutputStream;

/**
 * Log sink that writes into an {@link OutputStream}, in the default {@code spdlog} line format.
 */
public class StreamLogSink implements LogSink {
    private final OutputStream _stream;
    private final boolean _ownsStream;

    /**
     * @param stream                        Stream to write into, which the caller keeps ownership of.
     */
    public StreamLogSink(OutputStream stream) {
        this(stream, false);
    }

    protected StreamLogSink(OutputStream stream, boolean ownsStream) {
        assert stream != null;
        _stream = stream;
        _ownsStream = ownsStream;
    }

    /**
     * @param stream                        Stream to write into.
     * @return                              Sink that closes {@code stream} when it is closed.
     */
    public static StreamLogSink owning(OutputStream stream) {
        return new StreamLogSink(stream, true);
    }

    @Override
    public void write(LogCategory category, LogLevel level, String message) {
        _stream.write(LogLineFormatter.format(category, level, message, false));
        _stream.flush();
    }

    @Override
    public void close() {
        if (_ownsStream)
            _stream.close();
    }
}
