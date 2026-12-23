package org.jenroth.media;

import org.jenroth.utility.memory.Blob;

/**
 * Source of decoded audio. {@link #Close} stops decoding, and {@link #open} can be called again after it.
 * {@link #close} releases every resource for good.
 */
public interface IAudioDataSource extends AutoCloseable {
    boolean open();

    void closeSource();

    int getSampleRate();

    int getChannelCount();

    /**
     * @return                              Next buffer of signed 16-bit samples, empty at the end of the source.
     */
    Blob getNextBuffer();

    /**
     * @return                              Duration in seconds.
     */
    float getDuration();

    @Override
    default void close() {
        closeSource();
    }
}
