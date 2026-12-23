package org.jenroth.media;

import org.jenroth.utility.memory.Blob;

public interface IMovie extends AutoCloseable {
    int getWidth();

    int getHeight();

    void play();

    boolean stop();

    boolean isPlaying();

    Blob getFrame();

    String getFormat();

    void playBink();

    boolean prepare();

    boolean renderFrame();

    @Override
    void close();
}
