package org.jenroth.engine;

import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;

import java.util.LinkedHashMap;
import java.util.Map;

import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.LocationFunctions;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.Condition;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.engine.resources.LOD;
import org.jenroth.engine.snapshots.CompositeSnapshots;
import org.jenroth.engine.snapshots.IndoorDelta_MM7;
import org.jenroth.engine.snapshots.OutdoorDelta_MM7;
import org.jenroth.engine.snapshots.SaveGame_MM7;
import org.jenroth.engine.tables.MapTable;
import org.jenroth.engine.tables.NPCStats;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.WindowType;
import org.jenroth.library.binary.BlobSerialization;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.image.Pcx;
import org.jenroth.library.lodformats.LodFormats;
import org.jenroth.library.logger.Logger;
import org.jenroth.utility.Flags;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Format;

/**
 * Saving and loading the game, see {@code Engine/SaveLoad.h}.
 */
public final class SaveLoad {
    public static final String autosaveFileName = "autosave.mm7"; // Not localized, unlike the title shown in-game.

    // Full quicksave file names also contain a number, e.g. "quicksave1.mm7".
    public static final String quickSaveFileNamePrefix = "quicksave";

    /** Runtime storage for map deltas from the currently loaded save. */
    public static Map<String, Blob> pMapDeltas = new LinkedHashMap<>();

    static SaveLoadDeps deps = new SaveLoadDeps() {};

    /**
     * @param header                        Header of the save.
     * @param data                          Contents of the save file.
     */
    public record SaveData(SaveGameHeader header, Blob data) {}

    private SaveLoad() {}

    public static void loadGame(String fileName) {
        String path = "saves/" + fileName;
        if (!EngineFileSystem.ufs.exists(path)) {
            deps.playUISound(SoundId.SOUND_error);
            Logger.MM_WARNING("loadGame: '{}' doesn't exist", fileName);
            return;
        }
        deps.setLastLoadedSaveFileName(fileName);

        // TODO(captainurist): remained from Party::Reset, doesn't really belong here (or in Party::Reset).
        deps.cancelSpellCastInProgress();
        deps.setCurrentCharacterScreenWindow(WindowType.WINDOW_CHARACTER_STATS);
        if (Party.pParty.bTurnBasedModeOn) {
            deps.endTurnBased();
            Party.pParty.bTurnBasedModeOn = false;
        }

        // The map deltas stay around as views into this blob, the copy keeps them from pinning a mapped file.
        SaveGame state = new SaveGame();
        CompositeSnapshots.reconstruct(SaveGame_MM7.deserialize(Blob.copy(EngineFileSystem.ufs.read(path))), state);

        // Move loaded state to global variables.
        Party.pParty = state.party;
        Timer.gameTimer.restore(state.eventTimer.isPaused(), state.eventTimer.isTurnBased(),
                state.eventTimer.lastFrameTime(), state.eventTimer.dt(), state.eventTimer.time());
        deps.setActiveOverlayList(state.overlays);
        NPCStats.pNPCStats.pNPCData = state.npcData;
        NPCStats.pNPCStats.pGroups = state.npcGroups;
        pMapDeltas = state.mapDeltas;

        // Patch up the game timer.
        Timer.gameTimer.setPaused(true); // We're loading the game now => game timer is paused.
        Timer.gameTimer.setTurnBased(false);

        // We always start in realtime after loading a game.
        Party.pParty.bTurnBasedModeOn = false;

        // Vanilla MM7's evil temples and Reanimate could make a Lich a zombie. Only the temples swapped in a zombie
        // face, 23 or 24, and they kept the Lich face in uPrevFace.
        for (OeCharacter character : Party.pParty.pCharacters) {
            if (character.classType == CharacterClass.CLASS_LICH && character.IsZombie()) {
                character.conditions.reset(Condition.CONDITION_ZOMBIE);
                if (character.uCurrentFace == 23 || character.uCurrentFace == 24) {
                    character.uCurrentFace = character.uPrevFace;
                    character.uVoiceID = character.uPrevVoiceID;
                }
            }
        }

        Party.pParty.setActiveCharacterIndex(-1);
        Party.pParty.setActiveToFirstCanAct();

        deps.setCurrentScreenType(ScreenType.SCREEN_GAME);

        deps.SetUserInterface(Party.pParty.alignment);

        if (!LOD.pGames_LOD.exists(state.header.locationName))
            Logger.MM_ERROR("Unable to find: {}!", state.header.locationName);

        // TODO(captainurist): the start point is a placeholder, the save carries the party's position and the loaders
        //                     skip placement when loading. MapDestination has no way to say that.
        deps.setPendingTransition(new MapDestination(MapTable.pMapTable.GetMapInfo(state.header.locationName),
                MapStartPoint.MAP_START_POINT_PARTY));

        deps.addEngineFlags(Flags.of(EngineFlag.ENGINE_LOADING_SAVEGAME, EngineFlag.ENGINE_SKIP_NEXT_WORLD_UPDATE));

        // TODO: disable flashing for all books until we save state to savegame file
        deps.disableBookFlashing();
    }

    public static SaveData createSaveData(boolean resetWorld, String title) {
        String currentMapName = MapTable.pMapTable.pInfos.get(deps.currentLoadedMapId()).fileName;

        // Populate SaveGameState from global variables.
        SaveGame state = new SaveGame();
        state.header.name = title;
        state.header.locationName = currentMapName;
        state.header.playingTime = Party.pParty.GetPlayingTime();
        state.party = Party.pParty;
        state.eventTimer = Timer.gameTimer;
        state.overlays = deps.activeOverlayList();
        state.npcData = NPCStats.pNPCStats.pNPCData;
        state.npcGroups = NPCStats.pNPCStats.pGroups;

        // Populate map deltas.
        if (resetWorld) {
            // New game - copy ddm & dlv files from games.lod.
            for (String name : LOD.pGames_LOD.ls())
                if (name.endsWith(".ddm") || name.endsWith(".dlv"))
                    state.mapDeltas.put(name, LOD.pGames_LOD.read(name));
        } else {
            // Location change - copy from current save & serialize current location delta.
            state.mapDeltas.putAll(pMapDeltas);

            if (LocationFunctions.uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
                pIndoor.lastVisitTime = Party.pParty.GetPlayingTime();
            } else {
                pOutdoor.lastVisitTime = Party.pParty.GetPlayingTime();
            }
            SpriteObject.CompactLayingItemsList();

            Blob uncompressed;
            if (LocationFunctions.uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
                IndoorDelta_MM7 delta = new IndoorDelta_MM7();
                CompositeSnapshots.snapshot(pIndoor, delta, deps.persistentVariables());
                uncompressed = BlobSerialization.serialize(delta);
            } else {
                assert LocationFunctions.uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR;
                OutdoorDelta_MM7 delta = new OutdoorDelta_MM7();
                CompositeSnapshots.snapshot(pOutdoor, delta, deps.persistentVariables());
                uncompressed = BlobSerialization.serialize(delta);
            }

            StringBuilder deltaName = new StringBuilder(currentMapName);
            deltaName.setCharAt(currentMapName.lastIndexOf('.') + 1, 'd');
            state.mapDeltas.put(deltaName.toString(), LodFormats.encodeCompressedDataMm7(uncompressed));
        }

        // Capture thumbnail.
        state.thumbnail = Pcx.encode(deps.makeViewportScreenshot(150, 112));

        SaveGame_MM7 snapshot = new SaveGame_MM7();
        CompositeSnapshots.snapshot(state, snapshot);

        // Update pMapDeltas global with new state.
        pMapDeltas = state.mapDeltas;

        return new SaveData(state.header, snapshot.serialize());
    }

    /**
     * Saves the game into a file. Nothing is saved in the Arena.
     *
     * @param isAutoSave                    Whether a failure to write the file is logged instead of thrown.
     * @param resetWorld                    Whether to take the map deltas of a new game.
     * @param path                          Path of the save file.
     * @param title                         Save title to display in the save list in-game.
     * @return                              Header of the save, or an empty header if nothing was saved.
     */
    public static SaveGameHeader saveGame(boolean isAutoSave, boolean resetWorld, String path, String title) {
        assert isAutoSave || !title.isEmpty();
        assert deps.currentLoadedMapId() != MapId.MAP_ARENA || isAutoSave; // No manual saves in Arena.

        if (deps.currentLoadedMapId() == MapId.MAP_ARENA)
            return new SaveGameHeader();

        SaveData save = createSaveData(resetWorld, title);

        try {
            EngineFileSystem.ufs.write(path, save.data());
        } catch (RuntimeException e) {
            if (isAutoSave) {
                Logger.MM_WARNING("saveGame: failed to write autosave: {}", e.getMessage());
                return new SaveGameHeader();
            }
            throw e;
        }

        return save.header();
    }

    public static void autoSave() {
        saveGame(true, false, "saves/" + autosaveFileName, Localization.localization.str(LstrId.LSTR_AUTOSAVE));
    }

    /**
     * Saves the game.
     *
     * @param fileName                      Name of the file to save into, e.g. "save000.mm7". Pass an empty string to
     *                                      save into the first free {@code saveNNN.mm7}.
     * @param title                         Save title to display in the save list in-game.
     */
    public static void doSavegame(String fileName, String title) {
        assert deps.currentLoadedMapId() != MapId.MAP_ARENA; // Not Arena.

        if (fileName.isEmpty()) {
            for (int i = 0;; i++) { // New save, pick the first free numbered name.
                fileName = Format.format("save{:03}.mm7", i);
                if (!EngineFileSystem.ufs.exists("saves/" + fileName))
                    break;
            }
        }

        saveGame(false, false, "saves/" + fileName, title);

        deps.GUI_UpdateWindows();
        deps.closeCurrentMenu();
        deps.setCurrentScreenType(ScreenType.SCREEN_GAME);

        Timer.gameTimer.setPaused(false);
        deps.statusBarSetEvent(LstrId.LSTR_GAME_SAVED);
    }

    public static void saveNewGame() {
        deps.setCurrentLoadedMapId(MapId.MAP_EMERALD_ISLAND);
        deps.setLastLoadedSaveFileName(""); // Or the save menu pre-selects a save from a previous playthrough.
        Party.pParty.pos = new Vec3f(12552, 800, 193);

        Party.pParty.uFallStartZ = 193;

        Party.pParty._viewPitch = 0;
        Party.pParty._viewYaw = 512;

        saveGame(true, true, "saves/" + autosaveFileName, Localization.localization.str(LstrId.LSTR_AUTOSAVE));
    }

    public static void quickSaveGame() {
        assert deps.currentLoadedMapId() != MapId.MAP_ARENA; // Not Arena.

        deps.config().gameplay.QuickSavesCount.cycleIncrement();
        saveGame(false, false, "saves/" + getCurrentQuickSave(), Localization.localization.str(LstrId.LSTR_QUICKSAVE));
        deps.statusBarSetEvent(LstrId.LSTR_GAME_SAVED);
        deps.playUISound(SoundId.SOUND_StartMainChoice02);
    }

    public static void quickLoadGame() {
        String fileName = getCurrentQuickSave();

        if (EngineFileSystem.ufs.exists("saves/" + fileName)) {
            loadGame(fileName);
            deps.setGameStateLoading();
            deps.playUISound(SoundId.SOUND_StartMainChoice02);
        } else {
            Logger.MM_ERROR("QuickLoadGame:: No quick save could be found!");
            deps.playUISound(SoundId.SOUND_error);
        }
    }

    public static String getCurrentQuickSave() {
        return quickSaveFileNamePrefix + deps.config().gameplay.QuickSavesCount.value() + ".mm7";
    }
}
