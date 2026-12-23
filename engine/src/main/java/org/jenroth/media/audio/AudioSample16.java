package org.jenroth.media.audio;

import static org.lwjgl.openal.AL10.AL_BUFFER;
import static org.lwjgl.openal.AL10.AL_FALSE;
import static org.lwjgl.openal.AL10.AL_GAIN;
import static org.lwjgl.openal.AL10.AL_LOOPING;
import static org.lwjgl.openal.AL10.AL_MAX_DISTANCE;
import static org.lwjgl.openal.AL10.AL_PAUSED;
import static org.lwjgl.openal.AL10.AL_PLAYING;
import static org.lwjgl.openal.AL10.AL_POSITION;
import static org.lwjgl.openal.AL10.AL_REFERENCE_DISTANCE;
import static org.lwjgl.openal.AL10.AL_ROLLOFF_FACTOR;
import static org.lwjgl.openal.AL10.AL_SOURCE_RELATIVE;
import static org.lwjgl.openal.AL10.AL_SOURCE_STATE;
import static org.lwjgl.openal.AL10.AL_STOPPED;
import static org.lwjgl.openal.AL10.AL_TRUE;
import static org.lwjgl.openal.AL10.AL_VELOCITY;
import static org.lwjgl.openal.AL10.alDeleteSources;
import static org.lwjgl.openal.AL10.alGenSources;
import static org.lwjgl.openal.AL10.alGetSourcei;
import static org.lwjgl.openal.AL10.alIsSource;
import static org.lwjgl.openal.AL10.alSource3f;
import static org.lwjgl.openal.AL10.alSourcePause;
import static org.lwjgl.openal.AL10.alSourcePlay;
import static org.lwjgl.openal.AL10.alSourceStop;
import static org.lwjgl.openal.AL10.alSourcef;
import static org.lwjgl.openal.AL10.alSourcei;
import static org.jenroth.media.audio.OpenALSoundProvider.MAX_SOUND_DIST;
import static org.jenroth.media.audio.OpenALSoundProvider.REFERENCE_DIST;
import static org.jenroth.media.audio.OpenALSoundProvider.ROLLOFF_FACTOR;
import static org.jenroth.media.audio.OpenALSoundProvider.checkOpenALError;
import static org.jenroth.media.audio.OpenALSoundProvider.setSourceDefaults;

import org.jenroth.library.geometry.Vec3f;
import org.jenroth.media.IAudioDataSource;
import org.jenroth.media.IAudioSample;

public class AudioSample16 implements IAudioSample {
    protected IAudioDataSource pDataSource = null;
    protected int al_source = -1;
    protected Vec3f _position = new Vec3f(0.0f, 0.0f, 0.0f);
    protected float _maxDistance = 0.0f;
    protected float _volume = 0.0f;

    protected void closeSource() {
        pDataSource = null;

        if (isValid()) {
            alSourceStop(al_source);
            checkOpenALError();
            alSourcei(al_source, AL_BUFFER, 0);
            checkOpenALError();
            alDeleteSources(al_source);
            checkOpenALError();
        }

        al_source = -1;
    }

    @Override
    public void close() {
        closeSource();
    }

    protected void defaultSource() {
        assert al_source != -1 : "Cannot default invalid source!";
        setSourceDefaults(al_source);
        alSourcef(al_source, AL_REFERENCE_DISTANCE, REFERENCE_DIST);
        alSourcef(al_source, AL_MAX_DISTANCE, MAX_SOUND_DIST);
        alSourcef(al_source, AL_ROLLOFF_FACTOR, ROLLOFF_FACTOR);
    }

    /**
     * @param data_source                   Source from {@link OpenALAudioDataSource#platformDataSourceInitialize},
     *                                      it stays owned by the caller.
     */
    @Override
    public boolean open(IAudioDataSource data_source) {
        pDataSource = data_source;
        if (pDataSource == null)
            return false;

        OpenALAudioDataSource openalDataSource = (OpenALAudioDataSource) pDataSource;

        if (!openalDataSource.open())
            return false;

        if (!OpenALSoundProvider.isContextCurrent())
            return false;

        al_source = alGenSources();

        // For some obscure reason we sometimes get al_source == -1 even though checkOpenALError() returns false. So we
        // check it too.
        if (checkOpenALError() || al_source == -1)
            return false;

        defaultSource();

        if (!openalDataSource.linkSource(al_source)) {
            closeSource();
            return false;
        }

        return true;
    }

    @Override
    public boolean setPosition(float x, float y, float z, float max_dist) {
        _position = new Vec3f(x, y, z);
        _maxDistance = max_dist;

        if (isValid()) {
            alSource3f(al_source, AL_POSITION, x, y, z);
            alSourcef(al_source, AL_MAX_DISTANCE, max_dist);
            if (checkOpenALError())
                return false;
        }

        return true;
    }

    @Override
    public boolean isValid() {
        return al_source != -1 && OpenALSoundProvider.isContextCurrent() && alIsSource(al_source);
    }

    @Override
    public boolean isStopped() {
        if (!isValid())
            return false;

        return alGetSourcei(al_source, AL_SOURCE_STATE) == AL_STOPPED;
    }

    @Override
    public boolean play(boolean loop, boolean positioned) {
        if (!isValid())
            return false;

        alSourcei(al_source, AL_SOURCE_RELATIVE, positioned ? AL_FALSE : AL_TRUE);
        if (!positioned) {
            alSource3f(al_source, AL_POSITION, 0.f, 0.f, 0.f);
            alSourcef(al_source, AL_MAX_DISTANCE, 2000.f);
        } else {
            alSource3f(al_source, AL_POSITION, _position.x(), _position.y(), _position.z());
            alSourcef(al_source, AL_MAX_DISTANCE, _maxDistance);
        }
        alSource3f(al_source, AL_VELOCITY, 0.f, 0.f, 0.f);
        alSourcef(al_source, AL_GAIN, _volume);
        alSourcei(al_source, AL_LOOPING, loop ? AL_TRUE : AL_FALSE);

        if (alGetSourcei(al_source, AL_SOURCE_STATE) == AL_PLAYING)
            return true;

        alSourcePlay(al_source);
        return !checkOpenALError();
    }

    @Override
    public boolean stop() {
        if (!isValid())
            return false;

        alSourceStop(al_source);
        return !checkOpenALError();
    }

    @Override
    public boolean pause() {
        if (!isValid())
            return false;

        if (alGetSourcei(al_source, AL_SOURCE_STATE) != AL_PLAYING)
            return false;

        alSourcePause(al_source);
        return !checkOpenALError();
    }

    @Override
    public boolean resume() {
        if (!isValid())
            return false;

        if (alGetSourcei(al_source, AL_SOURCE_STATE) != AL_PAUSED)
            return false;

        alSourcePlay(al_source);
        return !checkOpenALError();
    }

    @Override
    public boolean setVolume(float volume) {
        _volume = volume;

        if (isValid()) {
            alSourcef(al_source, AL_GAIN, volume);
            if (checkOpenALError())
                return false;
        }

        return true;
    }

    public static IAudioSample createAudioSample() {
        return new AudioSample16();
    }
}
