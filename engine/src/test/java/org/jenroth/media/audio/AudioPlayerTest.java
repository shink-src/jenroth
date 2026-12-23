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

    private final List<String> log = new ArrayList<>();
    private final List<FakeSample> samples = new ArrayList<>();
    private final FakeDeps deps = new FakeDeps();
    private final FakeProvider provider = new FakeProvider();
    private final MemoryFileSystem dfs = new MemoryFileSystem("data");
    private AudioPlayer player;

    private static final class FakeDataSource implements IAudioDataSource {
        @Override
        public boolean open() {
            return true;
        }

        @Override
        public void closeSource() {}

        @Override
        public int getSampleRate() {
            return 22050;
        }

        @Override
        public int getChannelCount() {
            return 1;
        }

        @Override
        public Blob getNextBuffer() {
            return new Blob();
        }

        @Override
        public float getDuration() {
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
        public boolean open(IAudioDataSource data_source) {
            return true;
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
            this.loop = loop;
            this.positioned = positioned;
            return true;
        }

        @Override
        public boolean stop() {
            stopped = true;
            return true;
        }

        @Override
        public boolean pause() {
            return true;
        }

        @Override
        public boolean resume() {
            return true;
        }

        @Override
        public boolean setVolume(float volume) {
            this.volume = volume;
            return true;
        }

        @Override
        public boolean setPosition(float x, float y, float z, float max_dist) {
            position = new Vec3f(x, y, z);
            return true;
        }

        @Override
        public void close() {}
    }

    private final class FakeTrack implements IAudioTrack {
        private final String name;

        FakeTrack(String name) {
            this.name = name;
        }

        private boolean log(String action) {
            log.add(name + " " + action);
            return true;
        }

        @Override
        public boolean open(IAudioDataSource data_source) {
            return true;
        }

        @Override
        public boolean isValid() {
            return true;
        }

        @Override
        public boolean play() {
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
            return true;
        }

        @Override
        public float getVolume() {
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
        public void setListenerPosition(float x, float y, float z) {
            listener = new Vec3f(x, y, z);
        }

        @Override
        public void setOrientation(float yaw, float pitch) {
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
        AudioPlayer.deps = deps;
        MPlayer.provider = provider;

        EngineFileSystem.dfs = dfs;
        dfs.write("sounds/audio.snd", Blob.copy(new byte[4])); // An SND file with no entries.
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

        player = new AudioPlayer() {
            @Override
            protected IAudioSample createSample() {
                FakeSample result = new FakeSample();
                samples.add(result);
                return result;
            }

            @Override
            protected IAudioTrack createTrack(Blob data) {
                return new FakeTrack(data.str());
            }
        };
        AudioPlayer.pAudioPlayer = player;
    }

    @AfterEach
    void restoreGlobals() {
        player.close();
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
    void volumesFollowTheConfigLevels() {
        // Sound effects and character voices each have their own volume setting.
        deps.config.settings.SoundLevel.setValue(9);
        deps.config.settings.VoiceLevel.setValue(1);
        player.initialize();

        player.playUISound(CLICK);
        player.playSound(CLICK, SoundPlaybackMode.SOUND_MODE_PID, new Pid(ObjectType.OBJECT_Character, 1));

        assertEquals(0.9700000f, samples.get(0).volume);
        assertEquals(0.1099999f, samples.get(1).volume);
        assertEquals(List.of(CLICK, CLICK), deps.notified);
    }

    @Test
    void soundsComeFromTheirSource() {
        // A sound of a door, a monster, a decoration or a projectile is heard from where that thing is, and only
        // decoration sounds loop.
        player.initialize();
        ObjectType[] types = {ObjectType.OBJECT_Door, ObjectType.OBJECT_Actor, ObjectType.OBJECT_Decoration,
            ObjectType.OBJECT_Sprite};

        for (ObjectType type : types)
            player.playSound(CLICK, SoundPlaybackMode.SOUND_MODE_PID, new Pid(type, 0));

        assertEquals(List.of(new Vec3f(1, 10, 0), new Vec3f(2, 20, 0), new Vec3f(3, 30, 0), new Vec3f(4, 40, 0)),
                samples.stream().map(sample -> sample.position).toList());
        assertEquals(List.of(false, false, true, false), samples.stream().map(sample -> sample.loop).toList());
        assertEquals(List.of(true, true, true, true), samples.stream().map(sample -> sample.positioned).toList());
    }

    @Test
    void spellImpactPlaysTheNextSound() {
        // The impact sound of a spell follows its casting sound in the sound list, and no spell means no sound.
        player.initialize();

        player.playSpellSound(SpellId.SPELL_FIRE_FIRE_BOLT, false, SoundPlaybackMode.SOUND_MODE_UI);
        player.playSpellSound(SpellId.SPELL_FIRE_FIRE_BOLT, true, SoundPlaybackMode.SOUND_MODE_UI);
        player.playSpellSound(SpellId.SPELL_NONE, true, SoundPlaybackMode.SOUND_MODE_UI);

        assertEquals(List.of(CLICK, IMPACT), deps.notified);
    }

    @Test
    void listenerFollowsThePartyAndWalkingStopsOutsideTheGameScreen() {
        // The party hears from where it stands and looks, and footsteps go silent once a menu is open.
        player.initialize();
        player.playWalkSound(CLICK);

        player.updateSounds();
        assertEquals(new Vec3f(1, 2, 3), provider.listener);
        assertEquals((float) (Math.PI / 2), provider.yaw);
        assertEquals((float) (Math.PI / 4), provider.pitch);
        assertTrue(player.isWalkingSoundPlays());

        deps.screen = ScreenType.SCREEN_MENU;
        player.updateSounds();
        assertFalse(player.isWalkingSoundPlays());
        assertTrue(samples.get(0).stopped);
    }

    @Test
    void levelMusicReplacesThePreviousTrack() {
        // The map's music replaces whatever was playing, a missing file leaves silence, and NoSound plays nothing.
        for (String path : new String[] {"music/2.mp3", "music/3.mp3"})
            dfs.write(path, Blob.fromString(path));
        player.initialize();

        player.musicPlayTrack(MusicId.MUSIC_DEYJA_BRACADA_DESERT);
        AudioPlayer.playLevelMusic();
        AudioPlayer.playLevelMusic();
        assertEquals(List.of("music/2.mp3 play", "music/2.mp3 stop", "music/2.mp3 close", "music/3.mp3 play"), log);

        log.clear();
        player.musicPlayTrack(MusicId.of(4));
        assertEquals(List.of("music/3.mp3 stop"), log);

        log.clear();
        deps.config.debug.NoSound.setValue(true);
        player.musicPlayTrack(MusicId.MUSIC_DEYJA_BRACADA_DESERT);
        assertEquals(List.of(), log);
    }
}
