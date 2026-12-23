package org.jenroth.media;

public interface IAudioSample extends AutoCloseable {
    boolean open(IAudioDataSource data_source);

    boolean isValid();

    boolean isStopped();

    boolean play(boolean loop, boolean positioned);

    default boolean play() {
        return play(false, false);
    }

    boolean stop();

    boolean pause();

    boolean resume();

    boolean setVolume(float volume);

    boolean setPosition(float x, float y, float z, float max_dist);

    @Override
    void close();
}
