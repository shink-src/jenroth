package org.jenroth.media;

public interface IAudioTrack extends AutoCloseable {
    boolean Open(IAudioDataSource data_source);

    boolean IsValid();

    boolean Play();

    boolean Stop();

    boolean Pause();

    boolean Resume();

    boolean SetVolume(float volume);

    float GetVolume();

    @Override
    void close();
}
