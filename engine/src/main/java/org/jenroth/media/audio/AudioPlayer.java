package org.jenroth.media.audio;

import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.objects.SpriteObject.pSpriteObjects;
import static org.jenroth.engine.resources.EngineFileSystem.dfs;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.library.logger.Logger.MM_TRACE;
import static org.jenroth.library.logger.Logger.MM_WARNING;
import static org.jenroth.media.AudioBufferDataSource.CreateAudioBufferDataSource;
import static org.jenroth.media.audio.AudioSample16.CreateAudioSample;
import static org.jenroth.media.audio.OpenALAudioDataSource.PlatformDataSourceInitialize;
import static org.jenroth.media.audio.OpenALSoundProvider.MAX_SOUND_DIST;
import static org.jenroth.media.audio.OpenALTrack16.CreateAudioTrack;
import static org.jenroth.media.audio.SoundList.pSoundList;

import org.jenroth.application.GameConfig;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.MapId;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.Pid;
import org.jenroth.engine.data.MusicId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundPlaybackMode;
import org.jenroth.engine.data.SoundPlaybackResult;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.gui.ScreenType;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.snd.SndReader;
import org.jenroth.media.IAudioSample;
import org.jenroth.media.IAudioTrack;
import org.jenroth.media.MPlayer;
import org.jenroth.utility.memory.Blob;

public class AudioPlayer implements AutoCloseable {
    public static AudioPlayer pAudioPlayer;
    static AudioPlayerDeps deps = new AudioPlayerDeps() {};

    private static final float[] pSoundVolumeLevels = {
        0.0000000f, 0.1099999f, 0.2199999f, 0.3300000f, 0.4399999f,
        0.5500000f, 0.6600000f, 0.7699999f, 0.8799999f, 0.9700000f
    };

    private static final Pid FAKE_HOUSE_DOOR_PID = Pid.fromPacked(-7);
    private static final Pid FAKE_HOUSE_SPEECH_PID = Pid.fromPacked(-6);

    protected boolean bPlayerReady = false;
    protected MusicId currentMusicTrack = MusicId.MUSIC_INVALID;
    protected float uMasterVolume = 0;
    protected float uMusicVolume = 0;
    protected float uVoiceVolume = 0;
    protected IAudioTrack pCurrentMusicTrack;

    protected final AudioSamplePool _voiceSoundPool = new AudioSamplePool(false);
    protected final AudioSamplePool _regularSoundPool = new AudioSamplePool(false);
    protected final AudioSamplePool _loopingSoundPool = new AudioSamplePool(true);
    protected IAudioSample _currentWalkingSample;
    protected final SndReader _sndReader = new SndReader();

    public void Initialize() {
        currentMusicTrack = MusicId.MUSIC_INVALID;
        uMasterVolume = 127;

        UpdateVolumeFromConfig();
        _sndReader.open(dfs.read("sounds/audio.snd"));

        bPlayerReady = true;
    }

    public void UpdateVolumeFromConfig() {
        GameConfig config = deps.config();
        SetMasterVolume(config.settings.SoundLevel.value());
        SetVoiceVolume(config.settings.VoiceLevel.value());
        SetMusicVolume(config.settings.MusicLevel.value());
    }

    public Blob LoadSound(String pSoundName) {
        if (!_sndReader.exists(pSoundName)) {
            MM_WARNING("AudioPlayer: {} can't load sound header!", pSoundName);
            return new Blob();
        }

        return _sndReader.read(pSoundName);
    }

    public void SetMasterVolume(int level) {
        level = Math.clamp(level, 0, 9);
        uMasterVolume = pSoundVolumeLevels[level];

        _regularSoundPool.setVolume(uMasterVolume);
        _loopingSoundPool.setVolume(uMasterVolume);
        if (_currentWalkingSample != null)
            _currentWalkingSample.SetVolume(uMasterVolume);
    }

    public void SetVoiceVolume(int level) {
        level = Math.clamp(level, 0, 9);
        uVoiceVolume = pSoundVolumeLevels[level];

        _voiceSoundPool.setVolume(uVoiceVolume);
    }

    public void SetMusicVolume(int level) {
        level = Math.clamp(level, 0, 9);
        uMusicVolume = pSoundVolumeLevels[level];

        if (pCurrentMusicTrack == null)
            return;

        pCurrentMusicTrack.SetVolume(uMusicVolume);
        if (level == 0) {
            MusicPause();
        } else {
            MusicResume();
        }
    }

    public void MusicPlayTrack(MusicId eTrack) {
        if (currentMusicTrack == eTrack)
            return;

        if (bPlayerReady && !deps.config().debug.NoSound.value()) {
            if (pCurrentMusicTrack != null)
                pCurrentMusicTrack.Stop();
            currentMusicTrack = MusicId.MUSIC_INVALID;

            String file_path = "music/" + eTrack.value() + ".mp3";
            if (!dfs.exists(file_path)) {
                MM_WARNING("AudioPlayer: {} not found", file_path);
                return;
            }

            if (pCurrentMusicTrack != null)
                pCurrentMusicTrack.close();
            pCurrentMusicTrack = createTrack(dfs.read(file_path));
            if (pCurrentMusicTrack != null) {
                currentMusicTrack = eTrack;

                pCurrentMusicTrack.SetVolume(uMusicVolume);
                pCurrentMusicTrack.Play();
                if (uMusicVolume == 0.0f)
                    pCurrentMusicTrack.Pause();
            }
        }
    }

    public void MusicStart() {}

    public void MusicStop() {
        if (pCurrentMusicTrack == null)
            return;

        pCurrentMusicTrack.Stop();
        pCurrentMusicTrack.close();
        pCurrentMusicTrack = null;
        currentMusicTrack = MusicId.MUSIC_INVALID;
    }

    public void MusicPause() {
        if (pCurrentMusicTrack == null)
            return;

        pCurrentMusicTrack.Pause();
    }

    public void MusicResume() {
        if (pCurrentMusicTrack == null)
            return;

        if (!pCurrentMusicTrack.Resume()) {
            MusicId playedMusicTrack = currentMusicTrack;
            if (currentMusicTrack != MusicId.MUSIC_INVALID) {
                MusicStop();
                MusicPlayTrack(playedMusicTrack);
            }
        }
    }

    public void UpdateSounds() {
        float pitch = (float) (Math.PI * pParty._viewPitch / 1024.0);
        float yaw = (float) (Math.PI * pParty._viewYaw / 1024.0);

        MPlayer.provider.SetOrientation(yaw, pitch);
        MPlayer.provider.SetListenerPosition(pParty.pos.x(), pParty.pos.y(), pParty.pos.z());

        _voiceSoundPool.update();
        _regularSoundPool.update();
        _loopingSoundPool.update();

        if (deps.currentScreenType() != ScreenType.SCREEN_GAME)
            stopWalkingSounds();
        if (_currentWalkingSample != null && _currentWalkingSample.IsStopped())
            releaseWalkingSample();
    }

    public void pauseAllSounds() {
        _voiceSoundPool.pause();
        _regularSoundPool.pause();
        _loopingSoundPool.pause();
        if (_currentWalkingSample != null)
            _currentWalkingSample.Pause();
    }

    public void pauseLooping() {
        _loopingSoundPool.pause();
    }

    public void resumeSounds() {
        _voiceSoundPool.resume();
        _regularSoundPool.resume();
        _loopingSoundPool.resume();
        if (_currentWalkingSample != null)
            _currentWalkingSample.Resume();
    }

    public void stopSounds() {
        if (!bPlayerReady)
            return;

        _voiceSoundPool.stop();
        _regularSoundPool.stop();
        _loopingSoundPool.stop();
        releaseWalkingSample();
    }

    public void stopVoiceSounds() {
        if (!bPlayerReady)
            return;

        _voiceSoundPool.stop();
    }

    public void stopWalkingSounds() {
        if (!bPlayerReady)
            return;

        releaseWalkingSample();
    }

    public boolean isWalkingSoundPlays() {
        if (_currentWalkingSample != null)
            return !_currentWalkingSample.IsStopped();
        return false;
    }

    /**
     * Returns length of sound in seconds.
     *
     * @param eSoundID                      ID of sound.
     */
    public float getSoundLength(SoundId eSoundID) {
        SoundInfo si = pSoundList.soundInfo(eSoundID);
        if (si == null) {
            MM_WARNING("AudioPlayer: sound id {} not found", eSoundID.value());
            return 0.0f;
        }

        if (si.dataSource == null) {
            // if the sound hasnt been used before - load it
            if (!loadSoundDataSource(si))
                return 0.0f;

            // then force the sample to load/play to save codec info
            IAudioSample sample = createSample();
            sample.SetVolume(0);
            _regularSoundPool.playNew(sample, si.dataSource);
        }

        return si.dataSource.GetDuration();
    }

    public void playSound(SoundId eSoundID, SoundPlaybackMode mode) {
        playSound(eSoundID, mode, new Pid());
    }

    /**
     * Play sound.
     *
     * @param eSoundID                      ID of sound.
     * @param mode                          Playback mode.
     * @param pid                           `Pid` of sound source.
     */
    public void playSound(SoundId eSoundID, SoundPlaybackMode mode, Pid pid) {
        if (!bPlayerReady)
            return;

        // TODO(pskelton): do we need to reinstate this optimisation? dropped to allow better sound tracing
        if (/*engine->config->settings.SoundLevel.value() < 1 ||*/ eSoundID.equals(SoundId.SOUND_Invalid))
            return;

        SoundInfo si = pSoundList.soundInfo(eSoundID);
        if (si == null) {
            MM_WARNING("AudioPlayer: sound id {} not found", eSoundID.value());
            return;
        }

        if (!loadSoundDataSource(si))
            return;

        IAudioSample sample = createSample();

        SoundPlaybackResult result = SoundPlaybackResult.SOUND_PLAYBACK_INVALID;
        sample.SetVolume(uMasterVolume);

        if (mode == SoundPlaybackMode.SOUND_MODE_UI) {
            result = _regularSoundPool.playNew(sample, si.dataSource);
        } else if (mode == SoundPlaybackMode.SOUND_MODE_EXCLUSIVE) {
            _regularSoundPool.stopSoundId(eSoundID);
            result = _regularSoundPool.playUniqueSoundId(sample, si.dataSource, eSoundID);
        } else if (mode == SoundPlaybackMode.SOUND_MODE_NON_RESETTABLE) {
            result = _regularSoundPool.playUniqueSoundId(sample, si.dataSource, eSoundID);
        } else if (mode == SoundPlaybackMode.SOUND_MODE_WALKING) {
            stopWalkingSounds();
            if (sample.Open(si.dataSource)) {
                _currentWalkingSample = sample;
                _currentWalkingSample.Play();
            } else {
                sample.close();
            }
        } else if (mode == SoundPlaybackMode.SOUND_MODE_MUSIC) {
            sample.SetVolume(uMusicVolume);
            _regularSoundPool.stopSoundId(eSoundID);
            result = _regularSoundPool.playUniqueSoundId(sample, si.dataSource, eSoundID);
        } else if (mode == SoundPlaybackMode.SOUND_MODE_SPEECH) {
            sample.SetVolume(uVoiceVolume);
            _regularSoundPool.stopSoundId(eSoundID);
            result = _regularSoundPool.playUniqueSoundId(sample, si.dataSource, eSoundID);
        } else if (mode == SoundPlaybackMode.SOUND_MODE_HOUSE_DOOR
                || mode == SoundPlaybackMode.SOUND_MODE_HOUSE_SPEECH) {
            pid = mode == SoundPlaybackMode.SOUND_MODE_HOUSE_DOOR ? FAKE_HOUSE_DOOR_PID : FAKE_HOUSE_SPEECH_PID;
            _regularSoundPool.stopPid(pid);
            result = _regularSoundPool.playUniquePid(sample, si.dataSource, pid);
        } else {
            assert pid.isValid();

            ObjectType object_type = pid.type();
            int object_id = pid.id();
            switch (object_type) {
                case OBJECT_Door -> {
                    assert uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR;
                    setSamplePosition(sample, pIndoor.doors.get(object_id).offsets.get(0));
                    result = _regularSoundPool.playUniquePid(sample, si.dataSource, pid, true);
                }
                case OBJECT_Character -> {
                    sample.SetVolume(uVoiceVolume);
                    result = _voiceSoundPool.playUniquePid(sample, si.dataSource, pid);
                }
                case OBJECT_Actor -> {
                    setSamplePosition(sample, pActors.get(object_id).pos);
                    // TODO(pskelton): Vanilla sounds like it does unique id but as exclusives
                    // Actors play unique sounds between them. Avoids issues where in a real time mob you are hit with
                    // a cacophony of overlapping attack noises.
                    result = _regularSoundPool.playUniqueSoundId(sample, si.dataSource, eSoundID, true);
                }
                case OBJECT_Decoration -> {
                    setSamplePosition(sample, pLevelDecorations.get(object_id).vPosition);
                    result = _loopingSoundPool.playNew(sample, si.dataSource, true);
                }
                case OBJECT_Sprite -> {
                    setSamplePosition(sample, pSpriteObjects.get(object_id).vPosition);
                    result = _regularSoundPool.playUniquePid(sample, si.dataSource, pid, true);
                }
                case OBJECT_Face -> result = _regularSoundPool.playUniquePid(sample, si.dataSource, pid);
                default -> {
                    result = _regularSoundPool.playNew(sample, si.dataSource);
                    MM_WARNING("Unexpected object type from Pid in playSound");
                }
            }
        }

        if (result == SoundPlaybackResult.SOUND_PLAYBACK_FAILED
                || result == SoundPlaybackResult.SOUND_PLAYBACK_SUCCEEDED)
            deps.notifyPlaySound(eSoundID);

        switch (result) {
            case SOUND_PLAYBACK_FAILED -> {
                if (si.name.isEmpty()) {
                    MM_WARNING("AudioPlayer: failed to play audio {}", eSoundID.value());
                } else {
                    MM_WARNING("AudioPlayer: failed to play audio {} with name '{}'", eSoundID.value(), si.name);
                }
            }
            case SOUND_PLAYBACK_SKIPPED -> {
                if (si.name.isEmpty()) {
                    MM_TRACE("AudioPlayer: skipped playing sound {}", eSoundID.value());
                } else {
                    MM_TRACE("AudioPlayer: skipped playing sound {} with name '{}'", eSoundID.value(), si.name);
                }
            }
            case SOUND_PLAYBACK_SUCCEEDED -> {
                if (si.name.isEmpty()) {
                    MM_TRACE("AudioPlayer: playing sound {}", eSoundID.value());
                } else {
                    MM_TRACE("AudioPlayer: playing sound {} with name '{}'", eSoundID.value(), si.name);
                }
            }
            default -> {}
        }
    }

    /**
     * Checks that data source has been populated and if not loads it into SoundInfo. Returns true on success
     *
     * @param si                            SoundInfo to be loaded
     */
    public boolean loadSoundDataSource(SoundInfo si) {
        if (si.dataSource == null) {
            Blob buffer = new Blob();

            if (si.name.isEmpty()) { // enable this for bonus sound effects
                //logger->Info("AudioPlayer: trying to load bonus sound {}", eSoundID);
                //buffer = LoadSound(int(eSoundID));
            } else {
                buffer = LoadSound(si.name);
            }

            if (buffer.isEmpty()) {
                MM_WARNING("AudioPlayer: failed to load sound {} ({})", si.soundId.value(), si.name);
                return false;
            }

            si.dataSource = CreateAudioBufferDataSource(buffer);
            if (si.dataSource == null) {
                MM_WARNING("AudioPlayer: failed to create sound data source {} ({})", si.soundId.value(), si.name);
                return false;
            }

            si.dataSource = PlatformDataSourceInitialize(si.dataSource);
        }
        return true;
    }

    /**
     * Play sound of spell casting or spell sprite impact.
     *
     * @param spell                         Spell ID of spell. Indexes into `SpellSoundIds`.
     * @param is_impact                     Indicates sound of spell impact, if true sound ID will be
     *                                      SpellSoundIds[spell] + 1.
     * @param mode                          Playback mode.
     * @param pid                           `Pid` of sound originator. See `playSound` description.
     */
    public void playSpellSound(SpellId spell, boolean is_impact, SoundPlaybackMode mode, Pid pid) {
        if (spell != SpellId.SPELL_NONE)
            playSound(SoundId.of(deps.spellSoundId(spell) + (is_impact ? 1 : 0)), mode, pid);
    }

    public void playSpellSound(SpellId spell, boolean is_impact, SoundPlaybackMode mode) {
        playSpellSound(spell, is_impact, mode, new Pid());
    }

    /**
     * Play generic UI sound. Generic sounds are played in non-exclusive mode, each call plays the sound even if a sound
     * with the same ID has not finished playing.
     *
     * @param id                            ID of sound.
     */
    public void playUISound(SoundId id) {
        playSound(id, SoundPlaybackMode.SOUND_MODE_UI);
    }

    /**
     * Play sound in exclusive mode. A sound with the same ID that has not finished playing is stopped and then
     * restarted from the beginning.
     *
     * @param id                            ID of sound.
     */
    public void playExclusiveSound(SoundId id) {
        playSound(id, SoundPlaybackMode.SOUND_MODE_EXCLUSIVE);
    }

    /**
     * Play sound in non-resetable mode. The call is ignored while a sound with the same ID is still playing.
     *
     * @param id                            ID of sound.
     */
    public void playNonResetableSound(SoundId id) {
        playSound(id, SoundPlaybackMode.SOUND_MODE_NON_RESETTABLE);
    }

    /**
     * Play sound of party walking. Like an exclusive sound, but tracked so that it can be stopped when needed.
     *
     * @param id                            ID of sound.
     */
    public void playWalkSound(SoundId id) {
        // All walk sounds originally used Pid 804 which is Pid(OBJECT_Character, 100)
        playSound(id, SoundPlaybackMode.SOUND_MODE_WALKING);
    }

    /**
     * Play sound of houses. Sounds are stopped to avoid stacking them up when entering and leaving repeatedly.
     *
     * @param id                            ID of sound.
     * @param isSpeech                      True if this is house greet/goodbye speech, false if this is the
     *                                      entering/closing UI sound.
     */
    public void playHouseSound(SoundId id, boolean isSpeech) {
        // Speech sounds originally used Pid 806 which is Pid(OBJECT_Face, 100)
        // Opening/closing sounds originally used Pid 814 which is Pid(OBJECT_Face, 101)
        playSound(id, isSpeech ? SoundPlaybackMode.SOUND_MODE_HOUSE_SPEECH : SoundPlaybackMode.SOUND_MODE_HOUSE_DOOR);
    }

    public static void PlayLevelMusic() {
        MapId mapId = deps.currentLoadedMapId();
        if (mapId != MapId.MAP_INVALID)
            pAudioPlayer.MusicPlayTrack(pMapTable.pInfos.get(mapId).musicId);
    }

    @Override
    public void close() {
        _voiceSoundPool.stop();
        _regularSoundPool.stop();
        _loopingSoundPool.stop();
        releaseWalkingSample();
        MusicStop();
        _sndReader.close();
    }

    protected IAudioSample createSample() {
        return CreateAudioSample();
    }

    protected IAudioTrack createTrack(Blob data) {
        return CreateAudioTrack(data);
    }

    private static void setSamplePosition(IAudioSample sample, Vec3f pos) {
        sample.SetPosition(pos.x(), pos.y(), pos.z(), MAX_SOUND_DIST);
    }

    private void releaseWalkingSample() {
        if (_currentWalkingSample != null) {
            _currentWalkingSample.Stop();
            _currentWalkingSample.close();
            _currentWalkingSample = null;
        }
    }
}
