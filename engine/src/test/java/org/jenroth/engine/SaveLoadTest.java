package org.jenroth.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.core.time.Time;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.IndoorLocation;
import org.jenroth.engine.graphics.LocationFunctions;
import org.jenroth.engine.graphics.OutdoorLocation;
import org.jenroth.engine.graphics.Overlays.ActiveOverlayList;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.Chest;
import org.jenroth.engine.objects.Condition;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.engine.resources.LOD;
import org.jenroth.engine.snapshots.Character_MM7;
import org.jenroth.engine.snapshots.Item_MM7;
import org.jenroth.engine.snapshots.LloydBeacon_MM7;
import org.jenroth.engine.snapshots.SaveGame_MM7;
import org.jenroth.engine.tables.MapTable;
import org.jenroth.engine.tables.NPCStats;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.WindowType;
import org.jenroth.library.color.Color;
import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.filesystem.nullfs.NullFileSystem;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.image.Pcx;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.lod.LodInfo;
import org.jenroth.library.lod.LodReader;
import org.jenroth.library.lod.LodVersion;
import org.jenroth.library.lod.LodWriter;
import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.library.snapshots.CommonSnapshots;
import org.jenroth.utility.Flags;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;
import org.jenroth.utility.string.Ascii;

class SaveLoadTest {
    // Records what SaveLoad asks of the engine.
    private static final class FakeEngine implements SaveLoadDeps {
        MapId currentLoadedMapId = MapId.MAP_EMERALD_ISLAND;
        String lastLoadedSaveFileName;
        MapDestination pendingTransition;
        Flags<EngineFlag> engineFlags = Flags.none();
        ActiveOverlayList overlays = new ActiveOverlayList();
        ScreenType screen;
        final List<SoundId> sounds = new ArrayList<>();
        final List<LstrId> statusBar = new ArrayList<>();
        final GameConfig config = new GameConfig();

        @Override
        public MapId currentLoadedMapId() {
            return currentLoadedMapId;
        }

        @Override
        public void setCurrentLoadedMapId(MapId map) {
            currentLoadedMapId = map;
        }

        @Override
        public void setLastLoadedSaveFileName(String fileName) {
            lastLoadedSaveFileName = fileName;
        }

        @Override
        public void setPendingTransition(MapDestination destination) {
            pendingTransition = destination;
        }

        @Override
        public PersistentVariables persistentVariables() {
            return new PersistentVariables();
        }

        @Override
        public GameConfig config() {
            return config;
        }

        @Override
        public void addEngineFlags(Flags<EngineFlag> flags) {
            engineFlags = engineFlags.with(flags);
        }

        @Override
        public void setGameStateLoading() {}

        @Override
        public void statusBarSetEvent(LstrId event) {
            statusBar.add(event);
        }

        @Override
        public void playUISound(SoundId sound) {
            sounds.add(sound);
        }

        @Override
        public void cancelSpellCastInProgress() {}

        @Override
        public ActiveOverlayList activeOverlayList() {
            return overlays;
        }

        @Override
        public void setActiveOverlayList(ActiveOverlayList value) {
            overlays = value;
        }

        @Override
        public void setCurrentScreenType(ScreenType value) {
            screen = value;
        }

        @Override
        public void setCurrentCharacterScreenWindow(WindowType window) {}

        @Override
        public void SetUserInterface(PartyAlignment alignment) {}

        @Override
        public void disableBookFlashing() {}

        @Override
        public void GUI_UpdateWindows() {}

        @Override
        public void closeCurrentMenu() {}

        @Override
        public RgbaImage makeViewportScreenshot(int width, int height) {
            return RgbaImage.solid(new Color(255, 0, 0), width, height);
        }
    }

    private final FakeEngine engine = new FakeEngine();

    private SaveLoadDeps savedDeps;
    private FileSystem savedUfs;
    private LodReader savedGamesLod;
    private MapTable savedMapTable;
    private NPCStats savedNpcStats;
    private Localization savedLocalization;
    private Party savedParty;
    private Timer savedGameTimer;
    private Platform savedPlatform;
    private Engine savedEngine;

    @BeforeEach
    void setUp() {
        savedDeps = SaveLoad.deps;
        savedUfs = EngineFileSystem.ufs;
        savedGamesLod = LOD.pGames_LOD;
        savedMapTable = MapTable.pMapTable;
        savedNpcStats = NPCStats.pNPCStats;
        savedLocalization = Localization.localization;
        savedParty = Party.pParty;
        savedGameTimer = Timer.gameTimer;
        savedPlatform = EngineGlobals.platform;
        savedEngine = Engine.engine;

        Engine.engine = new Engine(new GameConfig()); // The party reads its cheats from the config.
        SaveLoad.deps = engine;
        EngineFileSystem.ufs = new MemoryFileSystem("ufs");
        MapTable.pMapTable = new MapTable();
        NPCStats.pNPCStats = new NPCStats();
        Localization.localization = new Localization();
        Map<String, String> strings = Map.of(
                "global.txt", "header\r\nheader\r\n" + LstrId.LSTR_AUTOSAVE.value() + "\tAutosave\r\n",
                "class.txt", "header\r\n",
                "stats.txt", "header\r\n",
                "skilldes.txt", "header\r\n");
        Localization.localization.initialize(filename -> Blob.fromString(strings.get(filename)));
        Party.pParty = new Party();
        Timer.gameTimer = new Timer();
        EngineGlobals.platform = new NullPlatform(new NullPlatformOptions());
        SaveLoad.pMapDeltas.clear();

        Actor.pActors.clear();
        SpriteObject.pSpriteObjects.clear();
        Chest.vChests.clear();
        LevelDecoration.pLevelDecorations.clear();
    }

    @AfterEach
    void tearDown() {
        SaveLoad.deps = savedDeps;
        SaveLoad.pMapDeltas.clear();
        EngineFileSystem.ufs = savedUfs;
        LOD.pGames_LOD = savedGamesLod;
        MapTable.pMapTable = savedMapTable;
        NPCStats.pNPCStats = savedNpcStats;
        Localization.localization = savedLocalization;
        Party.pParty = savedParty;
        Timer.gameTimer = savedGameTimer;
        EngineGlobals.platform = savedPlatform;
        Engine.engine = savedEngine;
        LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_NULL;
        IndoorLocation.pIndoor = null;
        OutdoorLocation.pOutdoor = null;
    }

    // A savegame from test/Data, without the parts that need game data or a renderer to load.
    private static SaveGame_MM7 repositorySave() {
        SaveGame_MM7 result = SaveGame_MM7.deserialize(
                Blob.fromFile(Path.of("..", "test", "Data", "issue_1051.mm7").toString()));
        for (Character_MM7 character : result.party.characters) {
            Arrays.fill(character.inventoryMatrix, 0);
            Arrays.setAll(character.inventoryItems, i -> new Item_MM7());
            Arrays.fill(character.equipment, 0);
            Arrays.setAll(character.installedBeacons, i -> new LloydBeacon_MM7());
        }
        result.lloydImages.clear();
        return result;
    }

    private static LodReader gamesLod(String... names) {
        LodInfo info = new LodInfo();
        info.version = LodVersion.LOD_VERSION_MM7;
        info.rootName = "chapter";
        Blob[] result = new Blob[1];
        try (BlobOutputStream stream = new BlobOutputStream(blob -> result[0] = blob);
             LodWriter writer = new LodWriter(stream, info)) {
            for (String name : names)
                writer.write(name, Blob.fromString(name));
        }
        return new LodReader(result[0]);
    }

    // Loads an empty location under the given map name.
    private void enterMap(String name) {
        MapTable.pMapTable.pInfos.get(MapId.MAP_EMERALD_ISLAND).fileName = name;
        LOD.pGames_LOD = gamesLod(name);
        if (name.endsWith(".blv")) {
            LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_INDOOR;
            IndoorLocation.pIndoor = new IndoorLocation();
        } else {
            LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_OUTDOOR;
            OutdoorLocation.pOutdoor = new OutdoorLocation();
        }
    }

    private static SaveGame_MM7 readSave(String fileName) {
        return SaveGame_MM7.deserialize(EngineFileSystem.ufs.read("saves/" + fileName));
    }

    private static String locationName(SaveGame_MM7 save) {
        return CommonSnapshots.reconstruct(save.header.locationName);
    }

    @Test
    void loadedSaveBecomesTheGameState() {
        // Loading a save replaces the game state with the saved one and leaves the timer paused.
        SaveGame_MM7 save = repositorySave();
        enterMap(Ascii.toLower(locationName(save)));
        EngineFileSystem.ufs.write("saves/test.mm7", save.serialize());
        Party.pParty.bTurnBasedModeOn = false;

        SaveLoad.loadGame("test.mm7");

        assertEquals(CommonSnapshots.reconstruct(save.party.characters[0].name), Party.pParty.pCharacters[0].name);
        assertEquals(save.eventTimer.totalGameTimeElapsed, Timer.gameTimer.time().ticks());
        assertTrue(Timer.gameTimer.isPaused());
        assertFalse(Timer.gameTimer.isTurnBased());
        assertEquals(List.copyOf(save.mapDeltas.keySet()), List.copyOf(SaveLoad.pMapDeltas.keySet()));
        assertEquals("test.mm7", engine.lastLoadedSaveFileName);
        assertEquals(MapId.MAP_EMERALD_ISLAND, engine.pendingTransition.map());
        assertEquals(Flags.of(EngineFlag.ENGINE_LOADING_SAVEGAME, EngineFlag.ENGINE_SKIP_NEXT_WORLD_UPDATE),
                engine.engineFlags);
        assertEquals(ScreenType.SCREEN_GAME, engine.screen);
    }

    @Test
    void savingWritesTheGameStateBack() {
        // A manual save holds the current party, a fresh delta of the current map and the other deltas as loaded.
        SaveGame_MM7 save = repositorySave();
        String map = Ascii.toLower(locationName(save));
        enterMap(map);
        EngineFileSystem.ufs.write("saves/test.mm7", save.serialize());
        SaveLoad.loadGame("test.mm7");
        Party.pParty.pCharacters[0].name = "Zed";

        SaveLoad.doSavegame("", "First");
        SaveLoad.doSavegame("", "Second"); // Takes the next free name.

        SaveGame_MM7 written = readSave("save000.mm7");
        assertEquals("First", CommonSnapshots.reconstruct(written.header.name));
        assertEquals("Second", CommonSnapshots.reconstruct(readSave("save001.mm7").header.name));
        assertEquals(map, locationName(written));
        String delta = map.substring(0, map.lastIndexOf('.') + 1) + 'd' + map.substring(map.lastIndexOf('.') + 2);
        assertTrue(written.mapDeltas.keySet().containsAll(save.mapDeltas.keySet()));
        for (String name : save.mapDeltas.keySet()) // Only the current map is re-saved.
            assertEquals(!name.equals(delta), Arrays.equals(
                    save.mapDeltas.get(name).toByteArray(), written.mapDeltas.get(name).toByteArray()), name);
        assertTrue(save.mapDeltas.containsKey(delta));
        assertEquals(150, Pcx.decode(written.thumbnail).width());
        assertEquals(List.of(LstrId.LSTR_GAME_SAVED, LstrId.LSTR_GAME_SAVED), engine.statusBar);
        assertFalse(Timer.gameTimer.isPaused());

        Party.pParty.pCharacters[0].name = "";
        SaveLoad.loadGame("save000.mm7");
        assertEquals("Zed", Party.pParty.pCharacters[0].name);
    }

    @Test
    void quickSavesRotate() {
        // Each quicksave takes the next slot, and quickload takes the latest one.
        enterMap("out01.odm");

        SaveLoad.quickSaveGame();
        SaveLoad.quickSaveGame();

        assertTrue(EngineFileSystem.ufs.exists("saves/quicksave0.mm7"));
        assertTrue(EngineFileSystem.ufs.exists("saves/quicksave1.mm7"));
        assertEquals("quicksave1.mm7", SaveLoad.getCurrentQuickSave());

        SaveLoad.quickLoadGame();
        assertEquals("quicksave1.mm7", engine.lastLoadedSaveFileName);
    }

    @Test
    void quickLoadWithoutAQuickSaveOnlyPlaysAnError() {
        // Quickload without a quicksave plays an error sound and loads nothing.
        SaveLoad.quickLoadGame();

        assertEquals(List.of(SoundId.SOUND_error), engine.sounds);
        assertEquals(null, engine.lastLoadedSaveFileName);
    }

    @Test
    void newGameTakesMapDeltasFromGamesLod() {
        // A new game starts on Emerald Island with the pristine map deltas of games.lod.
        LOD.pGames_LOD = gamesLod("out01.odm", "out01.ddm", "d29.blv", "d29.dlv");
        MapTable.pMapTable.pInfos.get(MapId.MAP_EMERALD_ISLAND).fileName = "out01.odm";
        engine.currentLoadedMapId = MapId.MAP_INVALID;

        SaveLoad.saveNewGame();

        SaveGame_MM7 written = readSave(SaveLoad.autosaveFileName);
        assertEquals("Autosave", CommonSnapshots.reconstruct(written.header.name));
        assertEquals("out01.odm", locationName(written));
        assertEquals(List.of("d29.dlv", "out01.ddm"), List.copyOf(written.mapDeltas.keySet()));
        assertEquals("", engine.lastLoadedSaveFileName);
        assertEquals(new Vec3f(12552, 800, 193), Party.pParty.pos);
    }

    @Test
    void onlyAutosaveFailuresAreIgnored() {
        // A failed autosave is logged, a failed manual save isn't swallowed.
        enterMap("out01.odm");
        EngineFileSystem.ufs = new NullFileSystem();

        SaveLoad.autoSave();
        assertThrows(RuntimeException.class, () -> SaveLoad.saveGame(false, false, "saves/x.mm7", "x"));
    }

    @Test
    void overlaysAreSaved() {
        // Active overlays are part of the savegame.
        enterMap("out01.odm");
        engine.overlays.pOverlays[3].animLength = 128;
        engine.overlays.pOverlays[3].screenSpaceX = -12;
        SaveLoad.doSavegame("overlay.mm7", "Overlay");
        engine.overlays = new ActiveOverlayList();

        SaveLoad.loadGame("overlay.mm7");

        assertEquals(128, engine.overlays.pOverlays[3].animLength);
        assertEquals(-12, engine.overlays.pOverlays[3].screenSpaceX);
    }

    @Test
    void loadingCuresLichZombies() {
        // A lich that vanilla MM7 turned into a zombie is cured on load and gets its face back.
        enterMap("out01.odm");
        for (CharacterClass characterClass : new CharacterClass[] {CharacterClass.CLASS_LICH,
                CharacterClass.CLASS_WIZARD}) {
            OeCharacter character = Party.pParty.pCharacters[0];
            character.classType = characterClass;
            character.conditions.set(Condition.CONDITION_ZOMBIE, Time.fromTicks(1));
            character.uCurrentFace = 23;
            character.uPrevFace = 5;
            character.uVoiceID = 23;
            character.uPrevVoiceID = 5;
            SaveLoad.doSavegame("zombie.mm7", "Zombie");

            SaveLoad.loadGame("zombie.mm7");

            boolean cured = characterClass == CharacterClass.CLASS_LICH;
            assertEquals(!cured, Party.pParty.pCharacters[0].IsZombie());
            assertEquals(cured ? 5 : 23, Party.pParty.pCharacters[0].uCurrentFace);
            assertEquals(cured ? 5 : 23, Party.pParty.pCharacters[0].uVoiceID);
        }
    }
}
