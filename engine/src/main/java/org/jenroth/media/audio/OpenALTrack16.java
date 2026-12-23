package org.jenroth.media.audio;

import static org.lwjgl.openal.AL10.AL_BUFFERS_PROCESSED;
import static org.lwjgl.openal.AL10.AL_FORMAT_STEREO16;
import static org.lwjgl.openal.AL10.AL_GAIN;
import static org.lwjgl.openal.AL10.AL_PLAYING;
import static org.lwjgl.openal.AL10.AL_SIZE;
import static org.lwjgl.openal.AL10.AL_SOURCE_RELATIVE;
import static org.lwjgl.openal.AL10.AL_SOURCE_STATE;
import static org.lwjgl.openal.AL10.AL_TRUE;
import static org.lwjgl.openal.AL10.alDeleteBuffers;
import static org.lwjgl.openal.AL10.alDeleteSources;
import static org.lwjgl.openal.AL10.alGenBuffers;
import static org.lwjgl.openal.AL10.alGenSources;
import static org.lwjgl.openal.AL10.alGetBufferi;
import static org.lwjgl.openal.AL10.alGetSourcef;
import static org.lwjgl.openal.AL10.alGetSourcei;
import static org.lwjgl.openal.AL10.alIsSource;
import static org.lwjgl.openal.AL10.alSourcePause;
import static org.lwjgl.openal.AL10.alSourcePlay;
import static org.lwjgl.openal.AL10.alSourceQueueBuffers;
import static org.lwjgl.openal.AL10.alSourceStop;
import static org.lwjgl.openal.AL10.alSourceUnqueueBuffers;
import static org.lwjgl.openal.AL10.alSourcef;
import static org.lwjgl.openal.AL10.alSourcei;
import static org.jenroth.library.logger.Logger.mmWarning;
import static org.jenroth.media.audio.OpenALSoundProvider.checkOpenALError;
import static org.jenroth.media.audio.OpenALSoundProvider.setSourceDefaults;

import org.jenroth.media.AudioBufferDataSource;
import org.jenroth.media.IAudioDataSource;
import org.jenroth.media.IAudioTrack;
import org.jenroth.utility.memory.Blob;

/**
 * Looping music track, streamed into OpenAL buffers from a background thread.
 */
public class OpenALTrack16 implements IAudioTrack {
    protected IAudioDataSource pDataSource = null;
    protected final OpenALUpdateThread updater = new OpenALUpdateThread();
    protected int al_format = AL_FORMAT_STEREO16;
    protected int al_source = -1;
    protected int al_sample_rate = 0;
    protected long uiReservedData = 0;
    protected long uiReservedDataMinimum = 0;
    private final Object mutex = new Object(); // Protects pDataSource access.

    @Override
    public boolean open(IAudioDataSource data_source) {
        pDataSource = data_source;
        if (pDataSource == null)
            return false;

        if (!pDataSource.open())
            return false;

        if (!OpenALSoundProvider.isContextCurrent())
            return false;

        al_source = alGenSources();
        if (checkOpenALError())
            return false;

        setSourceDefaults(al_source);
        alSourcei(al_source, AL_SOURCE_RELATIVE, AL_TRUE);

        al_sample_rate = pDataSource.getSampleRate();

        uiReservedData = 0;
        uiReservedDataMinimum = 1000L * (al_sample_rate / 1000) * 4;

        return true;
    }

    @Override
    public boolean isValid() {
        return al_source != -1 && OpenALSoundProvider.isContextCurrent() && alIsSource(al_source);
    }

    @Override
    public boolean play() {
        if (!isValid())
            return false;

        if (alGetSourcei(al_source, AL_SOURCE_STATE) == AL_PLAYING)
            return true;

        boolean updateSucceeded;
        synchronized (mutex) {
            updateSucceeded = update();
        }

        if (!updateSucceeded) {
            closeSource();
            return false;
        }

        alSourcePlay(al_source);
        if (checkOpenALError())
            return false;

        updater.start(10, () -> {
            synchronized (mutex) {
                update();
            }
        });

        return true;
    }

    @Override
    public boolean stop() {
        if (!isValid())
            return false;

        closeSource();

        return true;
    }

    @Override
    public boolean pause() {
        if (!isValid())
            return false;

        alSourcePause(al_source);
        if (checkOpenALError())
            return false;

        updater.stop();

        return true;
    }

    @Override
    public boolean resume() {
        return play();
    }

    @Override
    public boolean setVolume(float volume) {
        if (!isValid())
            return false;

        alSourcef(al_source, AL_GAIN, volume);
        return !checkOpenALError();
    }

    @Override
    public float getVolume() {
        if (!isValid())
            return 0.f;

        float volume = alGetSourcef(al_source, AL_GAIN);
        if (checkOpenALError())
            volume = 0.f;
        return volume;
    }

    protected void closeSource() {
        updater.stop();

        synchronized (mutex) {
            if (pDataSource != null)
                pDataSource.closeSource();
        }

        if (isValid()) {
            alSourceStop(al_source);
            checkOpenALError();
            drainBuffers(); // A stopped source reports all of its queued buffers as processed.
            alDeleteSources(al_source);
            checkOpenALError();
        }

        al_source = -1;
        al_sample_rate = 0;
        uiReservedData = 0;
        uiReservedDataMinimum = 0;
    }

    @Override
    public void close() {
        closeSource();
        if (pDataSource != null)
            pDataSource.close();
        pDataSource = null;
    }

    protected void drainBuffers() {
        int num_processed_buffers = alGetSourcei(al_source, AL_BUFFERS_PROCESSED);
        if (checkOpenALError()) {
            mmWarning("OpenAL: Failed to get played buffers");
            return;
        }

        for (int i = 0; i < num_processed_buffers; i++) {
            int buffer = alSourceUnqueueBuffers(al_source);
            if (checkOpenALError()) {
                mmWarning("OpenAL: Failed to unqueue played buffer");
            } else {
                int size = alGetBufferi(buffer, AL_SIZE);
                uiReservedData -= size;
                alDeleteBuffers(buffer);
                if (checkOpenALError())
                    mmWarning("OpenAL: Failed to delete played buffer");
            }
        }
    }

    protected boolean update() {
        drainBuffers();

        while (uiReservedData < uiReservedDataMinimum) {
            Blob buffer = pDataSource.getNextBuffer();

            if (buffer.isEmpty()) {
                pDataSource.closeSource();
                if (!pDataSource.open())
                    return false;

                buffer = pDataSource.getNextBuffer();
                if (buffer.isEmpty())
                    return false;
            }

            int al_buffer = alGenBuffers();
            if (checkOpenALError())
                return false;

            OpenALSoundProvider.bufferData(al_buffer, al_format, buffer.asByteBuffer(), buffer.size(), al_sample_rate);
            if (checkOpenALError())
                return false;

            alSourceQueueBuffers(al_source, al_buffer);
            if (checkOpenALError())
                return false;

            uiReservedData += buffer.size();
        }

        return true;
    }

    public static IAudioTrack createAudioTrack(Blob data) {
        IAudioTrack track = new OpenALTrack16();

        IAudioDataSource source = AudioBufferDataSource.createAudioBufferDataSource(data);
        if (!track.open(source)) {
            track.close();
            track = null;
        }

        return track;
    }
}
