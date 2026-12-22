package org.jenroth.media.audio;

import static org.lwjgl.openal.AL10.AL_BUFFERS_PROCESSED;
import static org.lwjgl.openal.AL10.AL_BUFFERS_QUEUED;
import static org.lwjgl.openal.AL10.AL_FALSE;
import static org.lwjgl.openal.AL10.AL_FORMAT_MONO16;
import static org.lwjgl.openal.AL10.AL_FORMAT_STEREO16;
import static org.lwjgl.openal.AL10.AL_GAIN;
import static org.lwjgl.openal.AL10.AL_LOOPING;
import static org.lwjgl.openal.AL10.AL_NO_ERROR;
import static org.lwjgl.openal.AL10.AL_ORIENTATION;
import static org.lwjgl.openal.AL10.AL_PITCH;
import static org.lwjgl.openal.AL10.AL_PLAYING;
import static org.lwjgl.openal.AL10.AL_POSITION;
import static org.lwjgl.openal.AL10.AL_SOURCE_STATE;
import static org.lwjgl.openal.AL10.AL_VELOCITY;
import static org.lwjgl.openal.AL10.alBufferData;
import static org.lwjgl.openal.AL10.alDeleteBuffers;
import static org.lwjgl.openal.AL10.alDeleteSources;
import static org.lwjgl.openal.AL10.alGenBuffers;
import static org.lwjgl.openal.AL10.alGenSources;
import static org.lwjgl.openal.AL10.alGetEnumValue;
import static org.lwjgl.openal.AL10.alGetError;
import static org.lwjgl.openal.AL10.alGetSourcei;
import static org.lwjgl.openal.AL10.alGetString;
import static org.lwjgl.openal.AL10.alIsExtensionPresent;
import static org.lwjgl.openal.AL10.alListener3f;
import static org.lwjgl.openal.AL10.alListenerfv;
import static org.lwjgl.openal.AL10.alSource3f;
import static org.lwjgl.openal.AL10.alSourcePlay;
import static org.lwjgl.openal.AL10.alSourceQueueBuffers;
import static org.lwjgl.openal.AL10.alSourceStop;
import static org.lwjgl.openal.AL10.alSourceUnqueueBuffers;
import static org.lwjgl.openal.AL10.alSourcef;
import static org.lwjgl.openal.AL10.alSourcei;
import static org.lwjgl.openal.ALC10.ALC_DEFAULT_DEVICE_SPECIFIER;
import static org.lwjgl.openal.ALC10.ALC_DEVICE_SPECIFIER;
import static org.lwjgl.openal.ALC10.ALC_FALSE;
import static org.lwjgl.openal.ALC10.alcCloseDevice;
import static org.lwjgl.openal.ALC10.alcCreateContext;
import static org.lwjgl.openal.ALC10.alcDestroyContext;
import static org.lwjgl.openal.ALC10.alcGetString;
import static org.lwjgl.openal.ALC10.alcMakeContextCurrent;
import static org.lwjgl.openal.ALC10.alcOpenDevice;
import static org.lwjgl.openal.ALC11.ALC_ALL_DEVICES_SPECIFIER;
import static org.lwjgl.openal.ALC11.ALC_MONO_SOURCES;
import static org.lwjgl.openal.ALC11.ALC_STEREO_SOURCES;
import static org.lwjgl.openal.SOFTHRTF.ALC_HRTF_SOFT;
import static org.jenroth.library.logger.Logger.MM_ERROR;
import static org.jenroth.library.logger.Logger.MM_INFO;
import static org.jenroth.library.logger.Logger.MM_WARNING;

import java.nio.ByteBuffer;
import java.util.List;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALCCapabilities;
import org.lwjgl.openal.ALUtil;
import org.lwjgl.system.MemoryUtil;

public class OpenALSoundProvider implements AutoCloseable {
    // Sound attenuation factors
    public static final float MAX_SOUND_DIST = 60000.0f;
    public static final float REFERENCE_DIST = 300.0f;
    public static final float ROLLOFF_FACTOR = 1.5f;

    public static class StreamingTrackBuffer {
        public int source_id = 0;
        public int sample_format = 0;
        public int sample_rate = 0;
    }

    private static volatile boolean _contextCurrent = false;

    protected long device = 0;
    protected long context = 0;

    public boolean Initialize(boolean disableHRTF) {
        List<String> device_names = ALUtil.getStringList(0L, ALC_ALL_DEVICES_SPECIFIER);
        if (device_names == null)
            device_names = ALUtil.getStringList(0L, ALC_DEVICE_SPECIFIER);

        if (device_names != null) {
            for (String device_name : device_names)
                MM_INFO("OpenAL: device found \"{}\"", device_name);
        }

        String defname = alcGetString(0L, ALC_DEFAULT_DEVICE_SPECIFIER);

        device = alcOpenDevice(defname);
        if (device == 0) {
            checkOpenALError();
            MM_WARNING("OpenAL: Default sound device not present");
            return false;
        }

        ALCCapabilities capabilities = ALC.createCapabilities(device);

        int[] attrs = new int[7];
        if (disableHRTF) {
            // Disable HRTF so headphones don't sound bad.
            attrs[0] = ALC_HRTF_SOFT;
            attrs[1] = ALC_FALSE;
            attrs[2] = ALC_MONO_SOURCES;
            attrs[3] = 512;
            attrs[4] = ALC_STEREO_SOURCES;
            attrs[5] = 512;
            attrs[6] = 0; // end of list
        }

        context = alcCreateContext(device, attrs);
        if (context == 0) {
            checkOpenALError();
            Release();
            return false;
        }

        if (!alcMakeContextCurrent(context)) {
            checkOpenALError();
            Release();
            return false;
        }

        AL.createCapabilities(capabilities);
        _contextCurrent = true;

        alListener3f(AL_POSITION, 0.f, 0.f, 0.f);
        alListener3f(AL_VELOCITY, 0.f, 0.f, 0.f);
        float[] listenerOri = {0.f, 1.f, 0.f, 0.f, 0.f, -1.f};
        alListenerfv(AL_ORIENTATION, listenerOri);

        return true;
    }

    /**
     * LWJGL throws on any AL call made without a current context, so AL calls must be skipped when this is false.
     *
     * @return                              Whether {@link #Initialize} succeeded and {@link #Release} hasn't been
     *                                      called since.
     */
    public static boolean IsContextCurrent() {
        return _contextCurrent;
    }

    public void SetListenerPosition(float x, float y, float z) {
        if (!_contextCurrent)
            return;

        alListener3f(AL_POSITION, x, y, z);
    }

    public void SetOrientation(float yaw, float pitch) {
        if (!_contextCurrent)
            return;

        float x = (float) Math.cos(pitch) * (float) Math.cos(yaw);
        float y = (float) Math.cos(pitch) * (float) Math.sin(yaw);
        float z = -(float) Math.sin(pitch);

        float[] listenerOri = {x, y, z, 0.f, 0.f, 1.f};
        alListenerfv(AL_ORIENTATION, listenerOri);
    }

    public void Release() {
        if (device == 0)
            return;

        _contextCurrent = false;
        alcMakeContextCurrent(0L);
        AL.setCurrentProcess(null);
        if (context != 0)
            alcDestroyContext(context);
        alcCloseDevice(device);
        context = 0;
        device = 0;
    }

    @Override
    public void close() {
        Release();
    }

    protected void DeleteBuffers(StreamingTrackBuffer track, int type) {
        int count = alGetSourcei(track.source_id, type);
        if (checkOpenALError()) {
            MM_WARNING("OpenAL: Fail to get buffers count.");
            assert false;
        }
        if (count > 0) {
            int[] buffer_ids = new int[count];
            alSourceUnqueueBuffers(track.source_id, buffer_ids);
            if (checkOpenALError()) {
                MM_WARNING("OpenAL: Fail to unqueue buffers.");
                assert false;
            } else {
                alDeleteBuffers(buffer_ids);
                if (checkOpenALError()) {
                    MM_WARNING("OpenAL: Fail to delete buffers.");
                    assert false;
                }
            }
        }
    }

    public void DeleteStreamingTrack(StreamingTrackBuffer track) {
        if (track == null || !_contextCurrent)
            return;

        int status = alGetSourcei(track.source_id, AL_SOURCE_STATE);
        if (status == AL_PLAYING) {
            alSourceStop(track.source_id);
            if (checkOpenALError()) assert false;
        }
        alSourcei(track.source_id, AL_LOOPING, AL_FALSE);
        if (checkOpenALError()) {
            MM_WARNING("OpenAL: Fail to disable looping.");
            assert false;
        }

        DeleteBuffers(track, AL_BUFFERS_PROCESSED);
        DeleteBuffers(track, AL_BUFFERS_QUEUED);

        alDeleteSources(track.source_id);
        if (checkOpenALError()) assert false;
    }

    public StreamingTrackBuffer CreateStreamingTrack16(int num_channels, int sample_rate, int bytes_per_sample) {
        assert bytes_per_sample == 2 : "OpenALSoundProvider: unsupported sample size";

        if (!_contextCurrent)
            return null;

        int sound_format = formatForChannels(num_channels, 0);

        int al_source = alGenSources();
        if (checkOpenALError())
            return null;

        setSourceDefaults(al_source);

        StreamingTrackBuffer ret = new StreamingTrackBuffer();
        ret.source_id = al_source;
        ret.sample_format = sound_format;
        ret.sample_rate = sample_rate;
        return ret;
    }

    /**
     * Queues signed 16-bit samples on a streaming track and starts it if it isn't playing.
     *
     * @param buffer                        Track to queue on, null does nothing.
     * @param num_samples                   Number of 16-bit samples in {@code samples}.
     * @param samples                       Sample data.
     * @param wait                          Whether to block until the track stops playing.
     */
    public void Stream16(StreamingTrackBuffer buffer, int num_samples, ByteBuffer samples, boolean wait) {
        if (buffer == null)
            return;

        int bytes_per_sample = 2;

        DeleteBuffers(buffer, AL_BUFFERS_PROCESSED);

        int al_buffer = alGenBuffers();
        bufferData(al_buffer, buffer.sample_format, samples, num_samples * bytes_per_sample, buffer.sample_rate);
        if (checkOpenALError()) {
            alDeleteBuffers(al_buffer);
            return;
        }

        alSourceQueueBuffers(buffer.source_id, al_buffer);
        if (checkOpenALError()) {
            alDeleteBuffers(al_buffer);
            return;
        }

        int status = alGetSourcei(buffer.source_id, AL_SOURCE_STATE);
        if (status != AL_PLAYING) {
            alSourcePlay(buffer.source_id);
            if (checkOpenALError())
                assert false;

            if (wait) {
                do {
                    status = alGetSourcei(buffer.source_id, AL_SOURCE_STATE);
                } while (status == AL_PLAYING);
            }
        }
    }

    public void Stream16(StreamingTrackBuffer buffer, int num_samples, ByteBuffer samples) {
        Stream16(buffer, num_samples, samples, false);
    }

    public static void setSourceDefaults(int al_source) {
        alSourcei(al_source, AL_LOOPING, AL_FALSE);
        alSourcef(al_source, AL_PITCH, 1.f);
        alSourcef(al_source, AL_GAIN, 1.f);
        alSource3f(al_source, AL_POSITION, 0.f, 0.f, 0.f);
        alSource3f(al_source, AL_VELOCITY, 0.f, 0.f, 0.f);
    }

    public static boolean checkOpenALError() {
        if (!_contextCurrent)
            return true;

        int code1 = alGetError();
        if (code1 == AL_NO_ERROR)
            return false;

        String message = alGetString(code1);
        MM_WARNING("OpenAL: error #{} \"{}\"", code1, message != null ? message : "");

        return true;
    }

    static int formatForChannels(int num_channels, int format) {
        switch (num_channels) {
            case 1:
                return AL_FORMAT_MONO16;
            case 2:
                return AL_FORMAT_STEREO16;
            default:
                if (_contextCurrent && alIsExtensionPresent("AL_EXT_MCFORMATS")) {
                    switch (num_channels) {
                        case 4 -> format = alGetEnumValue("AL_FORMAT_QUAD16");
                        case 6 -> format = alGetEnumValue("AL_FORMAT_51CHN16");
                        case 7 -> format = alGetEnumValue("AL_FORMAT_61CHN16");
                        case 8 -> format = alGetEnumValue("AL_FORMAT_71CHN16");
                        default -> {}
                    }
                }
                MM_ERROR("Unsupported number of audio channels: {}", num_channels);
                return format;
        }
    }

    // alBufferData needs off-heap memory.
    static void bufferData(int al_buffer, int format, ByteBuffer data, int size, int sample_rate) {
        ByteBuffer direct = MemoryUtil.memAlloc(size);
        try {
            direct.put(0, data, data.position(), size);
            alBufferData(al_buffer, format, direct, sample_rate);
        } finally {
            MemoryUtil.memFree(direct);
        }
    }
}
