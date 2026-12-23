package org.jenroth.media.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.engine.Pid;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundPlaybackResult;
import org.jenroth.media.IAudioDataSource;
import org.jenroth.media.IAudioSample;

class AudioSamplePoolTest {
    private static class FakeSample implements IAudioSample {
        private final List<String> log;
        private final String name;
        boolean opens = true;
        boolean stopped = false;

        FakeSample(List<String> log, String name) {
            this.log = log;
            this.name = name;
        }

        private boolean log(String action) {
            log.add(name + " " + action);
            return true;
        }

        @Override
        public boolean open(IAudioDataSource data_source) {
            return opens;
        }

        @Override
        public boolean isValid() {
            return true;
        }

        @Override
        public boolean isStopped() {
            return stopped;
        }

        @Override
        public boolean play(boolean loop, boolean positioned) {
            return log("play");
        }

        @Override
        public boolean stop() {
            return log("stop");
        }

        @Override
        public boolean pause() {
            return log("pause");
        }

        @Override
        public boolean resume() {
            return log("resume");
        }

        @Override
        public boolean setVolume(float volume) {
            return log("volume");
        }

        @Override
        public boolean setPosition(float x, float y, float z, float max_dist) {
            return true;
        }

        @Override
        public void close() {
            log("close");
        }
    }

    @Test
    void uniqueSoundsAreSkippedWhilePlaying() {
        // A sound that must be unique shouldn't start again until the previous one is over.
        List<String> log = new ArrayList<>();
        AudioSamplePool pool = new AudioSamplePool(false);
        FakeSample first = new FakeSample(log, "first");

        assertEquals(SoundPlaybackResult.SOUND_PLAYBACK_SUCCEEDED,
                pool.playUniqueSoundId(first, null, SoundId.SOUND_error));
        assertEquals(SoundPlaybackResult.SOUND_PLAYBACK_SKIPPED,
                pool.playUniqueSoundId(new FakeSample(log, "second"), null, SoundId.SOUND_error));
        first.stopped = true;
        assertEquals(SoundPlaybackResult.SOUND_PLAYBACK_SUCCEEDED,
                pool.playUniqueSoundId(new FakeSample(log, "third"), null, SoundId.SOUND_error));

        assertEquals(List.of("first play", "second close", "first close", "third play"), log);
    }

    @Test
    void stopPidStopsOnlyThatSource() {
        // Stopping one sound source shouldn't stop the others, and a sample that fails to open shouldn't stay around.
        List<String> log = new ArrayList<>();
        AudioSamplePool pool = new AudioSamplePool(false);
        pool.playUniquePid(new FakeSample(log, "first"), null, Pid.fromPacked(1));
        pool.playUniquePid(new FakeSample(log, "second"), null, Pid.fromPacked(2));
        FakeSample broken = new FakeSample(log, "broken");
        broken.opens = false;
        assertEquals(SoundPlaybackResult.SOUND_PLAYBACK_FAILED, pool.playNew(broken, null));
        log.clear();

        pool.stopPid(Pid.fromPacked(1));
        pool.pause();

        assertEquals(List.of("first stop", "first close", "second pause"), log);
    }
}
