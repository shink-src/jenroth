package org.jenroth.media;

public interface IAudioTrack extends AutoCloseable {
    boolean open(IAudioDataSource data_source);

    boolean isValid();

    boolean play();

    boolean stop();

    boolean pause();

    boolean resume();

    boolean setVolume(float volume);

    float getVolume();

    @Override
    void close();
}
