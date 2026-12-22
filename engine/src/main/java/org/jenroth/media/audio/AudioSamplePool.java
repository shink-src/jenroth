package org.jenroth.media.audio;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;

import org.jenroth.engine.Pid;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundPlaybackResult;
import org.jenroth.media.IAudioDataSource;
import org.jenroth.media.IAudioSample;

/**
 * Samples that are currently playing. The pool owns every sample passed into it, and closes it once it's done.
 */
public class AudioSamplePool {
    private record Entry(IAudioSample samplePtr, SoundId id, Pid pid) {}

    private final List<Entry> _samplePool = new ArrayList<>();
    private final boolean _looping;

    public AudioSamplePool(boolean looping) {
        _looping = looping;
    }

    public SoundPlaybackResult playNew(IAudioSample sample, IAudioDataSource source) {
        return playNew(sample, source, false);
    }

    public SoundPlaybackResult playNew(IAudioSample sample, IAudioDataSource source, boolean positional) {
        update();
        return play(sample, source, SoundId.SOUND_Invalid, new Pid(), positional);
    }

    public SoundPlaybackResult playUniqueSoundId(IAudioSample sample, IAudioDataSource source, SoundId id) {
        return playUniqueSoundId(sample, source, id, false);
    }

    public SoundPlaybackResult playUniqueSoundId(IAudioSample sample, IAudioDataSource source, SoundId id,
            boolean positional) {
        update();
        for (Entry entry : _samplePool) {
            if (entry.id().equals(id)) {
                sample.close();
                return SoundPlaybackResult.SOUND_PLAYBACK_SKIPPED;
            }
        }
        return play(sample, source, id, new Pid(), positional);
    }

    public SoundPlaybackResult playUniquePid(IAudioSample sample, IAudioDataSource source, Pid pid) {
        return playUniquePid(sample, source, pid, false);
    }

    public SoundPlaybackResult playUniquePid(IAudioSample sample, IAudioDataSource source, Pid pid,
            boolean positional) {
        update();
        for (Entry entry : _samplePool) {
            if (entry.pid().equals(pid)) {
                sample.close();
                return SoundPlaybackResult.SOUND_PLAYBACK_SKIPPED;
            }
        }
        return play(sample, source, SoundId.SOUND_Invalid, pid, positional);
    }

    public void pause() {
        update();
        for (Entry entry : _samplePool)
            entry.samplePtr().Pause();
    }

    public void resume() {
        update();
        for (Entry entry : _samplePool)
            entry.samplePtr().Resume();
    }

    public void stop() {
        for (Entry entry : _samplePool) {
            entry.samplePtr().Stop();
            entry.samplePtr().close();
        }
        _samplePool.clear();
    }

    public void stopSoundId(SoundId soundId) {
        assert !soundId.equals(SoundId.SOUND_Invalid);

        stopIf(entry -> entry.id().equals(soundId));
    }

    public void stopPid(Pid pid) {
        assert !pid.equals(new Pid());

        stopIf(entry -> entry.pid().equals(pid));
    }

    public void update() {
        for (Iterator<Entry> it = _samplePool.iterator(); it.hasNext();) {
            Entry entry = it.next();
            if (entry.samplePtr().IsStopped()) {
                entry.samplePtr().close();
                it.remove();
            }
        }
    }

    public void setVolume(float value) {
        for (Entry entry : _samplePool)
            entry.samplePtr().SetVolume(value);
    }

    private SoundPlaybackResult play(IAudioSample sample, IAudioDataSource source, SoundId id, Pid pid,
            boolean positional) {
        if (!sample.Open(source)) {
            sample.close();
            return SoundPlaybackResult.SOUND_PLAYBACK_FAILED;
        }
        sample.Play(_looping, positional);
        _samplePool.add(new Entry(sample, id, pid));
        return SoundPlaybackResult.SOUND_PLAYBACK_SUCCEEDED;
    }

    private void stopIf(Predicate<Entry> predicate) {
        for (Iterator<Entry> it = _samplePool.iterator(); it.hasNext();) {
            Entry entry = it.next();
            if (predicate.test(entry)) {
                entry.samplePtr().Stop();
                entry.samplePtr().close();
                it.remove();
            }
        }
    }
}
