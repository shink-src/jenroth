package org.jenroth.engine;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.EngineGlobals.engineFlags;
import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7Data._4E94D0_light_type;
import static org.jenroth.engine.Mm7Data.uSpriteID_Spell11;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.objects.SpriteObject.pSpriteObjects;
import static org.jenroth.engine.turnengine.TurnEngine.pTurnEngine;
import static org.jenroth.engine.graphics.BLVRenderParams.pBLVRenderParams;
import static org.jenroth.engine.graphics.BspRenderer.pBspRenderer;
import static org.jenroth.engine.graphics.Camera3D.pCamera3D;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.Lighting.pMobileLightsStack;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.graphics.SpriteFrameTable.pSpriteFrameTable;
import static org.jenroth.engine.graphics.TurnBasedOverlay.turnBasedOverlay;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.Viewport.viewparams;
import static org.jenroth.engine.graphics.Weather.pWeather;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.objects.MonsterStats.pMonsterStats;
import static org.jenroth.engine.spells.Spells.pSpellStats;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.resources.LOD.initializeGamesLODNewLOD;
import static org.jenroth.engine.tables.AutonoteTable.initializeAutonotes;
import static org.jenroth.engine.tables.AwardTable.initializeAwards;
import static org.jenroth.engine.tables.ChestTable.initializeChests;
import static org.jenroth.engine.tables.DecorationTable.pDecorationTable;
import static org.jenroth.engine.tables.HistoryTable.pHistoryTable;
import static org.jenroth.engine.tables.HostilityTable.pHostilityTable;
import static org.jenroth.engine.tables.HouseTable.initializeHouses;
import static org.jenroth.engine.tables.IconFrameTable.pIconsFrameTable;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.engine.tables.MerchantTable.initializeMerchants;
import static org.jenroth.engine.tables.MessageScrollTable.initializeMessageScrolls;
import static org.jenroth.engine.tables.MonsterTable.pMonsterTable;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;
import static org.jenroth.engine.tables.ObjectTable.pObjectTable;
import static org.jenroth.engine.tables.OverlayTable.pOverlayTable;
import static org.jenroth.engine.tables.PortraitFrameTable.pPortraitFrameTable;
import static org.jenroth.engine.tables.QuestTable.initializeQuests;
import static org.jenroth.engine.tables.TextureFrameTable.pTextureFrameTable;
import static org.jenroth.engine.tables.TileTable.pTileTable;
import static org.jenroth.engine.tables.TransitionTable.initializeTransitions;
import static org.jenroth.gui.GUIWindow.pPrimaryWindow;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.library.logger.Logger.mmInfo;
import static org.jenroth.media.MPlayer.pMediaPlayer;
import static org.jenroth.media.MPlayer.pMovie_Track;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;
import static org.jenroth.media.audio.SoundList.pSoundList;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.jenroth.application.GameConfig;
import org.jenroth.core.time.CivilTime;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.evt.EvtContext;
import org.jenroth.engine.evt.EvtProgram;
import org.jenroth.engine.evt.EvtSource;
import org.jenroth.engine.evt.Processor;
import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.DoorAction;
import org.jenroth.engine.graphics.FaceAttribute;
import org.jenroth.engine.graphics.RenderBillboardD3D;
import org.jenroth.engine.graphics.renderer.HudLayout;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.objects.CharacterBuff;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.Chest;
import org.jenroth.engine.objects.Condition;
import org.jenroth.engine.objects.DamageType;
import org.jenroth.engine.objects.InventoryEntry;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemEnchantment;
import org.jenroth.engine.objects.ItemEnumFunctions;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.MonsterEnumFunctions;
import org.jenroth.engine.objects.MonsterHostility;
import org.jenroth.engine.objects.MonsterTier;
import org.jenroth.engine.objects.NPC;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.PortraitId;
import org.jenroth.engine.objects.RandomItemType;
import org.jenroth.engine.objects.RegenData;
import org.jenroth.engine.objects.SpriteId;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.spells.CastSpellInfoHelpers;
import org.jenroth.engine.spells.SpellBuff;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.spells.Spells;
import org.jenroth.engine.turnengine.TurnEngineFlag;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.gui.GUIProgressBar;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.ui.UICharacter;
import org.jenroth.utility.Flags;
import org.jenroth.engine.data.DecorationData;
import org.jenroth.engine.graphics.BloodsplatContainer;
import org.jenroth.engine.graphics.DecalBuilder;
import org.jenroth.engine.graphics.IndoorLocation;
import org.jenroth.engine.graphics.Lighting;
import org.jenroth.engine.graphics.OutdoorLocation;
import org.jenroth.engine.graphics.ParticleEngine;
import org.jenroth.engine.graphics.RenderVertexSoft;
import org.jenroth.engine.graphics.SpriteFrameTable;
import org.jenroth.engine.graphics.Vis;
import org.jenroth.engine.graphics.VisPidAndDepth;
import org.jenroth.engine.graphics.VisSelectionFilter;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.LevelDecorationFlag;
import org.jenroth.engine.objects.MonsterStats;
import org.jenroth.engine.resources.ResourceManager;
import org.jenroth.engine.snapshots.TableSerialization;
import org.jenroth.engine.spells.SpellStats;
import org.jenroth.engine.tables.DecorationTable;
import org.jenroth.engine.tables.HistoryTable;
import org.jenroth.engine.tables.HostilityTable;
import org.jenroth.engine.tables.IconFrameTable;
import org.jenroth.engine.tables.ItemTable;
import org.jenroth.engine.tables.MapTable;
import org.jenroth.engine.tables.MonsterTable;
import org.jenroth.engine.tables.NPCStats;
import org.jenroth.engine.tables.ObjectTable;
import org.jenroth.engine.tables.OverlayTable;
import org.jenroth.engine.tables.PortraitFrameTable;
import org.jenroth.engine.tables.TextureFrameTable;
import org.jenroth.engine.tables.TileTable;
import org.jenroth.gui.GUIMessageQueue;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.overlay.OverlaySystem;
import org.jenroth.gui.ui.StatusBar;
import org.jenroth.gui.ui.UIGame;
import org.jenroth.gui.ui.UIPopup;
import org.jenroth.io.KeyboardActionMapping;
import org.jenroth.io.KeyboardInputHandler;
import org.jenroth.io.Mouse;
import org.jenroth.library.buildinfo.BuildInfo;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.media.MPlayer;
import org.jenroth.media.audio.AudioPlayer;
import org.jenroth.media.audio.SoundList;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Format;
import org.jenroth.utility.string.Transformations;

public class Engine implements AutoCloseable {
    private static final int RAND_MAX = 32767; // The value in the MSVC runtime.

    public static Engine engine;
    public static GameState uGameState = GameState.GAME_STATE_PLAYING;

    public boolean is_underwater = false;
    public boolean is_saturate_faces = false;
    public boolean is_fog = false; // keeps track of whether fog enabled in d3d

    public final GameConfig config;
    public EngineCallObserver callObserver;
    public final BloodsplatContainer bloodsplat_container;
    public final DecalBuilder decal_builder;
    public final SpellFxRenderer spell_fx_renedrer;
    public final Mouse mouse;
    public final ParticleEngine particle_engine;
    public final Vis vis;
    public KeyboardInputHandler keyboardInputHandler;
    public KeyboardActionMapping keyboardActionMapping;
    public EvtProgram _globalEventMap = new EvtProgram();
    public EvtProgram _localEventMap = new EvtProgram();
    public final List<String> _levelStrings = new ArrayList<>();
    public final PersistentVariables _persistentVariables = new PersistentVariables();
    public final byte[] _OE_transientVariables = new byte[50]; // These are cleared on loading a new map
    public MapId _currentLoadedMapId = MapId.MAP_INVALID;
    public MapDestination _pendingTransition = null; // Set while a map change is in flight, consumed by the loaders.
    public String _lastLoadedSaveFileName = ""; // File name of the last loaded savegame.
    public String _pendingLoadFileName = ""; // Savegame to load when the main menu FSM exits into the game loop.
    private final ResourceManager resources = new ResourceManager();
    public final GUIMessageQueue _messageQueue = new GUIMessageQueue();
    public final StatusBar _statusBar = new StatusBar();
    private final OverlaySystem overlaySystem;

    private boolean renderFramerate = false;
    private float framerate = 0.0f;
    private int framesThisSecond = 0;
    private long lastFrameTime = -1;
    private long framerateTimeElapsed = 0;

    //----- (0044E4B7) --------------------------------------------------------
    public Engine(GameConfig config, OverlaySystem overlaySystem) {
        this.config = config;
        this.overlaySystem = overlaySystem;
        this.bloodsplat_container = EngineIocContainer.resolveBloodsplatContainer();
        this.decal_builder = EngineIocContainer.resolveDecalBuilder();
        this.spell_fx_renedrer = EngineIocContainer.resolveSpellFxRenderer();
        this.mouse = EngineIocContainer.resolveMouse();
        this.particle_engine = EngineIocContainer.resolveParticleEngine();
        this.vis = EngineIocContainer.resolveVis();
        this.keyboardInputHandler = KeyboardInputHandler.keyboardInputHandler;
        this.keyboardActionMapping = KeyboardActionMapping.keyboardActionMapping;
    }

    /** An engine without debug overlays. */
    public Engine(GameConfig config) {
        this(config, null);
    }

    //----- (0044E7F3) --------------------------------------------------------
    @Override
    public void close() {
        pPrimaryWindow = GUIWindow.release(pPrimaryWindow); // Still alive if Game::run was never called.
        if (pAudioPlayer != null) {
            pAudioPlayer.close();
            pAudioPlayer = null;
        }
    }

    public static void logEngineBuildInfo() {
        mmInfo("Jenroth, revision {} built on {}", BuildInfo.gitRevision(), BuildInfo.buildTime());
        mmInfo("Extra build information: {}/{}/Java {} {}", System.getProperty("os.name"),
                System.getProperty("os.arch"), Runtime.version(),
                Objects.requireNonNullElse(Engine.class.getPackage().getImplementationVersion(), ""));
    }

    public ResourceManager resources() {
        return resources;
    }

    public void initialize() {
        pIndoor = new IndoorLocation();
        pIndoor.decal_builder = decal_builder;
        pIndoor.spell_fx_renderer = spell_fx_renedrer;
        pOutdoor = new OutdoorLocation(config);
        pOutdoor.decal_builder = decal_builder;
        pOutdoor.spell_fx_renderer = spell_fx_renedrer;

        mm7Initialize();

        gameTimer.setPaused(true);

        GUIWindow.initializeGUI();
    }

    //----- (0044E4B7) --------------------------------------------------------
    public void onGameViewportClick() {
        int clickable_distance = config.gameplay.MouseInteractionDepth.value();

        // bug fix - stops you entering shops while dialog still open.
        // was SCREEN_NPC_DIALOGUE
        if (GUIWindow.current_screen_type != ScreenType.SCREEN_GAME)
            return;

        VisPidAndDepth pidAndDepth = pickMouseForTargeting();
        Pid pid = pidAndDepth.pid();
        int distance = pidAndDepth.depth();
        boolean in_range = distance < clickable_distance;

        if (pid.type() == ObjectType.OBJECT_Sprite) {
            int item_id = pid.id();
            SpriteObject sprite = pSpriteObjects.get(item_id);
            if (sprite.isUnpickable() || sprite.uObjectDescID == 0 || !in_range) {
                pParty.dropHeldItem();
            } else {
                Interaction.itemInteraction(item_id);
            }
        } else if (pid.type() == ObjectType.OBJECT_Actor) {
            clickActor(pid.id(), in_range);
        } else if (pid.type() == ObjectType.OBJECT_Decoration) {
            int id = pid.id();
            int radius = pDecorationTable.decoration(pLevelDecorations.get(id).uDecorationDescID).uRadius;
            if (distance - radius < clickable_distance) {
                if (pParty.hasActiveCharacter()) {
                    Interaction.decorationInteraction(id, pid);
                } else {
                    // Do not interact with decoration with no active character
                    _statusBar.setEvent(LstrId.LSTR_NOBODY_IS_IN_CONDITION);
                }
            } else {
                pParty.dropHeldItem();
            }
        } else if (pid.type() == ObjectType.OBJECT_Face && in_range) {
            clickFace(pid);
        } else {
            pParty.dropHeldItem();
        }
    }

    private void clickActor(int mon_id, boolean in_range) {
        SpellId quickSpell = SpellId.SPELL_NONE;
        if (pParty.hasActiveCharacter() && !isUnderwater())
            quickSpell = pParty.activeCharacter().castableQuickSpell();

        Actor actor = pActors.get(mon_id);
        if (actor.aiState == AIState.Dead) {
            if (in_range) {
                actor.lootActor();
            } else {
                pParty.dropHeldItem();
            }
        } else if (!keyboardInputHandler.isCastOnClickToggled()) {
            if (actor.getActorsRelation(null) == MonsterHostility.HOSTILITY_FRIENDLY && actor.actorFriend()) {
                if (!in_range) {
                    pParty.dropHeldItem();
                } else if (actor.canAct()) {
                    if (pParty.hasActiveCharacter()) {
                        Interaction.interactWithActor(mon_id);
                    } else {
                        // Do not interact with actors with no active character
                        _statusBar.setEvent(LstrId.LSTR_NOBODY_IS_IN_CONDITION);
                    }
                }
            } else {
                if (pParty.bTurnBasedModeOn && pTurnEngine.turn_stage == TurnEngineStep.TE_MOVEMENT) {
                    pTurnEngine.flags = pTurnEngine.flags.with(TurnEngineFlag.TE_FLAG_8_finished);
                } else {
                    _messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Attack, 0, 0);
                }
            }
        } else if (pParty.bTurnBasedModeOn && pTurnEngine.turn_stage == TurnEngineStep.TE_MOVEMENT) {
            pParty.setAirborne(true);
        } else if (quickSpell != SpellId.SPELL_NONE && Spells.isSpellQuickCastableOnShiftClick(quickSpell)) {
            _messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_CastQuickSpellAtActor, mon_id, 0);
        } else if (pParty.pPickedItem.itemId != ItemId.ITEM_NULL) {
            pParty.dropHeldItem();
        } else if (!pParty.hasActiveCharacter()) {
            _statusBar.setEvent(LstrId.LSTR_NOBODY_IS_IN_CONDITION);
            pAudioPlayer.playUISound(SoundId.SOUND_error);
        } else {
            _messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Attack, 0, 0);
        }
    }

    private void clickFace(Pid pid) {
        int eventId = 0;

        if (uCurrentlyLoadedLevelType != LevelType.LEVEL_NULL) {
            BLVFace face = uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR
                    ? pIndoor.faces.get(pid.id()) : pOutdoor.face(pid);
            if (!face.clickable()) {
                if (pParty.pPickedItem.itemId == ItemId.ITEM_NULL) {
                    _statusBar.nothingHere();
                } else {
                    pParty.dropHeldItem();
                }
                return;
            }
            eventId = face.eventId;
        }

        if (pParty.hasActiveCharacter()) {
            Processor.runEvent(new EvtContext(EvtSource.EVT_SOURCE_MAP, eventId, pid));
        } else {
            // Do not interact with faces with no active character
            _statusBar.setEvent(LstrId.LSTR_NOBODY_IS_IN_CONDITION);
        }
    }

    /**
     * Loads the map of the pending transition behind a loading screen.
     *
     * @param _0_box_loading_1_fullscreen   Which loading screen to draw.
     */
    //----- (004646F0) --------------------------------------------------------
    public static void prepareWorld(int _0_box_loading_1_fullscreen) {
        CastSpellInfoHelpers.cancelSpellCastInProgress();
        gameTimer.setPaused(true);
        animTimer.setPaused(true);
        doPrepareWorld(false, (_0_box_loading_1_fullscreen == 0 ? 1 : 0) + 1);

        assert gameTimer.isPaused(); // DoPrepareWorld shouldn't un-pause.
        assert animTimer.isPaused();
        animTimer.setPaused(false);
        gameTimer.setPaused(false);
    }

    /**
     * Adds {@code FACE_CLICKABLE} to faces that the map data left unclickable although their event does something
     * when run. Pressure plates and faces triggered by objects or monsters are left alone. So are all faces of an
     * event that such a face triggers, unless another face of that event is already clickable.
     *
     * @param faces                         All faces of the location, with the map delta already applied.
     * @param events                        The location's events.
     */
    static void repairClickableFaces(List<BLVFace> faces, EvtProgram events) {
        Set<Integer> clickableEvents = new HashSet<>();
        Set<Integer> triggeredEvents = new HashSet<>();
        for (BLVFace face : faces) {
            if (face.eventId == 0)
                continue;
            if (face.attributes.has(FaceAttribute.FACE_CLICKABLE))
                clickableEvents.add(face.eventId);
            if (isTriggeredFace(face))
                triggeredEvents.add(face.eventId);
        }

        for (BLVFace face : faces) {
            if (face.eventId == 0 || face.attributes.has(FaceAttribute.FACE_CLICKABLE) || isTriggeredFace(face))
                continue;
            if (triggeredEvents.contains(face.eventId) && !clickableEvents.contains(face.eventId))
                continue;
            if (events.isInteractive(face.eventId))
                face.attributes = face.attributes.with(FaceAttribute.FACE_CLICKABLE);
        }
    }

    private static boolean isTriggeredFace(BLVFace face) {
        return face.attributes.has(FaceAttribute.FACE_PRESSURE_PLATE)
                || face.attributes.has(FaceAttribute.FACE_TriggerByObject)
                || face.attributes.has(FaceAttribute.FACE_TriggerByMonster);
    }

    private static List<BLVFace> loadedFaces() {
        return uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR ? pIndoor.faces : pOutdoor.faces;
    }

    /**
     * @return                              Lowercased names of the bitmaps that the loaded level draws and that
     *                                      nothing holds when the load ends: the water animation, the frames of
     *                                      animated face textures, and the terrain tiles.
     */
    private static Set<String> levelBitmapNames() {
        Set<String> result = new HashSet<>();
        for (int i = 0; i < 7; i++)
            result.add("hdwtr00" + i); // The renderer starts every level's texture arrays with these.

        Set<Integer> animationIds = new HashSet<>();
        for (BLVFace face : loadedFaces())
            if (face.isAnimated())
                animationIds.add(face.animationId);
        for (int animationId : animationIds)
            for (String name : pTextureFrameTable.animationTextureNames(animationId))
                result.add(name.toLowerCase(Locale.ROOT));

        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
            Set<Integer> tileIds = new HashSet<>();
            for (int y = 0; y < 127; y++)
                for (int x = 0; x < 127; x++)
                    tileIds.add(pOutdoor.pTerrain.tileIdByGrid(new Vec2i(x, y)));
            for (int tileId : tileIds)
                result.add(pTileTable.tile(tileId).textureName.toLowerCase(Locale.ROOT));
        }

        return result;
    }

    /**
     * @return                              Lowercased names in sprites.lod of the images that the actors,
     *                                      decorations and sprite objects of the loaded level show.
     */
    private static Set<String> levelSpriteNames() {
        Set<Integer> spriteIds = new HashSet<>();
        for (Actor actor : pActors)
            for (int spriteId : actor.spriteIds)
                spriteIds.add(spriteId);

        boolean seasonal = uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR
                && engine.config.graphics.SeasonsChange.value();
        for (LevelDecoration decoration : pLevelDecorations) {
            int spriteId = pDecorationTable.decoration(decoration.uDecorationDescID).uSpriteID;
            spriteIds.add(seasonal ? Seasons.spriteIdForSeason(spriteId, pParty.uCurrentMonth) : spriteId);
        }

        for (SpriteObject object : pSpriteObjects)
            if (object.uObjectDescID != 0)
                spriteIds.add(pObjectTable.pObjects.get(object.uObjectDescID).uSpriteID);

        Set<String> result = new HashSet<>();
        for (int spriteId : spriteIds)
            for (String name : pSpriteFrameTable.imageNames(spriteId))
                result.add(name.toLowerCase(Locale.ROOT));
        return result;
    }

    /**
     * Replaces the loaded level with the one of the pending transition.
     *
     * @param bLoading                      Whether a savegame is being loaded.
     * @param _1_fullscreen_loading_2_box   Which loading screen to draw.
     */
    //----- (00464866) --------------------------------------------------------
    public static void doPrepareWorld(boolean bLoading, int _1_fullscreen_loading_2_box) {
        engine.resetCursorPalettesLODsLevelAudioSftWindows();
        GUIProgressBar.pGameLoadingUI_ProgressBar.initialize(_1_fullscreen_loading_2_box == 1
                ? GUIProgressBar.Type.TYPE_Fullscreen : GUIProgressBar.Type.TYPE_Box);

        Arrays.fill(engine._OE_transientVariables, (byte) 0);
        assert engine._pendingTransition != null; // Nothing gets here without a map change in flight.
        assert engine._pendingTransition.map() != MapId.MAP_INVALID;
        MapId transitionMapId = engine._pendingTransition.map();
        loadMapEventsAndStrings(transitionMapId);

        // TODO(captainurist): need to zero this one out when loading a save, but is this a proper place to do that?
        AttackList.attackList.clear();
        // Clearing actors lists mean turn engine queue will have invalid actor ids
        pTurnEngine.pQueue.removeIf(item -> item.uPackedID.type() == ObjectType.OBJECT_Actor);
        int configLimit = engine.config.gameplay.MaxActors.value();
        resize(Mm7Data.ai_near_actors_targets_pid, configLimit, new Pid());
        resize(Mm7Data.ai_near_actors_ids, configLimit, 0);

        engine.setUnderwater(MapEnumFunctions.isMapUnderwater(transitionMapId));

        // Need to reset this one. Pressure plates fire when the party's floor face changes, face ids are
        // per-map, and a leftover id could fire or suppress a plate right after the transition.
        pParty.floor_face_id = -1;

        engine._currentLoadedMapId = transitionMapId;

        if (MapEnumFunctions.isMapIndoor(transitionMapId)) {
            IndoorLocation.loadAndPrepareBLV(transitionMapId, bLoading);
        } else {
            OutdoorLocation.loadAndPrepareODM(transitionMapId, bLoading);
        }

        // After the load, because the map delta overwrites face attributes.
        repairClickableFaces(MapEnumFunctions.isMapIndoor(transitionMapId) ? pIndoor.faces : pOutdoor.faces,
                engine._localEventMap);

        NPC.setNPCNamesOnLoad();
        engine.loadLevelSub();
        if (engine._currentLoadedMapId == MapId.MAP_BREEDING_ZONE
                || engine._currentLoadedMapId == MapId.MAP_WALLS_OF_MIST) {
            // Monsters here give no exp and no gold, and their typed loot is replaced with untyped random
            // items. Item drops themselves stay. treasureDropChance and treasureLevel are untouched.
            for (Actor actor : pActors) {
                actor.monsterInfo.treasureType = RandomItemType.RANDOM_ITEM_ANY;
                actor.monsterInfo.goldDiceRolls = 0;
                actor.monsterInfo.exp = 0;
            }
        }

        // OE fix - reduce maximum allowed radius in the Lincoln to stop act actors getting stuck in tight corridors.
        if (engine._currentLoadedMapId == MapId.MAP_LINCOLN)
            for (Actor actor : pActors)
                actor.radius = Math.min(actor.radius, 140);

        // OE fix - replace spirit lash with bless for clerics of the moon in the temple of baa.
        if (engine._currentLoadedMapId == MapId.MAP_TEMPLE_OF_BAA)
            for (Actor actor : pActors)
                if (actor.monsterInfo.spell2Id == SpellId.SPELL_SPIRIT_SPIRIT_LASH)
                    actor.monsterInfo.spell2Id = SpellId.SPELL_SPIRIT_BLESS;

        Mm7Data.bDialogueUI_InitializeActor_NPC_ID = 0;
        engine._pendingTransition = null;
        Processor.onMapLoad();

        // OE fix - onMapLoad() above runs the reload event of d11.evt, which zeroes the inserted key count in map
        // var 18 on a save load too. The used pedestal flags in map vars 15 to 17 stay set, and a used pedestal
        // exits its event before the count check.
        // TODO(captainurist): move to a patched d11.evt.
        if (engine._currentLoadedMapId == MapId.MAP_WALLS_OF_MIST) {
            byte[] mapVars = engine._persistentVariables.mapVars;
            mapVars[18] = (byte) ((mapVars[15] != 0 ? 1 : 0) + (mapVars[16] != 0 ? 1 : 0)
                    + (mapVars[17] != 0 ? 1 : 0));
            if (mapVars[18] == 3) { // Doors 1 and 2 are the exit, the pedestal events open them at a count of three.
                IndoorLocation.switchDoorAnimation(1, DoorAction.DOOR_ACTION_OPEN);
                IndoorLocation.switchDoorAnimation(2, DoorAction.DOOR_ACTION_OPEN);
            }
        }

        GUIProgressBar.pGameLoadingUI_ProgressBar.progress();
        Arrays.setAll(render.pBillboardRenderListD3D, i -> new RenderBillboardD3D());
        Arrays.fill(render.pSortedBillboardRenderListD3D, null);
        GUIProgressBar.pGameLoadingUI_ProgressBar.release();

        assets.releaseUnusedImagesExcept(levelBitmapNames(), levelSpriteNames());
    }

    private static <T> void resize(List<T> list, int size, T value) {
        while (list.size() > size)
            list.remove(list.size() - 1);
        while (list.size() < size)
            list.add(value);
    }

    //----- (00464479) --------------------------------------------------------
    public void resetCursorPalettesLODsLevelAudioSftWindows() {
        if (mouse != null)
            mouse.setCursorImage("MICON1");

        // Billboards are used in hit tests, and they point at images that the next level load can free.
        Renderer.uNumBillboardsToDraw = 0; // Entries used in `pBillboardRenderList`.
        render.uNumBillboardsToDrawD3D = 0; // Entries used in `pBillboardRenderListD3D`.

        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
            pIndoor.release();
        } else if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
            pOutdoor.release();
        }

        particle_engine.resetParticles();
        pSpriteFrameTable.resetLoadedSprites();
        pTextureFrameTable.resetLoadedTextures();
        spell_fx_renedrer.resetProjectiles();

        pAudioPlayer.stopSounds();
        uCurrentlyLoadedLevelType = LevelType.LEVEL_NULL;
        pParty.armageddon_timer = new Duration();

        GUIWindow.windowManager.deleteAllVisibleWindows();
        UICharacter.equipmentHitMap.clear();
    }

    //----- (00461103) --------------------------------------------------------
    public void loadLevelSub() {
        if (config.debug.NoActors.value()) {
            pActors.clear();
            Actor.nextActorReuseScanStart = 0;
        }

        Chest.generateItemsInChest();
        GUIProgressBar.pGameLoadingUI_ProgressBar.progress();
        pParty.arenaState = ArenaState.ARENA_STATE_INITIAL;
        pParty.arenaLevel = ArenaLevel.ARENA_LEVEL_INVALID;
        pNPCStats.uNewlNPCBufPos = 0;

        for (Actor actor : pActors) {
            MonsterTier tier = MonsterEnumFunctions.monsterTierForMonsterId(actor.monsterInfo.id);
            if (tier == MonsterTier.MONSTER_TIER_A)
                continue; // Weakest peasants are just peasants.

            if (actor.npcId != 0 && actor.npcId < 5000)
                continue;

            if (MonsterEnumFunctions.isPeasant(actor.monsterInfo.id)) {
                pNPCStats.initializeAdditionalNPCs(pNPCStats.pAdditionalNPC[pNPCStats.uNewlNPCBufPos],
                        actor.monsterInfo.id, HouseId.HOUSE_INVALID, _currentLoadedMapId);
                actor.npcId = (short) (pNPCStats.uNewlNPCBufPos + 5000);
                pNPCStats.uNewlNPCBufPos++;
                continue;
            }

            actor.npcId = 0;
        }

        GUIProgressBar.pGameLoadingUI_ProgressBar.progress();
        GUIProgressBar.pGameLoadingUI_ProgressBar.progress();

        if (config.debug.NoActors.value()) {
            pActors.clear();
            Actor.nextActorReuseScanStart = 0;
        }
        if (config.debug.NoDecorations.value())
            pLevelDecorations.clear();
        Processor.initDecorationEvents();

        GUIProgressBar.pGameLoadingUI_ProgressBar.progress();

        pCamera3D.vCameraPos = new Vec3f(0, 0, 100);
        pCamera3D._viewPitch = 0;
        pCamera3D._viewYaw = 0;
        if (pParty.pPickedItem.itemId != ItemId.ITEM_NULL)
            mouse.setCursorBitmapFromItemID(pParty.pPickedItem.itemId);
    }

    /**
     * Sets the texture of all faces of the loaded level that have a cog number.
     *
     * @param uFaceCog                      Cog number, zero does nothing.
     * @param pFilename                     Name of the texture.
     */
    public static void setTexture(int uFaceCog, String pFilename) {
        if (uFaceCog == 0)
            return;

        for (BLVFace face : loadedFaces())
            if (face.cogNumber == uFaceCog)
                face.setTexture(pFilename);
    }

    /**
     * Sets or clears an attribute of all faces of the loaded level that have a cog number.
     *
     * @param sCogNumber                    Cog number, zero does nothing.
     * @param bit                           Attribute to change.
     * @param on                            Whether to set or clear it.
     */
    public static void setFacesBit(int sCogNumber, Flags<FaceAttribute> bit, boolean on) {
        if (sCogNumber == 0)
            return;

        for (BLVFace face : loadedFaces())
            if (face.cogNumber == sCogNumber)
                face.attributes = on ? face.attributes.with(bit) : face.attributes.without(bit);
    }

    /**
     * Shows or hides the level decorations that have a cog number, and optionally replaces them.
     *
     * @param uCog                          Cog number.
     * @param isVisible                     Whether the decorations are shown.
     * @param pFileName                     Name of the new decoration, empty or "0" to keep the current one.
     */
    public static void setDecorationSprite(int uCog, boolean isVisible, String pFileName) {
        for (LevelDecoration decoration : pLevelDecorations) {
            if (decoration.uCog != uCog)
                continue;

            if (!pFileName.isEmpty() && !pFileName.equals("0"))
                decoration.uDecorationDescID = pDecorationTable.decorationId(pFileName);

            decoration.uFlags = isVisible
                    ? decoration.uFlags.without(LevelDecorationFlag.LEVEL_DECORATION_INVISIBLE)
                    : decoration.uFlags.with(LevelDecorationFlag.LEVEL_DECORATION_INVISIBLE);
        }
    }

    //----- (0047A815) --------------------------------------------------------
    public void drawParticles() {
        particle_engine.draw();
    }

    public void toggleOverlays() {
        boolean isEnabled = overlaySystem.isEnabled();
        overlaySystem.setEnabled(!isEnabled);
        if (!isEnabled) {
            // Opening overlay: suspend mouselook. No-op if it was already Disabled.
            mouse.setMouseLook(Mouse.MouseLookState.Suspended);
        } else {
            // Closing overlay: restore mouselook if it was suspended before we opened.
            mouse.restoreMouseLook();
        }
    }

    public boolean isOverlayOpen() {
        return overlaySystem != null && overlaySystem.isEnabled();
    }

    public void disableOverlays() {
        if (overlaySystem != null)
            overlaySystem.setEnabled(false);
    }

    /**
     * Closes right click popups and resumes the game if nothing else keeps it paused.
     */
    public static void backToGame() {
        UIPopup.holdingMouseRightButton = false;
        UIPopup.rightClickItemActionPerformed = false;
        UIPopup.identifyOrRepairReactionPlayed = false;
        UIPopup.monsterIdReactionPlayed = false;

        GUIWindow.pGUIWindow_ScrollWindow = GUIWindow.release(GUIWindow.pGUIWindow_ScrollWindow);

        if (GUIWindow.current_screen_type == ScreenType.SCREEN_GAME && GUIWindow.sCurrentMenuID == MenuType.MENU_NONE
                && GUIWindow.pGUIWindow_CastTargetedSpell == null)
            gameTimer.setPaused(false);
    }

    //----- (0044EA5E) --------------------------------------------------------
    public VisPidAndDepth pickMouse(float fPickDepth, int uMouseX, int uMouseY, VisSelectionFilter sprite_filter,
                                     VisSelectionFilter face_filter) {
        if (pViewport.contains(new Vec2i(uMouseX, uMouseY)))
            return vis.pickMouse(fPickDepth, uMouseX, uMouseY, sprite_filter, face_filter);
        return new VisPidAndDepth();
    }

    //----- (0044EB12) --------------------------------------------------------
    public VisPidAndDepth pickKeyboard(float pick_depth, VisSelectionFilter sprite_filter,
                                        VisSelectionFilter face_filter) {
        if (GUIWindow.current_screen_type == ScreenType.SCREEN_GAME)
            return vis.pickKeyboard(pick_depth, sprite_filter, face_filter);
        return new VisPidAndDepth();
    }

    public VisPidAndDepth pickMouseForInfo() {
        Vec2i pt = mouse.position();
        return pickMouse(pCamera3D.getMouseInfoDepth(), pt.x(), pt.y(), Vis.vis_anything_filter, Vis.vis_face_filter);
    }

    public VisPidAndDepth pickMouseForTargeting() {
        Vec2i pt = mouse.position();
        return pickMouse(config.gameplay.RangedAttackDepth.value(), pt.x(), pt.y(), Vis.vis_anything_filter,
                Vis.vis_face_filter);
    }

    public VisPidAndDepth pickMouseForInteraction() {
        Vec2i pt = mouse.position();
        return pickMouse(config.gameplay.MouseInteractionDepth.value(), pt.x(), pt.y(), Vis.vis_anything_filter,
                Vis.vis_face_filter);
    }

    private void drawWorld() {
        render.syncViewport();
        setSaturateFaces(pParty.checkPartyPerceptionAgainstCurrentMap());

        pCamera3D._viewPitch = pParty._viewPitch;
        pCamera3D._viewYaw = pParty._viewYaw;
        float yaw = (float) (2 * Math.PI * pParty._viewYaw / 2048.0);
        pCamera3D.vCameraPos = new Vec3f(
                pParty.pos.x() - pParty._yawGranularity * (float) Math.cos(yaw),
                pParty.pos.y() - pParty._yawGranularity * (float) Math.sin(yaw),
                pParty.pos.z() + pParty.eyeLevel); // 193, but real 353

        pCamera3D.calculateRotations(pParty._viewYaw, pParty._viewPitch);
        pCamera3D.createViewMatrixAndProjectionScale();
        pCamera3D.buildViewFrustum();

        if (pMovie_Track == null) {
            render.beginScene3D();

            if (!GUIWindow.pauseGameDrawing()) {
                if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
                    pIndoor.draw();
                } else {
                    assert uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR;
                    pOutdoor.draw();
                }

                decal_builder.drawBloodsplats();
            }
            render.drawBillboardsAndMaybeRenderSpecialEffectsAndEndScene();
        }
    }

    public void drawOverlay() {
        if (overlaySystem != null)
            overlaySystem.drawOverlays();
    }

    private void drawHUD() {
        // 2d from now on
        render.beginScene2D();
        render.syncViewport();
        GUIWindow.syncPrimaryWindowLayout();

        int ox = render.activeUiOffsetX();
        if (ox > 0) {
            Sizei renDims = render.getRenderDimensions();
            render.resetUIClipRect();
            render.fillRect(new Recti(-ox, 0, ox, renDims.h()), colorTable.Black);
            render.fillRect(new Recti(640, 0, Math.max(0, renDims.w() - 640 - ox), renDims.h()), colorTable.Black);
            render.drawTwodVerts();
        }

        drawGUI();
        GUIWindow.guiUpdateWindows();
        pParty.updateCharactersAndHirelingsEmotions();

        mouse.drawCursor();
    }

    //----- (0044103C) --------------------------------------------------------
    public void draw() {
        drawWorld();
        drawHUD();
        render.flushAndScale();
        drawOverlay();
        render.swapBuffers();
    }

    public void drawGUI() {
        render.resetUIClipRect();

        UIGame.gameUIDrawRightPanelFrames();
        _statusBar.draw();

        HudLayout hud = render.hudLayout();
        if (pMovie_Track == null && uGameState != GameState.GAME_STATE_CHANGE_LOCATION)
            UIGame.gameUIDrawMinimap(new Recti(488 + hud.rightShiftX(), 16, 137, 117), viewparams.uMinimapZoom);

        UIGame.gameUIDrawPartySpells();
        UIGame.gameUIDrawHiredNPCs();

        UIGame.gameUIDrawPortraits();
        UIGame.gameUIDrawLifeManaBars();
        UIGame.gameUIDrawCharacterSelectionFrame();
        if (UIGame.shouldAlterRightPanel())
            UIGame.gameUIDrawRightPanel();

        if (pMovie_Track == null) {
            spell_fx_renedrer.drawPlayerBuffAnims();
            turnBasedOverlay.draw();
            UIGame.gameUIDrawTorchlightAndWizardEye();
        }

        if (GUIWindow.current_screen_type == ScreenType.SCREEN_GAME &&
                uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR)
            pWeather.draw(); // Ritor1: my include

        if (lastFrameTime < 0)
            lastFrameTime = platform.tickCount();
        long frame_dt = platform.tickCount() - lastFrameTime;
        lastFrameTime = platform.tickCount();
        framerateTimeElapsed += frame_dt;
        if (framerateTimeElapsed >= 1000) {
            framerate = framesThisSecond * (1000.0f / framerateTimeElapsed);

            framerateTimeElapsed = 0;
            framesThisSecond = 0;
            renderFramerate = true;
        }

        ++framesThisSecond;

        if (config.debug.ShowFPS.value())
            drawDebugInfo();
    }

    private void drawDebugInfo() {
        Recti frame = pPrimaryWindow.frameRect;
        if (renderFramerate) {
            GUIWindow.drawText(assets.pFontArrus, new Vec2i(494, 0), colorTable.White,
                    Format.format("FPS: {: .4f}", framerate), frame);
        }

        GUIWindow.drawText(assets.pFontArrus, new Vec2i(300, 0), colorTable.White,
                Format.format("DrawCalls: {}", render.drawcalls), frame);
        render.drawcalls = 0;

        int debug_info_offset = 16;
        GUIWindow.drawText(assets.pFontArrus, new Vec2i(16, debug_info_offset), colorTable.White,
                Format.format("Party position:         {:.2f} {:.2f} {:.2f}", pParty.pos.x(), pParty.pos.y(),
                        pParty.pos.z()), frame);
        debug_info_offset += 16;

        GUIWindow.drawText(assets.pFontArrus, new Vec2i(16, debug_info_offset), colorTable.White,
                Format.format("Party yaw/pitch:     {} {}", pParty._viewYaw, pParty._viewPitch), frame);
        debug_info_offset += 16;

        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
            GUIWindow.drawText(assets.pFontArrus, new Vec2i(16, debug_info_offset), colorTable.White,
                    Format.format("Party Sector ID:       {}/{} ({})\n", pBLVRenderParams.uPartySectorID,
                            pIndoor.sectors.size(), pBLVRenderParams.uPartyEyeSectorID), frame);
            debug_info_offset += 16;
        }

        String floor_level_str = "";

        if (uGameState == GameState.GAME_STATE_CHANGE_LOCATION) {
            floor_level_str = "Loading Level!";
        } else if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
            IndoorLocation.BLVFloorLevel floor =
                    IndoorLocation.blvGetFloorLevel(pParty.pos, pBLVRenderParams.uPartySectorID);
            floor_level_str = Format.format(
                    "BLV_GetFloorLevel: {}   face_id {}\nNodes: {}, Faces: {} ({}), Sectors: {}\n",
                    floor.z(), floor.faceId(), pBspRenderer.num_nodes, pBspRenderer.num_faces,
                    pBLVRenderParams.uNumFacesRenderedThisFrame, pBspRenderer.uNumVisibleNotEmptySectors);
        } else if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
            OutdoorLocation.ODMFloorLevel floor = OutdoorLocation.odmGetFloorLevel(pParty.pos);
            floor_level_str = Format.format("ODM_GetFloorLevel: {}   on_water: {}  on: {}\n",
                    floor.z(), floor.onWater() ? "true" : "false",
                    floor.faceId() == -1 ? "---" : Format.format("Face={}", floor.faceId()));
        }

        GUIWindow.drawText(assets.pFontArrus, new Vec2i(16, debug_info_offset), colorTable.White, floor_level_str,
                frame);
    }

    //----- (0044EE7C) --------------------------------------------------------
    private static void drawDebugCylinder(Vec3f center_lo, float radius, float height, Color color) {
        final int SEGMENTS = 12;
        RenderVertexSoft prev_lo = new RenderVertexSoft();
        RenderVertexSoft prev_hi = new RenderVertexSoft();
        for (int i = 0; i <= SEGMENTS; ++i) {
            float angle = (float) (2.0 * Math.PI * i / SEGMENTS);
            float dx = radius * (float) Math.cos(angle);
            float dy = radius * (float) Math.sin(angle);
            RenderVertexSoft cur_lo = new RenderVertexSoft();
            RenderVertexSoft cur_hi = new RenderVertexSoft();
            cur_lo.vWorldPosition = new Vec3f(center_lo.x() + dx, center_lo.y() + dy, center_lo.z());
            cur_hi.vWorldPosition = new Vec3f(center_lo.x() + dx, center_lo.y() + dy,
                    center_lo.z() + height + radius);
            if (i > 0) {
                pCamera3D.doDrawDebugLineSw(prev_lo, color, cur_lo, color, 0);
                pCamera3D.doDrawDebugLineSw(prev_hi, color, cur_hi, color, 0);
            }
            if (i % (SEGMENTS / 4) == 0)
                pCamera3D.doDrawDebugLineSw(cur_lo, color, cur_hi, color, 0);
            prev_lo = cur_lo;
            prev_hi = cur_hi;
        }
    }

    public void drawDebugOutlines() {
        if (config.debug.LightmapDecals.value()) {
            Lighting.drawLightsDebugOutlines(-1);
            decal_builder.drawDecalDebugOutlines();
        }

        if (config.debug.CollisionOutlines.value()) {
            for (Actor actor : pActors) {
                if (actor.aiState == AIState.Removed || actor.aiState == AIState.Disabled ||
                        actor.aiState == AIState.Materializing || actor.aiState == AIState.Dead ||
                        actor.aiState == AIState.Dying)
                    continue;
                Color col = actor.monsterInfo.flying ? colorTable.Yellow : colorTable.NeonGreen;
                drawDebugCylinder(actor.pos, actor.radius, actor.height, col);
            }
            drawDebugCylinder(pParty.pos, pParty.radius, pParty.height, colorTable.Azure);

            for (LevelDecoration decor : pLevelDecorations) {
                if (decor.uFlags.has(LevelDecorationFlag.LEVEL_DECORATION_INVISIBLE))
                    continue;
                DecorationData desc = pDecorationTable.decoration(decor.uDecorationDescID);
                if (desc.canMoveThrough())
                    continue;
                drawDebugCylinder(decor.vPosition, desc.uRadius, desc.uDecorationHeight, colorTable.OrangeyRed);
            }
        }
    }

    public void stackPartyTorchLight() {
        int TorchLightDistance = config.graphics.TorchlightDistance.value();
        // TODO(pskelton): set this on level load
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR)
            TorchLightDistance = 1024;
        if (TorchLightDistance > 0) { // lightspot around party
            if (pParty.torchlightActive()) {
                // max is 800 * torchlight
                // min is 800
                int MinTorch = TorchLightDistance;
                int MaxTorch = TorchLightDistance * pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_TORCHLIGHT).power;

                int torchLightFlicker = config.graphics.TorchlightFlicker.value();
                if (torchLightFlicker > 0) {
                    // torchlight flickering effect
                    int ran = vrng.random(RAND_MAX);
                    // TODO(captainurist): this math makes no sense
                    int mod = (int) ((ran - (RAND_MAX * .4)) / torchLightFlicker);
                    TorchLightDistance = (int) (pParty.TorchLightLastIntensity + mod);

                    // clamp
                    if (TorchLightDistance < MinTorch)
                        TorchLightDistance = MinTorch;
                    if (TorchLightDistance > MaxTorch)
                        TorchLightDistance = MaxTorch;
                } else {
                    TorchLightDistance = MaxTorch;
                }
            }

            // TODO(pskelton): move this
            // if outdoors and its day turn off
            if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR && !pWeather.bNight)
                TorchLightDistance = 0;

            pParty.TorchLightLastIntensity = TorchLightDistance;

            pMobileLightsStack.addLight(pCamera3D.vCameraPos, pBLVRenderParams.uPartySectorID, TorchLightDistance,
                    colorTable.CarbonGray, (byte) _4E94D0_light_type);
        }
    }

    //----- (004651F4) --------------------------------------------------------
    public void mm7Initialize() {
        int seed = (int) platform.tickCount();
        grng.seed(seed);
        vrng.seed(seed);

        gameTimer = new Timer();

        pParty = new Party();
        pParty.eyeLevel = config.gameplay.PartyEyeLevel.value();
        pParty.height = config.gameplay.PartyHeight.value();
        pParty.walkSpeed = config.gameplay.PartyWalkSpeed.value();

        pAudioPlayer = new AudioPlayer();

        resources.open(config.graphics.Saturation.value(), config.graphics.Lightness.value());

        localization = new Localization();
        localization.initialize(resources);

        pSpriteFrameTable = new SpriteFrameTable();
        TableSerialization.deserialize(resources.eventsData("dsft.bin"), pSpriteFrameTable);

        pTextureFrameTable = new TextureFrameTable();
        TableSerialization.deserialize(resources.eventsData("dtft.bin"), pTextureFrameTable);

        pTileTable = new TileTable();
        TableSerialization.deserialize(resources.eventsData("dtile.bin"), pTileTable);

        pPortraitFrameTable = new PortraitFrameTable();
        TableSerialization.deserialize(resources.eventsData("dpft.bin"), pPortraitFrameTable);

        pIconsFrameTable = new IconFrameTable();
        TableSerialization.deserialize(resources.eventsData("dift.bin"), pIconsFrameTable);

        pDecorationTable = new DecorationTable();
        TableSerialization.deserialize(resources.eventsData("ddeclist.bin"), pDecorationTable);

        pObjectTable = new ObjectTable();
        TableSerialization.deserialize(resources.eventsData("dobjlist.bin"), pObjectTable);

        pMonsterTable = new MonsterTable();
        TableSerialization.deserialize(resources.eventsData("dmonlist.bin"), pMonsterTable);

        pOverlayTable = new OverlayTable();
        TableSerialization.deserialize(resources.eventsData("doverlay.bin"), pOverlayTable);

        pSoundList = new SoundList();
        TableSerialization.deserialize(resources.eventsData("dsounds.bin"), pSoundList);

        if (!config.debug.NoSound.value())
            pAudioPlayer.initialize();

        pMediaPlayer = new MPlayer();
        pMediaPlayer.initialize();

        if (config.graphics.GenerateTiles.value())
            resources.addGeneratedTiles(pTileTable);

        engineFlags = engineFlags.with(EngineFlag.ENGINE_ESCAPE_ENABLED);
    }

    //----- (00465D0B) --------------------------------------------------------
    public void secondaryInitialization() {
        mouse.initialize();

        pMapTable = new MapTable();
        pMapTable.initialize(resources.eventsText("MapStats.txt"), pMonsterTable);

        pMonsterStats = new MonsterStats();
        pMonsterStats.initialize(resources.eventsText("monsters.txt"));
        pMonsterStats.initializePlacements(resources.eventsText("placemon.txt"));

        pSpellStats = new SpellStats();
        pSpellStats.initialize(resources.eventsText("spells.txt"));

        pHostilityTable = new HostilityTable();
        pHostilityTable.initialize(resources.eventsText("hostile.txt"));

        pHistoryTable = new HistoryTable();
        pHistoryTable.initialize(resources.eventsText("history.txt"));

        pItemTable = new ItemTable();
        pItemTable.initialize(resources);

        initializeHouses(resources.eventsText("2dEvents.txt"));

        spell_fx_renedrer.loadEffectBitmaps();

        pNPCStats = new NPCStats();
        pNPCStats.initialize(resources);

        initializeQuests(resources.eventsText("quests.txt"));
        initializeAutonotes(resources.eventsText("autonote.txt"));
        initializeAwards(resources.eventsText("awards.txt"));
        initializeTransitions(resources.eventsText("trans.txt"));
        initializeMerchants(resources.eventsText("merchant.txt"));
        initializeMessageScrolls(resources.eventsText("scroll.txt"));
        initializeChests();

        _globalEventMap = EvtProgram.load(resources.eventsData("global.evt"));

        initializeGamesLODNewLOD();
    }

    public boolean isUnderwater() {
        return is_underwater;
    }

    public void setUnderwater(boolean is_underwater) {
        this.is_underwater = is_underwater;
    }

    public boolean isSaturateFaces() {
        return is_saturate_faces;
    }

    public void setSaturateFaces(boolean is_saturate_faces) {
        this.is_saturate_faces = is_saturate_faces;
    }

    public boolean isFog() {
        return is_fog;
    }

    public void setFog(boolean is_fog) {
        this.is_fog = is_fog; // fog off rather than on??
    }

    //----- (00494035) --------------------------------------------------------
    public static void timedEffectsWaterWalkingDamageEtc(Duration dt) {
        Time oldTime = pParty.getPlayingTime();
        Time newTime = oldTime.plus(dt);
        pParty.playing_time = newTime;

        CivilTime time = newTime.toCivilTime();
        pParty.uCurrentTimeSecond = time.second();
        pParty.uCurrentMinute = time.minute();
        pParty.uCurrentHour = time.hour();
        pParty.uCurrentMonthWeek = time.week() - 1;
        pParty.uCurrentDayOfMonth = time.day() - 1;
        pParty.uCurrentMonth = time.month() - 1;
        pParty.uCurrentYear = time.year();

        // New day dawns at 3am.
        Time next3am = Time.fromDurationSinceSilence(oldTime.toDurationSinceSilence().minus(Duration.fromHours(3))
                .roundedUp(Duration.fromDays(1)).plus(Duration.fromHours(3)));
        if (oldTime.compareTo(next3am) < 0 && newTime.compareTo(next3am) >= 0)
            startNewDay();

        // TODO(pskelton): do water and lava damage need to be more accurate to dt?
        // water damage
        if (pParty.uFlags.has(PartyFlag.PARTY_FLAG_WATER_DAMAGE)
                && pParty._6FC_water_lava_timer.compareTo(pParty.getPlayingTime()) < 0) {
            pParty._6FC_water_lava_timer = pParty.getPlayingTime().plus(Duration.fromTicks(128));
            for (OeCharacter character : pParty.pCharacters) {
                if (character.wearsItem(ItemId.ITEM_RELIC_HARECKS_LEATHER)
                        || character.wearsEnchantedItem(ItemEnchantment.ITEM_ENCHANTMENT_OF_WATER_WALKING)
                        || character.pCharacterBuffs.get(CharacterBuff.CHARACTER_BUFF_WATER_WALK).active()) {
                    character.playEmotion(PortraitId.PORTRAIT_SMILE, new Duration());
                } else if (!character.hasUnderwaterSuitEquipped()) {
                    // TODO(pskelton): fire damage?
                    character.receiveDamage((int) (character.getMaxHealth() * 0.1), DamageType.DAMAGE_FIRE);
                    engine._statusBar.setEventShort(LstrId.LSTR_YOU_ARE_DROWNING);
                } else {
                    character.playEmotion(PortraitId.PORTRAIT_SMILE, new Duration());
                }
            }
        }

        // lava damage
        if (pParty.uFlags.has(PartyFlag.PARTY_FLAG_BURNING)
                && pParty._6FC_water_lava_timer.compareTo(pParty.getPlayingTime()) < 0) {
            pParty._6FC_water_lava_timer = pParty.getPlayingTime().plus(Duration.fromTicks(128));

            for (OeCharacter character : pParty.pCharacters)
                character.receiveDamage((int) (character.getMaxHealth() * 0.1), DamageType.DAMAGE_FIRE);
            engine._statusBar.setEventShort(LstrId.LSTR_YOU_ARE_BURNING);
        }

        regeneratePartyHealthMana();

        // TODO(captainurist): #time drop once we move to msecs in duration.
        Duration recoveryTimeDt = dt.plus(pParty._roundingDt);
        pParty._roundingDt = new Duration();
        // half recovery speed if party is running
        if (pParty.uFlags2.has(PartyFlag2.PARTY_FLAGS_2_RUNNING) && recoveryTimeDt.ticks() > 0) {
            pParty._roundingDt = recoveryTimeDt.mod(Duration.fromTicks(2));
            recoveryTimeDt = recoveryTimeDt.dividedBy(2L);
        }

        for (OeCharacter character : pParty.pCharacters) {
            if (character.timeToRecovery.ticks() != 0 && recoveryTimeDt.ticks() > 0)
                character.recover(recoveryTimeDt);

            if (character.getBaseEndurance() + character.health >= 1
                    || character.pCharacterBuffs.get(CharacterBuff.CHARACTER_BUFF_PRESERVATION).active()) {
                if (character.health < 1)
                    character.setCondition(Condition.CONDITION_UNCONSCIOUS, 0);
            } else {
                character.setCondition(Condition.CONDITION_DEAD, 0);
            }

            if (character.pCharacterBuffs.get(CharacterBuff.CHARACTER_BUFF_HASTE).isExpired(newTime))
                character.setCondition(Condition.CONDITION_WEAK, 0);

            for (SpellBuff buff : character.pCharacterBuffs)
                if (buff.isExpired(newTime))
                    buff.reset();
        }

        if (pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_HASTE).isExpired(newTime))
            for (OeCharacter character : pParty.pCharacters)
                character.setCondition(Condition.CONDITION_WEAK, 0);

        for (SpellBuff buff : pParty.pPartyBuffs)
            if (buff.isExpired(newTime))
                buff.reset();

        // Check if Fly/Water Walk caster can act
        for (PartyBuff buffIdx : List.of(PartyBuff.PARTY_BUFF_WATER_WALK, PartyBuff.PARTY_BUFF_FLY)) {
            SpellBuff pBuff = pParty.pPartyBuffs.get(buffIdx);
            if (!pBuff.active())
                continue;

            if (!pBuff.isGM) {
                if (!pParty.pCharacters[pBuff.caster].canAct()) {
                    pBuff.reset();
                    if (buffIdx == PartyBuff.PARTY_BUFF_FLY)
                        pParty.bFlying = 0;
                }
            }
        }

        maybeWakeSoloSurvivor();
        updatePartyDeathState();
        dropFocusFromIncapacitatedCharacter();
    }

    private static void startNewDay() {
        pParty.pHirelings[0].hasUsedAbility = 0;
        pParty.pHirelings[1].hasUsedAbility = 0;

        for (int i = 0; i < pNPCStats.uNumNewNPCs; ++i)
            pNPCStats.pNPCData[i].hasUsedAbility = 0;

        ++pParty.days_played_without_rest;
        if (pParty.days_played_without_rest > 1) {
            for (OeCharacter character : pParty.pCharacters)
                character.setCondWeakWithBlockCheck(0);

            // starving
            if (pParty.getFood() > 0) {
                pParty.takeFood(1);
            } else {
                for (OeCharacter character : pParty.pCharacters)
                    character.health = character.health / (pParty.days_played_without_rest + 1) + 1;
            }

            // players go insane without rest
            if (pParty.days_played_without_rest > 3) {
                for (OeCharacter character : pParty.pCharacters) {
                    character.resetTempBonuses();
                    if (!character.isPetrified() && !character.isEradicated() && !character.isDead()) {
                        if (grng.random(100) < 5 * pParty.days_played_without_rest)
                            character.setCondDeadWithBlockCheck(0);
                        if (grng.random(100) < 10 * pParty.days_played_without_rest)
                            character.setCondInsaneWithBlockCheck(0);
                    }
                }
            }
        }
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR)
            pOutdoor.setFog();

        for (OeCharacter character : pParty.pCharacters) {
            character.uNumDivineInterventionCastsThisDay = 0;
            character.uNumArmageddonCasts = 0;
            // TODO(pskelton): adding this here for now but behaviour around firespike permanence needs checking
            character.uNumFireSpikeCasts = 0;
        }
    }

    /**
     * Wakes up one sleeping character if nobody can act and the party isn't resting.
     */
    public static void maybeWakeSoloSurvivor() {
        if (GUIWindow.current_screen_type == ScreenType.SCREEN_REST)
            return;

        if (pParty.canActCount() != 0)
            return;

        // Try waking up a single character.
        for (OeCharacter character : pParty.pCharacters) {
            if (character.conditions.has(Condition.CONDITION_SLEEP)
                    && character.conditions.hasNone(Condition.CONDITION_PARALYZED, Condition.CONDITION_UNCONSCIOUS,
                            Condition.CONDITION_DEAD, Condition.CONDITION_PETRIFIED,
                            Condition.CONDITION_ERADICATED)) {
                character.conditions.reset(Condition.CONDITION_SLEEP);
                pParty.setActiveToFirstCanAct();
                break;
            }
        }
    }

    public static void updatePartyDeathState() {
        if (GUIWindow.current_screen_type != ScreenType.SCREEN_REST && pParty.canActCount() == 0)
            uGameState = GameState.GAME_STATE_PARTY_DIED;
    }

    public static void dropFocusFromIncapacitatedCharacter() {
        if (GUIWindow.current_screen_type != ScreenType.SCREEN_REST && pParty.hasActiveCharacter()
                && !pParty.activeCharacter().canAct())
            pParty.switchToNextActiveCharacter();
    }

    /**
     * @return                              Number of multiples of {@code interval} in {@code [lo, hi)}.
     */
    private static int ticksBetween(Duration lo, Duration hi, Duration interval) {
        Duration loUp = lo.roundedUp(interval);
        Duration hiDn = hi.minus(Duration.fromTicks(1)).roundedDown(interval);
        return (int) (hiDn.minus(loUp).dividedBy(interval) + 1);
    }

    /**
     * Runs the health and mana regeneration and drain for the five minute marks passed since the last run.
     */
    public static void regeneratePartyHealthMana() {
        Duration newTime = pParty.getPlayingTime().toDurationSinceSilence();
        Duration oldTime = pParty.last_regenerated.toDurationSinceSilence();

        // This used to trigger if:
        // - Current time is at a 5-min mark (time.toMinutes() % 5 == 0),
        // - Or if at least 5 mins have passed.
        //
        // And then there was a loop that went in 5-min increments to do regen several times if for example 15 minutes
        // have passed.
        //
        // New logic is:
        // - Calculate the number of 5-min ticks that have passed. E.g. there is only one 5-min tick between 1 and 9.
        // - Do a single run of the logic below.
        int ticks5 = ticksBetween(oldTime, newTime, Duration.fromMinutes(5));
        if (ticks5 <= 0)
            return;

        // Mana drain from flying
        // GM does not drain
        SpellBuff fly = pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_FLY);
        if (!engine.config.debug.AllMagic.value() && pParty.flyActive() && !fly.isGM) {
            if (pParty.bFlying != 0) {
                OeCharacter caster = pParty.pCharacters[fly.caster];
                caster.mana = Math.max(0, caster.mana - ticks5);
            }
        }

        // Mana drain from water walk
        // GM does not drain
        SpellBuff waterWalk = pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_WATER_WALK);
        if (!engine.config.debug.AllMagic.value() && pParty.waterWalkActive() && !waterWalk.isGM) {
            if (pParty.uFlags.has(PartyFlag.PARTY_FLAG_STANDING_ON_WATER)) {
                OeCharacter caster = pParty.pCharacters[waterWalk.caster];

                int ticksW = ticks5;
                // Vanilla bug: Water Walk drains mana with the same speed as Fly.
                if (engine.config.gameplay.FixWaterWalkManaDrain.value())
                    ticksW = ticksBetween(oldTime, newTime, Duration.fromMinutes(20));

                caster.mana = Math.max(0, caster.mana - ticksW);
            }
        }

        // Immolation fire spell aura damage.
        // Note that immolation hits only once, even if we have more than 1 tick. This is intentional, because why
        // would you care about immolation if you're traveling, or if you're in jail? You won't be getting several
        // ticks here during normal gameplay.
        if (pParty.immolationActive())
            damageActorsWithImmolation();

        for (OeCharacter character : pParty.pCharacters)
            regenerateCharacter(character, ticks5);

        pParty.last_regenerated = pParty.getPlayingTime();
    }

    private static void damageActorsWithImmolation() {
        SpriteObject spellSprite = new SpriteObject();
        spellSprite.containing_item.reset();
        spellSprite.spell_level = pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_IMMOLATION).power;
        spellSprite.spell_skill = pParty.immolationSkillLevel();
        spellSprite.spriteId = SpriteId.SPRITE_SPELL_FIRE_IMMOLATION;
        spellSprite.uSpellID = SpellId.SPELL_FIRE_IMMOLATION;
        spellSprite.uObjectDescID =
                pObjectTable.objectIDByItemID(Spells.SpellSpriteMapping.get(SpellId.SPELL_FIRE_IMMOLATION));
        spellSprite.field_60_distance_related_prolly_lod = 0;
        spellSprite.uAttributes = Flags.none();
        spellSprite.uSectorID = 0;
        spellSprite.timeSinceCreated = new Duration();
        int caster = pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_IMMOLATION).caster;
        if (caster == -1) // Cast by a map event, or loaded from a vanilla save.
            caster = pParty.hasActiveCharacter() ? pParty.activeCharacterIndex() : 0;
        spellSprite.spell_caster_pid = Pid.character(caster);
        spellSprite.uFacing = 0;

        int[] actorsAffectedByImmolation = new int[100];
        int numberOfActorsAffected = pParty.immolationAffectedActors(actorsAffectedByImmolation, 100, 307);
        int totalDmg = 0;
        int hitCount = 0;
        for (int idx = 0; idx < numberOfActorsAffected; ++idx) {
            int actorID = actorsAffectedByImmolation[idx];
            spellSprite.vPosition = pActors.get(actorID).pos;
            spellSprite.spell_target_pid = new Pid(ObjectType.OBJECT_Actor, actorID);
            int spriteIndex = spellSprite.create(0, 0, 0, 0);
            int thisDmg = Actor.damageMonsterFromParty(new Pid(ObjectType.OBJECT_Sprite, spriteIndex), actorID,
                    new Vec3f());
            if (thisDmg != 0)
                hitCount++;
            totalDmg += thisDmg;
        }

        // Override status bar
        if (engine.config.settings.ShowHits.value() && totalDmg > 0)
            engine._statusBar.setEvent(LstrId.LSTR_IMMOLATION_DAMAGE, totalDmg, hitCount);
    }

    private static void regenerateCharacter(OeCharacter character, int ticks5) {
        if (character.conditions.hasAny(Condition.CONDITION_DEAD, Condition.CONDITION_ERADICATED))
            return; // No HP/MP regen/drain for dead characters.

        RegenData thisChar = new RegenData();
        // Item regeneration
        for (InventoryEntry entry : character.inventory.functionalEquipment()) {
            Item item = entry.get();
            if (!ItemEnumFunctions.isRegular(item.itemId)) {
                if (item.itemId == ItemId.ITEM_RELIC_ETHRICS_STAFF) {
                    boolean undead = character.classType == CharacterClass.CLASS_LICH
                            || character.conditions.has(Condition.CONDITION_ZOMBIE);
                    // Vanilla bug: the staff drained every wielder, while its description only has it drain mortals.
                    if (!undead)
                        character.health -= ticks5;
                }
                if (item.itemId == ItemId.ITEM_ARTIFACT_HERMES_SANDALS) {
                    thisChar.hpRegen++;
                    thisChar.spRegen++;
                }
                if (item.itemId == ItemId.ITEM_ARTIFACT_MINDS_EYE)
                    thisChar.spRegen++;
                if (item.itemId == ItemId.ITEM_ARTIFACT_HEROS_BELT)
                    thisChar.hpRegen++;
            } else {
                ItemEnchantment specialEnchantment = item.specialEnchantment;
                if (specialEnchantment == ItemEnchantment.ITEM_ENCHANTMENT_OF_REGENERATION
                        || specialEnchantment == ItemEnchantment.ITEM_ENCHANTMENT_OF_LIFE
                        || specialEnchantment == ItemEnchantment.ITEM_ENCHANTMENT_OF_PHOENIX
                        || specialEnchantment == ItemEnchantment.ITEM_ENCHANTMENT_OF_TROLL) {
                    thisChar.hpRegen++;
                }

                if (specialEnchantment == ItemEnchantment.ITEM_ENCHANTMENT_OF_MANA
                        || specialEnchantment == ItemEnchantment.ITEM_ENCHANTMENT_OF_ECLIPSE
                        || specialEnchantment == ItemEnchantment.ITEM_ENCHANTMENT_OF_UNICORN) {
                    thisChar.spRegen++;
                }

                if (specialEnchantment == ItemEnchantment.ITEM_ENCHANTMENT_OF_PLENTY) {
                    thisChar.hpRegen++;
                    thisChar.spRegen++;
                }
            }
        }

        // Regeneration buff.
        SpellBuff regeneration = character.pCharacterBuffs.get(CharacterBuff.CHARACTER_BUFF_REGENERATION);
        if (regeneration.active())
            thisChar.hpSpellRegen = 5 * regeneration.power;

        // Warlock mana regen.
        if (NPC.partyHasDragon() && character.classType == CharacterClass.CLASS_WARLOCK)
            thisChar.spRegen++;

        // Lich mana/health drain/regen.
        if (character.classType == CharacterClass.CLASS_LICH) {
            boolean lichHasJar = false;
            for (InventoryEntry jar : character.inventory.entries(ItemId.ITEM_QUEST_LICH_JAR_FULL))
                if (jar.get().lichJarCharacterIndex == character.characterIndex())
                    lichHasJar = true;

            if (lichHasJar) {
                thisChar.spRegen++;
            } else {
                character.health = Math.min(character.health,
                        Math.max(character.getMaxHealth() / 2, character.health - 2 * ticks5));
                character.mana = Math.min(character.mana,
                        Math.max(character.getMaxMana() / 2, character.mana - 2 * ticks5));
            }
        }

        character.tickRegeneration(ticks5, thisChar);

        // Zombie mana/health drain.
        if (character.conditions.has(Condition.CONDITION_ZOMBIE)) {
            character.health = Math.min(character.health,
                    Math.max(character.getMaxHealth() / 2, character.health - ticks5));
            character.mana = Math.max(0, character.mana - ticks5);
        }

        // Wake up unconscious chars due to hp regen.
        if (character.health > 0 && character.conditions.has(Condition.CONDITION_UNCONSCIOUS))
            character.conditions.reset(Condition.CONDITION_UNCONSCIOUS);

        // Knock out / kill chars due to hp drain.
        if (character.health <= 0) {
            int enduranceCheck = character.health + character.getBaseEndurance();
            boolean preserved = character.pCharacterBuffs.get(CharacterBuff.CHARACTER_BUFF_PRESERVATION).active();
            Condition targetCondition = enduranceCheck >= 1 || preserved
                    ? Condition.CONDITION_UNCONSCIOUS : Condition.CONDITION_DEAD;
            if (!character.conditions.has(targetCondition))
                character.conditions.set(targetCondition, pParty.getPlayingTime());
        }
    }

    //----- (0044C28F) --------------------------------------------------------
    public static void teleportToNWCDungeon() {
        // return if we are already in the NWC dungeon
        if (engine._currentLoadedMapId == MapId.MAP_STRANGE_TEMPLE)
            return;

        // start tranistion to dungeon
        GUIProgressBar.pGameLoadingUI_ProgressBar.initialize(GUIProgressBar.Type.TYPE_Fullscreen);
        startMapTransition(new MapDestination(pMapTable.getMapInfo("nwc.blv"), MapStartPoint.MAP_START_POINT_PARTY));
        GUIWindow.current_screen_type = ScreenType.SCREEN_GAME;
    }

    /**
     * Starts a change of map, which the game loop then carries out.
     *
     * @param destination                   Where to go, on a map.
     */
    public static void startMapTransition(MapDestination destination) {
        assert destination.map() != MapId.MAP_INVALID;

        pAudioPlayer.stopSounds();

        if (engine._currentLoadedMapId != destination.map())
            SaveLoad.autoSave();

        uGameState = GameState.GAME_STATE_CHANGE_LOCATION;
        engine._pendingTransition = destination;
    }

    public static void playButtonClickSound() {
        pAudioPlayer.playNonResetableSound(SoundId.SOUND_StartMainChoice02);
    }

    //----- (0046BDC0) --------------------------------------------------------
    public static void updateUserInputAndMapSpecificStuff() {
        if (engineFlags.has(EngineFlag.ENGINE_SKIP_NEXT_USER_INPUT)) {
            engineFlags = engineFlags.without(EngineFlag.ENGINE_SKIP_NEXT_USER_INPUT);
            return;
        }

        SpriteObject.updateObjects();

        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
            IndoorLocation.blvUpdateUserInputAndOther();
        } else if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
            OutdoorLocation.odmUpdateUserInputAndOther();
        }

        Processor.checkDecorationEvents();
        Actor.evaluateAoeDamage();
    }

    public static void finalInitialization() {
        initializeTurnBasedAnimations();
    }

    public static void initializeTurnBasedAnimations() {
        uSpriteID_Spell11 = pSpriteFrameTable.fastFindSprite("spell11");

        turnBasedOverlay.loadIcons();
    }

    //----- (0046BDA8) --------------------------------------------------------
    public static int getGravityStrength() {
        return engine.config.gameplay.Gravity.value();
    }

    /**
     * @return                              Game time left until the next 5am.
     */
    public static Duration timeUntilDawn() {
        Time now = pParty.getPlayingTime();
        Duration next5am = now.toDurationSinceSilence().minus(Duration.fromHours(5)).plus(Duration.fromTicks(1))
                .roundedUp(Duration.fromDays(1)).plus(Duration.fromHours(5));
        return Time.fromDurationSinceSilence(next5am).minus(now);
    }

    /**
     * @offset 0x443E31
     *
     * @param blob                          Contents of a map's string file, a sequence of null-terminated strings.
     */
    public static void initLevelStrings(Blob blob) {
        engine._levelStrings.clear();

        byte[] data = blob.toByteArray();
        int offs = 0;
        while (offs < data.length) {
            int end = offs;
            while (end < data.length && data[end] != 0)
                end++;
            String string = new String(data, offs, end - offs, ISO_8859_1);
            engine._levelStrings.add(Transformations.trimRemoveQuotes(string));
            offs = end + 1;
        }
    }

    /**
     * @param index                         Index into the current map's strings.
     * @return                              The string, or an empty one if the map has none at that index.
     */
    public static String levelString(int index) {
        // TODO(captainurist): log an error on an out of range index.
        return index >= 0 && index < engine._levelStrings.size() ? engine._levelStrings.get(index) : "";
    }

    /**
     * Replaces the current map's strings and events.
     *
     * @param mapid                         Map to load them for.
     */
    public static void loadMapEventsAndStrings(MapId mapid) {
        String mapName = pMapTable.pInfos.get(mapid).fileName;
        String mapNameWithoutExt = mapName.substring(0, mapName.lastIndexOf('.'));

        initLevelStrings(engine.resources().eventsData(mapNameWithoutExt + ".str"));

        engine._localEventMap = EvtProgram.load(engine.resources().eventsData(mapNameWithoutExt + ".evt"));
    }
}
