package org.jenroth.media.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.MapId;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.Party;
import org.jenroth.engine.Pid;
import org.jenroth.engine.data.MusicId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundPlaybackMode;
import org.jenroth.engine.graphics.BLVDoor;
import org.jenroth.engine.graphics.IndoorLocation;
import org.jenroth.engine.graphics.LocationFunctions;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.tables.MapTable;
import org.jenroth.gui.ScreenType;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.media.IAudioDataSource;
import org.jenroth.media.IAudioSample;
import org.jenroth.media.IAudioTrack;
import org.jenroth.media.MPlayer;
import org.jenroth.utility.memory.Blob;

class AudioPlayerTest {
    private static final SoundId CLICK = SoundId.of(100);
    private static final SoundId IMPACT = SoundId.of(101);

    private final List<String> _log = new ArrayList<>();
    private final List<FakeSample> _samples = new ArrayList<>();
    private final FakeDeps _deps = new FakeDeps();
    private final FakeProvider _provider = new FakeProvider();
    private final MemoryFileSystem _dfs = new MemoryFileSystem("data");
    private AudioPlayer _player;

    private static final class FakeDataSource implements IAudioDataSource {
        @Override
        public boolean Open() {
            return true;
        }

        @Override
        public void Close() {}

        @Override
        public int GetSampleRate() {
            return 22050;
        }

        @Override
        public int GetChannelCount() {
            return 1;
        }

        @Override
        public Blob GetNextBuffer() {
            return new Blob();
        }

        @Override
        public float GetDuration() {
            return 1.0f;
        }
    }

    private static final class FakeSample implements IAudioSample {
        float volume = -1;
        Vec3f position;
        Boolean loop;
        Boolean positioned;
        boolean stopped = false;

        @Override
        public boolean Open(IAudioDataSource data_source) {
            return true;
        }

        @Override
        public boolean IsValid() {
            return true;
        }

        @Override
        public boolean IsStopped() {
            return stopped;
        }

        @Override
        public boolean Play(boolean loop, boolean positioned) {
            this.loop = loop;
            this.positioned = positioned;
            return true;
        }

        @Override
        public boolean Stop() {
            stopped = true;
            return true;
        }

        @Override
        public boolean Pause() {
            return true;
        }

        @Override
        public boolean Resume() {
            return true;
        }

        @Override
        public boolean SetVolume(float volume) {
            this.volume = volume;
            return true;
        }

        @Override
        public boolean SetPosition(float x, float y, float z, float max_dist) {
            position = new Vec3f(x, y, z);
            return true;
        }

        @Override
        public void close() {}
    }

    private final class FakeTrack implements IAudioTrack {
        private final String _name;

        FakeTrack(String name) {
            _name = name;
        }

        private boolean log(String action) {
            _log.add(_name + " " + action);
            return true;
        }

        @Override
        public boolean Open(IAudioDataSource data_source) {
            return true;
        }

        @Override
        public boolean IsValid() {
            return true;
        }

        @Override
        public boolean Play() {
            return log("play");
        }

        @Override
        public boolean Stop() {
            return log("stop");
        }

        @Override
        public boolean Pause() {
            return log("pause");
        }

        @Override
        public boolean Resume() {
            return log("resume");
        }

        @Override
        public boolean SetVolume(float volume) {
            return true;
        }

        @Override
        public float GetVolume() {
            return 0;
        }

        @Override
        public void close() {
            log("close");
        }
    }

    private static final class FakeProvider extends OpenALSoundProvider {
        Vec3f listener;
        float yaw;
        float pitch;

        @Override
        public void SetListenerPosition(float x, float y, float z) {
            listener = new Vec3f(x, y, z);
        }

        @Override
        public void SetOrientation(float yaw, float pitch) {
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }

    private static final class FakeDeps implements AudioPlayerDeps {
        final GameConfig config = new GameConfig();
        final List<SoundId> notified = new ArrayList<>();
        ScreenType screen = ScreenType.SCREEN_GAME;

        @Override
        public GameConfig config() {
            return config;
        }

        @Override
        public ScreenType currentScreenType() {
            return screen;
        }

        @Override
        public int spellSoundId(SpellId spell) {
            return CLICK.value();
        }

        @Override
        public MapId currentLoadedMapId() {
            return MapId.MAP_EMERALD_ISLAND;
        }

        @Override
        public void notifyPlaySound(SoundId soundId) {
            notified.add(soundId);
        }
    }

    @BeforeEach
    void createPlayer() {
        AudioPlayer.deps = _deps;
        MPlayer.provider = _provider;

        EngineFileSystem.dfs = _dfs;
        _dfs.write("sounds/audio.snd", Blob.copy(new byte[4])); // An SND file with no entries.
        MapTable.pMapTable = new MapTable();
        MapTable.pMapTable.pInfos.get(MapId.MAP_EMERALD_ISLAND).musicId = MusicId.MUSIC_DUNGEON;

        Party.pParty = new Party();
        Party.pParty.pos = new Vec3f(1, 2, 3);
        Party.pParty._viewYaw = 512;
        Party.pParty._viewPitch = 256;

        BLVDoor door = new BLVDoor();
        door.offsets.add(new Vec3f(1, 10, 0));
        Actor actor = new Actor();
        actor.pos = new Vec3f(2, 20, 0);
        LevelDecoration decoration = new LevelDecoration();
        decoration.vPosition = new Vec3f(3, 30, 0);
        SpriteObject sprite = new SpriteObject();
        sprite.vPosition = new Vec3f(4, 40, 0);

        IndoorLocation.pIndoor = new IndoorLocation();
        IndoorLocation.pIndoor.doors.add(door);
        LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_INDOOR;
        Actor.pActors = new ArrayList<>(List.of(actor));
        LevelDecoration.pLevelDecorations = new ArrayList<>(List.of(decoration));
        SpriteObject.pSpriteObjects = new ArrayList<>(List.of(sprite));

        SoundList.pSoundList = new SoundList();
        for (SoundId id : new SoundId[] {CLICK, IMPACT}) {
            SoundInfo info = new SoundInfo();
            info.soundId = id;
            info.dataSource = new FakeDataSource();
            SoundList.pSoundList._mapSounds.put(id, info);
        }

        _player = new AudioPlayer() {
            @Override
            protected IAudioSample createSample() {
                FakeSample result = new FakeSample();
                _samples.add(result);
                return result;
            }

            @Override
            protected IAudioTrack createTrack(Blob data) {
                return new FakeTrack(data.str());
            }
        };
        AudioPlayer.pAudioPlayer = _player;
    }

    @AfterEach
    void restoreGlobals() {
        _player.close();
        AudioPlayer.deps = new AudioPlayerDeps() {};
        AudioPlayer.pAudioPlayer = null;
        EngineFileSystem.dfs = null;
        MapTable.pMapTable = null;
        SoundList.pSoundList = null;
        MPlayer.provider = null;
        Party.pParty = null;
        IndoorLocation.pIndoor = null;
        LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_NULL;
        Actor.pActors = new ArrayList<>();
        LevelDecoration.pLevelDecorations = new ArrayList<>();
        SpriteObject.pSpriteObjects = new ArrayList<>();
    }

    @Test
    void VolumesFollowTheConfigLevels() {
        // Sound effects and character voices each have their own volume setting.
        _deps.config.settings.SoundLevel.setValue(9);
        _deps.config.settings.VoiceLevel.setValue(1);
        _player.Initialize();

        _player.playUISound(CLICK);
        _player.playSound(CLICK, SoundPlaybackMode.SOUND_MODE_PID, new Pid(ObjectType.OBJECT_Character, 1));

        assertEquals(0.9700000f, _samples.get(0).volume);
        assertEquals(0.1099999f, _samples.get(1).volume);
        assertEquals(List.of(CLICK, CLICK), _deps.notified);
    }

    @Test
    void SoundsComeFromTheirSource() {
        // A sound of a door, a monster, a decoration or a projectile is heard from where that thing is, and only
        // decoration sounds loop.
        _player.Initialize();
        ObjectType[] types = {ObjectType.OBJECT_Door, ObjectType.OBJECT_Actor, ObjectType.OBJECT_Decoration,
            ObjectType.OBJECT_Sprite};

        for (ObjectType type : types)
            _player.playSound(CLICK, SoundPlaybackMode.SOUND_MODE_PID, new Pid(type, 0));

        assertEquals(List.of(new Vec3f(1, 10, 0), new Vec3f(2, 20, 0), new Vec3f(3, 30, 0), new Vec3f(4, 40, 0)),
                _samples.stream().map(sample -> sample.position).toList());
        assertEquals(List.of(false, false, true, false), _samples.stream().map(sample -> sample.loop).toList());
        assertEquals(List.of(true, true, true, true), _samples.stream().map(sample -> sample.positioned).toList());
    }

    @Test
    void SpellImpactPlaysTheNextSound() {
        // The impact sound of a spell follows its casting sound in the sound list, and no spell means no sound.
        _player.Initialize();

        _player.playSpellSound(SpellId.SPELL_FIRE_FIRE_BOLT, false, SoundPlaybackMode.SOUND_MODE_UI);
        _player.playSpellSound(SpellId.SPELL_FIRE_FIRE_BOLT, true, SoundPlaybackMode.SOUND_MODE_UI);
        _player.playSpellSound(SpellId.SPELL_NONE, true, SoundPlaybackMode.SOUND_MODE_UI);

        assertEquals(List.of(CLICK, IMPACT), _deps.notified);
    }

    @Test
    void ListenerFollowsThePartyAndWalkingStopsOutsideTheGameScreen() {
        // The party hears from where it stands and looks, and footsteps go silent once a menu is open.
        _player.Initialize();
        _player.playWalkSound(CLICK);

        _player.UpdateSounds();
        assertEquals(new Vec3f(1, 2, 3), _provider.listener);
        assertEquals((float) (Math.PI / 2), _provider.yaw);
        assertEquals((float) (Math.PI / 4), _provider.pitch);
        assertTrue(_player.isWalkingSoundPlays());

        _deps.screen = ScreenType.SCREEN_MENU;
        _player.UpdateSounds();
        assertFalse(_player.isWalkingSoundPlays());
        assertTrue(_samples.get(0).stopped);
    }

    @Test
    void LevelMusicReplacesThePreviousTrack() {
        // The map's music replaces whatever was playing, a missing file leaves silence, and NoSound plays nothing.
        for (String path : new String[] {"music/2.mp3", "music/3.mp3"})
            _dfs.write(path, Blob.fromString(path));
        _player.Initialize();

        _player.MusicPlayTrack(MusicId.MUSIC_DEYJA_BRACADA_DESERT);
        AudioPlayer.PlayLevelMusic();
        AudioPlayer.PlayLevelMusic();
        assertEquals(List.of("music/2.mp3 play", "music/2.mp3 stop", "music/2.mp3 close", "music/3.mp3 play"), _log);

        _log.clear();
        _player.MusicPlayTrack(MusicId.of(4));
        assertEquals(List.of("music/3.mp3 stop"), _log);

        _log.clear();
        _deps.config.debug.NoSound.setValue(true);
        _player.MusicPlayTrack(MusicId.MUSIC_DEYJA_BRACADA_DESERT);
        assertEquals(List.of(), _log);
    }
}
