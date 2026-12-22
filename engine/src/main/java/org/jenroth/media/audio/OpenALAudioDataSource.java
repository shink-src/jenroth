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
    public boolean Open() {
        if (_buffers.length != 0)
            return true;

        if (!_baseDataSource.Open())
            return false;

        boolean result = true;
        int al_sample_rate = GetSampleRate();
        int al_format = OpenALSoundProvider.formatForChannels(GetChannelCount(), AL_FORMAT_STEREO16);

        while (true) {
            Blob buffer = _baseDataSource.GetNextBuffer();
            if (buffer.isEmpty())
                break;

            if (!OpenALSoundProvider.IsContextCurrent()) {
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

        _baseDataSource.Close();

        return result && _buffers.length != 0;
    }

    @Override
    public void Close() {
        _baseDataSource.Close();
    }

    @Override
    public void close() {
        _baseDataSource.close();
        if (_buffers.length != 0 && OpenALSoundProvider.IsContextCurrent())
            alDeleteBuffers(_buffers);
        _buffers = new int[0];
    }

    @Override
    public int GetSampleRate() {
        return _baseDataSource.GetSampleRate();
    }

    @Override
    public int GetChannelCount() {
        return _baseDataSource.GetChannelCount();
    }

    @Override
    public Blob GetNextBuffer() {
        return _baseDataSource.GetNextBuffer();
    }

    @Override
    public float GetDuration() {
        return _baseDataSource.GetDuration();
    }

    public boolean linkSource(int al_source) {
        alSourceQueueBuffers(al_source, _buffers);
        return !checkOpenALError();
    }

    public static IAudioDataSource PlatformDataSourceInitialize(IAudioDataSource baseDataSource) {
        return new OpenALAudioDataSource(baseDataSource);
    }
}
