package org.jenroth.media;

import org.jenroth.utility.memory.Blob;

public interface IVideoDataSource extends AutoCloseable {
    boolean Open();

    void Close();

    int GetFrameRate();

    int GetWidth();

    int GetHeight();

    Blob GetNextFrame();

    @Override
    default void close() {
        Close();
    }
}
