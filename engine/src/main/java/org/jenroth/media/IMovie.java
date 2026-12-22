package org.jenroth.media;

import org.jenroth.utility.memory.Blob;

public interface IMovie extends AutoCloseable {
    int GetWidth();

    int GetHeight();

    void Play();

    boolean Stop();

    boolean IsPlaying();

    Blob GetFrame();

    String GetFormat();

    void PlayBink();

    boolean prepare();

    boolean renderFrame();

    @Override
    void close();
}
