package org.jenroth.media.audio;

import static org.lwjgl.openal.AL10.AL_FORMAT_STEREO16;
import static org.lwjgl.openal.AL10.alDeleteBuffers;
import static org.lwjgl.openal.AL10.alGenBuffers;
import static org.lwjgl.openal.AL10.alSourceQueueBuffers;
import static org.jenroth.media.audio.OpenALSoundProvider.checkOpenALError;

import java.util.Arrays;
import org.jenroth.media.IAudioDataSource;
import org.jenroth.utility.memory.Blob;

// TODO(Nik-RE-dev): this middleware class is temporary because Media API is not fully
// ready to properly support current use cases
/**
 * Data source that decodes a whole sound into OpenAL buffers on open, so that samples can queue them.
 */
public class OpenALAudioDataSource implements IAudioDataSource {
    protected final IAudioDataSource _baseDataSource;
    protected int[] _buffers = new int[0];

    public OpenALAudioDataSource(IAudioDataSource baseDataSource) {
        _baseDataSource = baseDataSource;
    }

    @Override
    public boolean open() {
        if (_buffers.length != 0)
            return true;

        if (!_baseDataSource.open())
            return false;

        boolean result = true;
        int al_sample_rate = getSampleRate();
        int al_format = OpenALSoundProvider.formatForChannels(getChannelCount(), AL_FORMAT_STEREO16);

        while (true) {
            Blob buffer = _baseDataSource.getNextBuffer();
            if (buffer.isEmpty())
                break;

            if (!OpenALSoundProvider.isContextCurrent()) {
                result = false;
                break;
            }

            int al_buffer = alGenBuffers();
            if (checkOpenALError()) {
                result = false;
                break;
            }

            OpenALSoundProvider.bufferData(al_buffer, al_format, buffer.asByteBuffer(), buffer.size(), al_sample_rate);
            if (checkOpenALError()) {
                result = false;
                break;
            }

            _buffers = Arrays.copyOf(_buffers, _buffers.length + 1);
            _buffers[_buffers.length - 1] = al_buffer;
        }

        _baseDataSource.closeSource();

        return result && _buffers.length != 0;
    }

    @Override
    public void closeSource() {
        _baseDataSource.closeSource();
    }

    @Override
    public void close() {
        _baseDataSource.close();
        if (_buffers.length != 0 && OpenALSoundProvider.isContextCurrent())
            alDeleteBuffers(_buffers);
        _buffers = new int[0];
    }

    @Override
    public int getSampleRate() {
        return _baseDataSource.getSampleRate();
    }

    @Override
    public int getChannelCount() {
        return _baseDataSource.getChannelCount();
    }

    @Override
    public Blob getNextBuffer() {
        return _baseDataSource.getNextBuffer();
    }

    @Override
    public float getDuration() {
        return _baseDataSource.getDuration();
    }

    public boolean linkSource(int al_source) {
        alSourceQueueBuffers(al_source, _buffers);
        return !checkOpenALError();
    }

    public static IAudioDataSource platformDataSourceInitialize(IAudioDataSource baseDataSource) {
        return new OpenALAudioDataSource(baseDataSource);
    }
}
