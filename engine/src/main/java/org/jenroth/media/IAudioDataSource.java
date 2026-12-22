package org.jenroth.media;

import org.jenroth.utility.memory.Blob;

/**
 * Source of decoded audio. {@link #Close} stops decoding, and {@link #Open} can be called again after it.
 * {@link #close} releases every resource for good.
 */
public interface IAudioDataSource extends AutoCloseable {
    boolean Open();

    void Close();

    int GetSampleRate();

    int GetChannelCount();

    /**
     * @return                              Next buffer of signed 16-bit samples, empty at the end of the source.
     */
    Blob GetNextBuffer();

    /**
     * @return                              Duration in seconds.
     */
    float GetDuration();

    @Override
    default void close() {
        Close();
    }
}
