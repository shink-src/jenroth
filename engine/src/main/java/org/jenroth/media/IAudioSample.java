package org.jenroth.media;

public interface IAudioSample extends AutoCloseable {
    boolean Open(IAudioDataSource data_source);

    boolean IsValid();

    boolean IsStopped();

    boolean Play(boolean loop, boolean positioned);

    default boolean Play() {
        return Play(false, false);
    }

    boolean Stop();

    boolean Pause();

    boolean Resume();

    boolean SetVolume(float volume);

    boolean SetPosition(float x, float y, float z, float max_dist);

    @Override
    void close();
}
