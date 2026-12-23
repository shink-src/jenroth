package org.jenroth.engine.graphics;

import org.jenroth.application.GameConfig;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.EngineFlag;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.LocationInfo;
import org.jenroth.engine.MapDestination;
import org.jenroth.engine.MapEnumFunctions;
import org.jenroth.engine.MapId;
import org.jenroth.engine.MapStartPoint;
import org.jenroth.engine.MapWeatherFlag;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.PartyBuff;
import org.jenroth.engine.PartyFlag;
import org.jenroth.engine.PartyPlacement;
import org.jenroth.engine.Pid;
import org.jenroth.engine.SaveLoad;
import org.jenroth.engine.SpawnPoint;
import org.jenroth.engine.SpellFxRenderer;
import org.jenroth.engine.data.DecorationData;
import org.jenroth.engine.data.DecorationDataFlag;
import org.jenroth.engine.data.DecorationId;
import org.jenroth.engine.data.MapData;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundPlaybackMode;
import org.jenroth.engine.evt.EvtContext;
import org.jenroth.engine.evt.Processor;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.ActorAnimation;
import org.jenroth.engine.objects.ActorAttribute;
import org.jenroth.engine.objects.ActorBuff;
import org.jenroth.engine.objects.ItemEnchantment;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.LevelDecorationFlag;
import org.jenroth.engine.objects.MonsterHostility;
import org.jenroth.engine.objects.MonsterSupertype;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.objects.SpriteAttribute;
import org.jenroth.engine.objects.SpriteId;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.resources.LOD;
import org.jenroth.engine.snapshots.CompositeSnapshots;
import org.jenroth.engine.snapshots.OutdoorDeltaMm7;
import org.jenroth.engine.snapshots.OutdoorLocationMm7;
import org.jenroth.engine.spells.SpellBuff;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.gui.ui.GUIWindowTravel;
import org.jenroth.library.binary.BinaryReadable;
import org.jenroth.library.binary.BlobSerialization;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.lodformats.LodFormats;
import org.jenroth.media.audio.AudioPlayer;
import org.jenroth.utility.Flags;
import org.jenroth.utility.OeException;
import org.jenroth.utility.math.TrigTableLookup;
import org.jenroth.utility.memory.Blob;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.getGravityStrength;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.EngineGlobals.engineFlags;
import static org.jenroth.engine.MapId.*;
import static org.jenroth.engine.MapStartPoint.*;
import static org.jenroth.engine.Mm7Data._4E94D0_light_type;
import static org.jenroth.engine.Mm7Data._4E94D3_light_type;
import static org.jenroth.engine.Mm7Data.debug_turn_based_monster_movespeed_mul;
import static org.jenroth.engine.Mm7Data.fBackwardWalkSpeedMultiplier;
import static org.jenroth.engine.Mm7Data.fTurnSpeedMultiplier;
import static org.jenroth.engine.Mm7Data.fWalkSpeedMultiplier;
import static org.jenroth.engine.Mm7Data.maxPartyAxisDistance;
import static org.jenroth.engine.Mm7Data.uDefaultTravelTime_ByFoot;
import static org.jenroth.engine.Mm7Data.uSpriteID_Spell11;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Party.pPartyActionQueue;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.data.TileEnumFunctions.foodRequiredForTileset;
import static org.jenroth.engine.data.TileEnumFunctions.walkSoundForTileset;
import static org.jenroth.engine.evt.EvtSource.EVT_SOURCE_MAP;
import static org.jenroth.engine.graphics.BspRenderer.pBspRenderer;
import static org.jenroth.engine.graphics.Camera3D.pCamera3D;
import static org.jenroth.engine.graphics.Collisions.processActorCollisionsODM;
import static org.jenroth.engine.graphics.Collisions.processPartyCollisionsODM;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_PRESSURE_PLATE;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_XY_PLANE;
import static org.jenroth.engine.graphics.Lighting.pMobileLightsStack;
import static org.jenroth.engine.graphics.Lighting.pStationaryLightsStack;
import static org.jenroth.engine.graphics.LocationFunctions.getAlertStatus;
import static org.jenroth.engine.graphics.LocationFunctions.floorChecksEps;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.ParticleEngine.trail_particle_generator;
import static org.jenroth.engine.graphics.SpriteEnumFunctions.billboardFlagsForSprite;
import static org.jenroth.engine.graphics.SpriteFrameTable.pSpriteFrameTable;
import static org.jenroth.engine.graphics.Viewport.viewparams;
import static org.jenroth.engine.graphics.Vis.isCylinderInFrustum;
import static org.jenroth.engine.graphics.Weather.pWeather;
import static org.jenroth.engine.graphics.renderer.Renderer.SkyBillboard;
import static org.jenroth.engine.graphics.renderer.Renderer.pBillboardRenderList;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.graphics.renderer.Renderer.uNumBillboardsToDraw;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.LevelDecoration.decorationsWithSound;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.objects.MonsterEnumFunctions.supertypeForMonsterId;
import static org.jenroth.engine.objects.MonsterStats.pMonsterStats;
import static org.jenroth.engine.objects.SpriteObject.pSpriteObjects;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.tables.DecorationTable.pDecorationTable;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.engine.tables.MonsterTable.pMonsterTable;
import static org.jenroth.gui.GUIProgressBar.pGameLoadingUI_ProgressBar;
import static org.jenroth.gui.GUIWindow.pDialogueWindow;
import static org.jenroth.gui.GUIWindow.replace;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.library.logger.Logger.mmError;
import static org.jenroth.library.logger.Logger.mmTrace;
import static org.jenroth.library.logger.Logger.mmWarning;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;
import static org.jenroth.utility.math.TrigTableLookup.TrigLUT;

public class OutdoorLocation {
    public static OutdoorLocation pOutdoor = null;
    public static GraphicsImage rest_ui_sky_frame_current = null;

    // Indexed by the map id, starting from MAP_EMERALD_ISLAND. Directions are north, south, east and west.
    private static final MapId[][] footTravelDestinations = {
            {MAP_INVALID, MAP_INVALID, MAP_INVALID, MAP_INVALID},                 // Emerald Island
            {MAP_TULAREAN_FOREST, MAP_BARROW_DOWNS, MAP_TULAREAN_FOREST, MAP_ERATHIA},
            {MAP_DEYJA, MAP_BRACADA_DESERT, MAP_HARMONDALE, MAP_TATALIA},         // Erathia
            {MAP_AVLEE, MAP_HARMONDALE, MAP_INVALID, MAP_DEYJA},                  // Tularean Forest
            {MAP_TULAREAN_FOREST, MAP_ERATHIA, MAP_TULAREAN_FOREST, MAP_ERATHIA}, // Deyja
            {MAP_ERATHIA, MAP_INVALID, MAP_BARROW_DOWNS, MAP_INVALID},            // Bracada Desert
            {MAP_INVALID, MAP_INVALID, MAP_INVALID, MAP_INVALID},                 // Celeste
            {MAP_INVALID, MAP_INVALID, MAP_INVALID, MAP_INVALID},                 // Pit
            {MAP_INVALID, MAP_INVALID, MAP_INVALID, MAP_INVALID},                 // Evenmorn Island
            {MAP_INVALID, MAP_INVALID, MAP_INVALID, MAP_INVALID},                 // Mount Nighon
            {MAP_HARMONDALE, MAP_BRACADA_DESERT, MAP_HARMONDALE, MAP_BRACADA_DESERT}, // Barrow Downs
            {MAP_INVALID, MAP_INVALID, MAP_INVALID, MAP_INVALID},                 // Land of the Giants
            {MAP_INVALID, MAP_INVALID, MAP_ERATHIA, MAP_INVALID},                 // Tatalia
            {MAP_INVALID, MAP_TULAREAN_FOREST, MAP_TULAREAN_FOREST, MAP_INVALID}, // Avlee
            {MAP_INVALID, MAP_INVALID, MAP_INVALID, MAP_INVALID}};                // Shoals

    private static final int[][] footTravelTimes = {
            {0, 0, 0, 0}, {5, 5, 7, 5}, {5, 5, 5, 5}, {5, 5, 0, 5}, {7, 5, 5, 4}, {5, 0, 5, 0}, {0, 0, 0, 0},
            {0, 0, 0, 0}, {0, 0, 0, 0}, {0, 0, 0, 0}, {5, 7, 7, 5}, {0, 0, 0, 0}, {0, 0, 5, 0}, {0, 7, 5, 0},
            {0, 0, 0, 0}};

    private static final MapStartPoint[][] footTravelArrivalPoints = {
            {MAP_START_POINT_PARTY, MAP_START_POINT_PARTY, MAP_START_POINT_PARTY, MAP_START_POINT_PARTY},
            {MAP_START_POINT_SOUTH, MAP_START_POINT_NORTH, MAP_START_POINT_SOUTH, MAP_START_POINT_EAST},
            {MAP_START_POINT_SOUTH, MAP_START_POINT_NORTH, MAP_START_POINT_WEST, MAP_START_POINT_EAST},
            {MAP_START_POINT_EAST, MAP_START_POINT_NORTH, MAP_START_POINT_PARTY, MAP_START_POINT_EAST},
            {MAP_START_POINT_WEST, MAP_START_POINT_NORTH, MAP_START_POINT_WEST, MAP_START_POINT_NORTH},
            {MAP_START_POINT_SOUTH, MAP_START_POINT_PARTY, MAP_START_POINT_WEST, MAP_START_POINT_PARTY},
            {MAP_START_POINT_PARTY, MAP_START_POINT_PARTY, MAP_START_POINT_PARTY, MAP_START_POINT_PARTY},
            {MAP_START_POINT_PARTY, MAP_START_POINT_PARTY, MAP_START_POINT_PARTY, MAP_START_POINT_PARTY},
            {MAP_START_POINT_PARTY, MAP_START_POINT_PARTY, MAP_START_POINT_PARTY, MAP_START_POINT_PARTY},
            {MAP_START_POINT_PARTY, MAP_START_POINT_PARTY, MAP_START_POINT_PARTY, MAP_START_POINT_PARTY},
            {MAP_START_POINT_SOUTH, MAP_START_POINT_EAST, MAP_START_POINT_SOUTH, MAP_START_POINT_EAST},
            {MAP_START_POINT_PARTY, MAP_START_POINT_PARTY, MAP_START_POINT_PARTY, MAP_START_POINT_PARTY},
            {MAP_START_POINT_PARTY, MAP_START_POINT_PARTY, MAP_START_POINT_WEST, MAP_START_POINT_PARTY},
            {MAP_START_POINT_PARTY, MAP_START_POINT_NORTH, MAP_START_POINT_NORTH, MAP_START_POINT_PARTY},
            {MAP_START_POINT_PARTY, MAP_START_POINT_PARTY, MAP_START_POINT_PARTY, MAP_START_POINT_PARTY}};

    private record FogProbability(int small, int average, int dense) {}

    private static final FogProbability[] fog_probability_table = {
            new FogProbability(20, 10, 5), new FogProbability(20, 10, 5), new FogProbability(20, 10, 5),
            new FogProbability(20, 10, 5), new FogProbability(20, 10, 5), new FogProbability(10, 5, 0),
            new FogProbability(0, 0, 0), new FogProbability(0, 0, 0), new FogProbability(20, 30, 50),
            new FogProbability(30, 20, 10), new FogProbability(10, 5, 0), new FogProbability(20, 10, 5),
            new FogProbability(20, 10, 5), new FogProbability(20, 10, 5), new FogProbability(0, 100, 0)};

    // For future sky textures?
    private static final int[] skyTexturesIds1 = {3, 3, 3, 3, 3, 3, 3, 3, 3};
    private static final int[] skyTexturesIds2 = {3, 3, 3, 3, 3, 3, 3};

    // In MM7 data some sprites like a "cauldron" do not emit light. In MM8 pedestals and campfires have large radius
    // and bright color.
    private static final Set<DecorationId> lightEmittingDecorations = EnumSet.of(
            DecorationId.DECORATION_CAMPFIRE_5, DecorationId.DECORATION_CAULDRON_6, DecorationId.DECORATION_BARREL_27,
            DecorationId.DECORATION_BURNED_OUT_FIRE_222, DecorationId.DECORATION_FIRE_184,
            DecorationId.DECORATION_MUSHROOM_187, DecorationId.DECORATION_MUSHROOM_190,
            DecorationId.DECORATION_BEACON_FIRE_206, DecorationId.DECORATION_BEACON_FIRE_207,
            DecorationId.DECORATION_BEACON_FIRE_208, DecorationId.DECORATION_BEACON_FIRE_209,
            DecorationId.DECORATION_MAGIC_PEDASTAL_210, DecorationId.DECORATION_MAGIC_PEDASTAL_211,
            DecorationId.DECORATION_MAGIC_PEDASTAL_212, DecorationId.DECORATION_MAGIC_PEDASTAL_213,
            DecorationId.DECORATION_MAGIC_PEDASTAL_214, DecorationId.DECORATION_MAGIC_PEDASTAL_215,
            DecorationId.DECORATION_MAGIC_PEDASTAL_216, DecorationId.DECORATION_MAGIC_PEDASTAL_217,
            DecorationId.DECORATION_MAGIC_PEDASTAL_218, DecorationId.DECORATION_MAGIC_PEDASTAL_219,
            DecorationId.DECORATION_MAGIC_PEDASTAL_220, DecorationId.DECORATION_MAGIC_PEDASTAL_221);

    /**
     * @param z                             Floor height.
     * @param onWater                       Whether that floor is water.
     * @param faceId                        Id of the model face that's the floor, or {@code -1} for terrain.
     */
    public record ODMFloorLevel(float z, boolean onWater, int faceId) {}

    /**
     * @param height                        Ceiling height, or {@code 10000} if there is no ceiling.
     * @param faceId                        Id of the model face that's the ceiling, or {@code 0} if there is none.
     */
    public record CeilingHeight(int height, int faceId) {}

    /**
     * @param initialized                   Whether a location was loaded.
     * @param respawned                     Whether the loaded location was respawned.
     */
    public record InitializeResult(boolean initialized, boolean respawned) {}

    public String sky_texture_filename = "";
    public OutdoorTerrain pTerrain = new OutdoorTerrain();

    public List<Vec3f> vertices = new ArrayList<>();
    public List<BLVFace> faces = new ArrayList<>();

    public List<BSPModel> pBModels = new ArrayList<>();
    public List<Pid> pFaceIDLIST = new ArrayList<>();
    public final int[] pOMAP = new int[128 * 128];
    public GraphicsImage sky_texture; // signed int sSky_TextureID;
    public List<SpawnPoint> pSpawnPoints = new ArrayList<>();
    public LocationInfo ddm = new LocationInfo();
    public Time lastVisitTime = new Time();
    public MapWeather weather = new MapWeather();
    // 968: the inner array is 11 bytes long, because every bit is used for a separate cell, so in the end
    // it's 11 * 8 bits = 88 values.
    public final byte[][] uFullyRevealedCellOnMap = new byte[88][11];
    public final byte[][] uPartiallyRevealedCellOnMap = new byte[88][11]; // [968]
    public int max_terrain_dimming_level = 0;
    public Vec3f vSunlight = new Vec3f();
    public float fFogDensity = 0;
    public int uLastSunlightUpdateMinute = 0;

    public DecalBuilder decal_builder;
    public SpellFxRenderer spell_fx_renderer;

    public OutdoorLocation() {}

    public OutdoorLocation(GameConfig config) {
        config.graphics.SeasonsChange.addListener(this, seasonsChange -> {
            pTerrain.changeSeason(seasonsChange ? pParty.uCurrentMonth : 6);
            render.releaseTerrain();
        });
    }

    // int New_SKY_NIGHT_ID;

    //----- (0047A59E) --------------------------------------------------------
    public void execDraw() {
        if (pParty.uCurrentMinute != pOutdoor.uLastSunlightUpdateMinute)
            pOutdoor.updateSunlightVectors();

        pOutdoor.updateFog();

        SkyBillboard.calcSkyFrustumVec(1, 0, 0, 0, 1, 0); // sky box frustum
        render.drawOutdoorSky();
        render.drawOutdoorTerrain();
        render.drawOutdoorBuildings();

        // TODO(pskelton): consider order of drawing / lighting
        pMobileLightsStack.uNumLightsActive = 0;
        pStationaryLightsStack.uNumLightsActive = 0;
        engine.stackPartyTorchLight();

        updateDiscoveredArea(OutdoorTerrain.worldToGrid(pParty.pos));

        uNumBillboardsToDraw = 0;

        prepareActorsDrawList();

        prepareDecorationsRenderListOdm();

        drawSpriteObjects();
        render.transformBillboards();

        // temp hack to show snow every third day in winter
        switch (pParty.uCurrentMonth) {
            case 11, 0, 1 -> pWeather.bRenderSnow = (pParty.uCurrentDayOfMonth % 3) == 0;
            default -> pWeather.bRenderSnow = false;
        }
    }

    // TODO: move to actors?
    //  combined with IndoorLocation::PrepareActorRenderList_BLV() (0043FDED) ----
    //----- (0047B42C) --------------------------------------------------------
    public void prepareActorsDrawList() {
        for (int i = 0; i < pActors.size(); ++i) {
            Actor actor = pActors.get(i);
            actor.attributes = actor.attributes.without(ActorAttribute.ACTOR_VISIBLE);
            if (actor.aiState == AIState.Removed || actor.aiState == AIState.Disabled)
                continue;

            if (uNumBillboardsToDraw >= pBillboardRenderList.length) {
                mmWarning("Billboards Full");
                return;
            }

            // view culling
            if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
                boolean onlist = false;
                for (int j = 0; j < pBspRenderer.uNumVisibleNotEmptySectors; j++) {
                    if (pBspRenderer.pVisibleSectorIDs_toDrawDecorsActorsEtcFrom[j] == actor.sectorId) {
                        onlist = true;
                        break;
                    }
                }
                if (!onlist)
                    continue;
            } else if (!isCylinderInFrustum(actor.pos, actor.radius)) {
                continue;
            }

            int Angle_To_Cam = TrigLUT.atan2((int) (actor.pos.x() - pCamera3D.vCameraPos.x()),
                    (int) (actor.pos.y() - pCamera3D.vCameraPos.y()));

            int Sprite_Octant = ((TrigTableLookup.uIntegerPi + (TrigTableLookup.uIntegerPi >> 3) +
                    actor.yawAngle - Angle_To_Cam) >> 8) & 7;

            Duration Cur_Action_Time = actor.currentActionTime;
            if (actor.currentActionAnimation == ActorAnimation.ANIM_Walking) {
                Cur_Action_Time = Duration.fromTicks(i * 32L)
                        .plus(pParty.bTurnBasedModeOn ? animTimer.time() : gameTimer.time());
            }

            boolean isStoned = actor.buffs.get(ActorBuff.ACTOR_BUFF_STONED).active();
            if (isStoned || actor.buffs.get(ActorBuff.ACTOR_BUFF_PARALYZED).active())
                Cur_Action_Time = new Duration();

            float z = actor.pos.z();
            boolean v49 = false;
            if (actor.aiState == AIState.Materializing) {
                Pid summoner = actor.summonerId;
                if (summoner.type() != ObjectType.OBJECT_Actor ||
                        pActors.get(summoner.id()).monsterInfo.specialAbilityDamageDiceSides != 1) {
                    z += (float) Math.floor(actor.height * 0.5f + 0.5f);
                } else {
                    v49 = true;
                    spell_fx_renderer.fn4a7f74((int) actor.pos.x(), (int) actor.pos.y(), (int) z);
                    float v4 = (float) ((1.0 - (double) actor.currentActionTime.ticks() /
                            (double) actor.currentActionLength.ticks()) * (double) (2 * actor.height));
                    z -= (float) Math.floor(v4 + 0.5f);
                    if (z > actor.pos.z())
                        z = actor.pos.z();
                }
            }
            Vec3f posMod = new Vec3f(actor.pos.x(), actor.pos.y(), z);

            SpriteFrame frame;
            if (actor.aiState == AIState.Materializing && !v49) {
                frame = pSpriteFrameTable.getFrame(uSpriteID_Spell11, Cur_Action_Time);
            } else if (actor.aiState == AIState.Rising) {
                frame = pSpriteFrameTable.getFrameReversed(actor.spriteIds.get(actor.currentActionAnimation),
                        Cur_Action_Time);
            } else {
                frame = pSpriteFrameTable.getFrame(actor.spriteIds.get(actor.currentActionAnimation),
                        Cur_Action_Time);
            }

            // no sprite frame to draw
            if (frame.spriteName.equals("null"))
                continue;

            if (frame.glowRadius != 0) {
                pMobileLightsStack.addLight(posMod, actor.sectorId, frame.glowRadius, colorTable.White,
                        (byte) _4E94D3_light_type);
            }

            Flags<BillboardFlag> flags = billboardFlagsForSprite(frame.flags, Sprite_Octant);
            if (isStoned)
                flags = flags.with(BillboardFlag.BILLBOARD_STONED);

            float scaleY = frame.scale;
            SpellBuff shrink = actor.buffs.get(ActorBuff.ACTOR_BUFF_SHRINK);
            if (shrink.active() && shrink.power > 0) {
                scaleY /= shrink.power;
            } else if (actor.massDistortionTime.isNonZero()) {
                scaleY *= spell_fx_renderer.getMassDistortionValue(actor);
            }

            if (render.addBillboardIfVisible(frame.sprites[Sprite_Octant], frame.paletteId, posMod,
                    new Vec2f(frame.scale, scaleY), flags, new Pid(ObjectType.OBJECT_Actor, i), actor.sectorId)) {
                actor.attributes = actor.attributes.with(ActorAttribute.ACTOR_VISIBLE);
                pBillboardRenderList[uNumBillboardsToDraw - 1].sTintColor =
                        pMonsterTable.monsters.get(actor.monsterInfo.id).tintColor;
            }
        }
    }

    public void prepareDecorationsRenderListOdm() {
        for (int i = 0; i < pLevelDecorations.size(); ++i) {
            LevelDecoration decoration = pLevelDecorations.get(i);

            if (uNumBillboardsToDraw >= pBillboardRenderList.length) {
                mmWarning("Billboards Full");
                return;
            }

            // view cull
            if (!isCylinderInFrustum(decoration.vPosition, 512.0f))
                continue;

            if ((decoration.uFlags.has(LevelDecorationFlag.LEVEL_DECORATION_OBELISK_CHEST) &&
                    !decoration.isObeliskChestActive()) ||
                    decoration.uFlags.has(LevelDecorationFlag.LEVEL_DECORATION_INVISIBLE))
                continue;

            DecorationData decor_desc = pDecorationTable.decoration(decoration.uDecorationDescID);
            if (decor_desc.uFlags.has(DecorationDataFlag.DECORATION_DATA_EMITS_FIRE)) {
                spell_fx_renderer.addFireParticle(decoration.vPosition);
                continue;
            }

            if (decor_desc.uFlags.has(DecorationDataFlag.DECORATION_DATA_MARKER) ||
                    decor_desc.uFlags.has(DecorationDataFlag.DECORATION_DATA_DONT_DRAW))
                continue;

            Duration v6 = animTimer.time().plus(
                    Duration.fromTicks(Math.abs((long) (decoration.vPosition.x() + decoration.vPosition.y()))));
            SpriteFrame frame = pSpriteFrameTable.getFrame(decor_desc.uSpriteID, v6);

            if (engine.config.graphics.SeasonsChange.value())
                frame = SpriteFrameTable.levelDecorationChangeSeason(decor_desc, v6, pParty.uCurrentMonth);

            if (frame == null || frame.textureName.equals("null") || frame.sprites[0] == null)
                continue;

            int v10 = TrigLUT.atan2((int) (decoration.vPosition.x() - pCamera3D.vCameraPos.x()),
                    (int) (decoration.vPosition.y() - pCamera3D.vCameraPos.y()));
            int v13 = ((TrigTableLookup.uIntegerPi + (TrigTableLookup.uIntegerPi >> 3) + decoration._yawAngle -
                    v10) >> 8) & 7;

            if (engine.config.graphics.AddMoreLights.value() &&
                    lightEmittingDecorations.contains(decoration.uDecorationDescID))
                frame.glowRadius = engine.config.graphics.DefaultLightRadius.value();

            Color defaultLightColor = engine.config.graphics.DefaultLightColor.value();
            if (frame.glowRadius != 0) {
                Color color = defaultLightColor;
                if (render.config.graphics.ColoredLights.value()) {
                    color = decor_desc.uColoredLight;
                    // If value in the file was never specified, take default.
                    if (color.equals(new Color(0, 0, 0)))
                        color = defaultLightColor;
                }
                pStationaryLightsStack.addLight(
                        decoration.vPosition.plus(new Vec3f(0, 0, decor_desc.uDecorationHeight / 2)), 0,
                        (short) frame.glowRadius, color, (byte) _4E94D0_light_type);
            }

            render.addBillboardIfVisible(frame.sprites[v13], frame.paletteId, decoration.vPosition,
                    new Vec2f(frame.scale, frame.scale), Flags.none(), new Pid(ObjectType.OBJECT_Decoration, i));
        }
    }

    public void drawSpriteObjects() {
        for (int i = 0; i < pSpriteObjects.size(); ++i) {
            SpriteObject object = pSpriteObjects.get(i);

            if (uNumBillboardsToDraw >= pBillboardRenderList.length) {
                mmWarning("Billboards Full");
                break;
            }

            // exit if sprite doesnt exist or cant be drawn
            if (object.uObjectDescID == 0)
                continue; // item probably pciked up

            if (!object.hasSprite())
                continue;

            // view culling
            if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
                boolean onlist = false;
                for (int j = 0; j < pBspRenderer.uNumVisibleNotEmptySectors; j++) {
                    if (pBspRenderer.pVisibleSectorIDs_toDrawDecorsActorsEtcFrom[j] == object.uSectorID) {
                        onlist = true;
                        break;
                    }
                }
                if (!onlist)
                    continue;
            } else if (!isCylinderInFrustum(object.vPosition, 512.0f)) {
                continue;
            }

            // render as sprite
            int spriteId = object.spriteId.value();
            if (!spell_fx_renderer.renderAsSprite(object) &&
                    !((spriteId < SpriteId.SPRITE_SPELL_FIRE_TORCH_LIGHT.value() || spriteId >= 10000) &&
                            (spriteId < SpriteId.SPRITE_PROJECTILE_AIR_BOLT.value() ||
                                    spriteId >= SpriteId.SPRITE_OBJECT_EXPLODE.value()) &&
                            (spriteId < SpriteId.SPRITE_TRAP_FIRE.value() ||
                                    spriteId > SpriteId.SPRITE_TRAP_BODY.value())))
                continue;

            SpriteFrame frame = object.spriteFrame();
            if (frame.spriteName.equals("null") || frame.textureName.equals("null")) {
                mmTrace("Trying to draw sprite with null frame");
                continue;
            }

            // sprite angle to camera
            int angle = TrigLUT.atan2((int) (object.vPosition.x() - pCamera3D.vCameraPos.x()),
                    (int) (object.vPosition.y() - pCamera3D.vCameraPos.y()));
            int octant = ((TrigTableLookup.uIntegerPi + (TrigTableLookup.uIntegerPi >> 3) + object.uFacing -
                    angle) >> 8) & 7;

            GraphicsImage texture = frame.sprites[octant];
            if (texture == null) {
                mmTrace("Trying to draw sprite with missing octant texture");
                continue;
            }

            // centre sprite
            float z = object.vPosition.z();
            if (frame.flags.has(SpriteFrameFlag.SPRITE_FRAME_CENTER))
                z -= (frame.scale * texture.height()) / 2;
            Vec3f posMod = new Vec3f(object.vPosition.x(), object.vPosition.y(), z);

            // set sprite lighting
            Flags<BillboardFlag> setflags = billboardFlagsForSprite(frame.flags, octant);

            int lightradius = frame.glowRadius * object.field_22_glow_radius_multiplier;
            Color color = object.getParticleTrailColor();
            color = new Color(color.r() == 0 ? 0xFF : color.r(), color.g() == 0 ? 0xFF : color.g(),
                    color.b() == 0 ? 0xFF : color.b(), color.a());
            if (lightradius != 0) {
                pMobileLightsStack.addLight(object.vPosition, object.uSectorID, lightradius, color,
                        (byte) _4E94D3_light_type);
            }

            if (render.addBillboardIfVisible(texture, frame.paletteId, posMod, new Vec2f(frame.scale, frame.scale),
                    setflags, new Pid(ObjectType.OBJECT_Sprite, i), object.uSectorID))
                object.uAttributes = object.uAttributes.with(SpriteAttribute.SPRITE_VISIBLE);
        }
    }

    //----- (0047CDE2) --------------------------------------------------------
    public void createDebugLocation() {
        pTerrain.createDebugTerrain();
        // Drop model views before clearing their backing storage.
        pBModels.clear();
        vertices.clear();
        faces.clear();
        pSpawnPoints.clear();

        Arrays.fill(pOMAP, 0);
        pFaceIDLIST.clear();
        sky_texture_filename = "plansky1";
        sky_texture = assets.getBitmap(sky_texture_filename);
    }

    //----- (0047CF9C) --------------------------------------------------------
    public void release() {
        sky_texture_filename = "sky043";

        pBModels.clear();
        vertices.clear();
        faces.clear();
        pSpawnPoints.clear();
        pFaceIDLIST.clear();

        // free shader data for outdoor location
        render.releaseTerrain();

        assets.evict(viewparams.location_minimap);
        viewparams.location_minimap = null;
        sky_texture = null;
    }

    /**
     * @return                              Whether the location was respawned.
     */
    public boolean load(String filename, int days_played, int respawn_interval_days) {
        String minimap_filename = filename.substring(0, filename.length() - 4);
        viewparams.location_minimap = assets.getIcon(minimap_filename);

        String odm_filename = filename.substring(0, filename.length() - 4) + ".odm";
        OutdoorLocationMm7 location = loadGeometry(odm_filename);

        String ddm_filename = filename.substring(0, filename.length() - 4) + ".ddm";
        DeltaRespawn respawn = loadDelta(location, ddm_filename, days_played, respawn_interval_days);

        if (respawn.respawnTimed() || respawn.respawnInitial())
            ddm.lastRespawnDay = days_played;
        if (respawn.respawnTimed())
            ddm.respawnCount++;

        if (pWeather.bRenderSnow) { // Ritor1: it's include for snow
            weather.skyTextureName = "sky19";
        } else if (!lastVisitTime.equals(new Time())) {
            if (lastVisitTime.toDays() % 28 != pParty.uCurrentDayOfMonth) {
                int sky_to_use;
                if (vrng.random(100) >= 20) {
                    sky_to_use = skyTexturesIds1[vrng.random(9)];
                } else {
                    sky_to_use = skyTexturesIds2[vrng.random(7)];
                }
                weather.skyTextureName = "plansky" + sky_to_use;
            }
        } else {
            weather.skyTextureName = "plansky3";
        }

        sky_texture = assets.getBitmap(weather.skyTextureName);

        if (engine.config.graphics.SeasonsChange.value())
            pOutdoor.pTerrain.changeSeason(pParty.uCurrentMonth);

        return respawn.respawnTimed() || respawn.respawnInitial();
    }

    private OutdoorLocationMm7 loadGeometry(String odm_filename) {
        OutdoorLocationMm7 location = BlobSerialization.deserialize(
                LodFormats.decodeMaybeCompressed(LOD.pGames_LOD.read(odm_filename)), OutdoorLocationMm7::read);
        CompositeSnapshots.reconstruct(location, this);
        return location;
    }

    record DeltaRespawn(boolean respawnInitial, boolean respawnTimed) {}

    // Applies the saved delta of the level, or the one from games.lod if the level is to be respawned.
    DeltaRespawn loadDelta(OutdoorLocationMm7 location, String ddm_filename, int days_played,
            int respawn_interval_days) {
        boolean respawnInitial = false; // Perform initial location respawn?
        boolean respawnTimed = false; // Perform timed location respawn?
        BinaryReadable<OutdoorDeltaMm7> deltaType = reader -> OutdoorDeltaMm7.read(reader, location);
        OutdoorDeltaMm7 delta = new OutdoorDeltaMm7();
        Blob blob = LodFormats.decodeMaybeCompressed(
                Objects.requireNonNull(SaveLoad.pMapDeltas.get(ddm_filename), ddm_filename));
        if (!blob.isEmpty()) {
            try {
                delta = BlobSerialization.deserialize(blob, deltaType);

                int totalFaces = 0;
                for (BSPModel model : pBModels)
                    totalFaces += model.faces.length;

                // Level was changed externally and we have a save there? Don't crash, just respawn.
                if (delta.header.totalFacesCount != 0 && delta.header.bmodelCount != 0 &&
                        delta.header.decorationCount != 0 &&
                        (delta.header.totalFacesCount != totalFaces || delta.header.bmodelCount != pBModels.size() ||
                                delta.header.decorationCount != pLevelDecorations.size()))
                    respawnInitial = true;

                // Entering the level for the 1st time?
                if (delta.header.info.lastRespawnDay == 0)
                    respawnInitial = true;

                if (engineFlags.has(EngineFlag.ENGINE_LOADING_SAVEGAME))
                    respawn_interval_days = 0x1BAF800;

                if (!respawnInitial && days_played - delta.header.info.lastRespawnDay >= respawn_interval_days)
                    respawnTimed = true;
            } catch (OeException e) {
                mmError("Failed to load '{}', respawning location: {}", ddm_filename, e.getMessage());
                respawnInitial = true;
            }
        }

        assert !(respawnInitial && respawnTimed);

        if (respawnInitial) {
            delta = BlobSerialization.deserialize(
                    LodFormats.decodeMaybeCompressed(LOD.pGames_LOD.read(ddm_filename)), deltaType);
        } else if (respawnTimed) {
            OutdoorDeltaMm7 saved = delta;
            delta = BlobSerialization.deserialize(
                    LodFormats.decodeMaybeCompressed(LOD.pGames_LOD.read(ddm_filename)), deltaType);
            delta.header = saved.header;
            delta.fullyRevealedCells = saved.fullyRevealedCells;
            delta.partiallyRevealedCells = saved.partiallyRevealedCells;
        }

        CompositeSnapshots.reconstruct(delta, this, engine._persistentVariables);
        return new DeltaRespawn(respawnInitial, respawnTimed);
    }

    //----- (0047EF60) --------------------------------------------------------
    public int updateDiscoveredArea(Vec2i gridPos) {
        for (int i = -10; i < 10; i++) {
            int currYpos = gridPos.y() + i - 20;
            for (int j = -10; j < 10; j++) {
                int currXpos = gridPos.x() + j - 20;
                int distanceSquared = i * i + j * j;
                if (distanceSquared <= 100 && currYpos >= 0 && currYpos <= 87 && currXpos >= 0 && currXpos <= 87) {
                    int v13 = 1 << (7 - currXpos % 8);
                    uPartiallyRevealedCellOnMap[currYpos][currXpos / 8] =
                            (byte) (uPartiallyRevealedCellOnMap[currYpos][currXpos / 8] | v13);
                    if (distanceSquared <= 49)
                        uFullyRevealedCellOnMap[currYpos][currXpos / 8] =
                                (byte) (uFullyRevealedCellOnMap[currYpos][currXpos / 8] | v13);
                }
            }
        }
        return 1;
    }

    //----- (0047F04C) --------------------------------------------------------
    public boolean isMapCellFullyRevealed(int x_pos, int y_pos) {
        if (x_pos < 0 || x_pos >= 88 || y_pos < 0 || y_pos >= 88) {
            return false;
        } else {
            return (uFullyRevealedCellOnMap[y_pos][x_pos / 8] & (1 << (7 - (x_pos) % 8))) != 0;
        }
    }

    //----- (0047F097) --------------------------------------------------------
    public boolean isMapCellPartiallyRevealed(int x_pos, int y_pos) {
        if (x_pos < 0 || x_pos >= 88 || y_pos < 0 || y_pos >= 88) {
            return false;
        } else {
            return (uPartiallyRevealedCellOnMap[y_pos][x_pos / 8] & (1 << (7 - (x_pos) % 8))) != 0;
        }
    }

    //----- (0047F138) --------------------------------------------------------
    public boolean prepareDecorations() {
        int v1 = 0;

        decorationsWithSound.clear();
        for (int i = 0; i < pLevelDecorations.size(); ++i) {
            LevelDecoration decor = pLevelDecorations.get(i);

            DecorationData decoration = pDecorationTable.decoration(decor.uDecorationDescID);

            if (!decoration.uSoundID.equals(SoundId.SOUND_Invalid))
                decorationsWithSound.add(i);

            if (engine._currentLoadedMapId == MAP_EVENMORN_ISLAND && decor.uCog == 20)
                decor.uFlags = decor.uFlags.with(LevelDecorationFlag.LEVEL_DECORATION_OBELISK_CHEST);
            if (decor.uEventID == 0) {
                if (decor.isInteractive()) {
                    if (v1 < 124) {
                        decor.eventVarId = (short) v1;
                        if (engine._persistentVariables.decorVars[v1++] == 0)
                            decor.uFlags = decor.uFlags.with(LevelDecorationFlag.LEVEL_DECORATION_INVISIBLE);
                    }
                }
            }
        }

        pGameLoadingUI_ProgressBar.progress();
        return true;
    }

    //----- (0047F2D3) --------------------------------------------------------
    public boolean initalizeActors(MapId a1) {
        boolean alert_status = false;
        for (Actor actor : pActors) {
            if (!actor.attributes.has(ActorAttribute.ACTOR_UNKNOW7)) {
                if (!alert_status) {
                    resetActor(actor);
                } else {
                    disableActor(actor);
                }
            } else if (a1 == MAP_INVALID) {
                disableActor(actor);
            } else if (alert_status) {
                resetActor(actor);
            } else {
                disableActor(actor);
                alert_status = getAlertStatus();
            }
        }

        pGameLoadingUI_ProgressBar.progress();
        return true;
    }

    private static void resetActor(Actor actor) {
        actor.currentActionTime = new Duration();
        actor.currentActionLength = new Duration();
        if (actor.attributes.has(ActorAttribute.ACTOR_UNKNOW11))
            actor.aiState = AIState.Disabled;
        if (actor.aiState != AIState.Removed && actor.aiState != AIState.Disabled &&
                (actor.hp == 0 || actor.monsterInfo.hp == 0))
            actor.aiState = AIState.Dead;
        actor.velocity = new Vec3f();
        actor.updateAnimation();
        actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_FRIENDLY;
        actor.prepareSprites(0);
    }

    private static void disableActor(Actor actor) {
        actor.aiState = AIState.Disabled;
        actor.attributes = actor.attributes.with(ActorAttribute.ACTOR_UNKNOW11);
    }

    //----- (00488E23) --------------------------------------------------------
    public double getFogDensityByTime() {
        if (pParty.uCurrentHour < 5) { // Night.
            pWeather.bNight = true;
            return 60.0 * 0.016666668;
        } else if (pParty.uCurrentHour < 6) { // Dawn.
            pWeather.bNight = false;
            return (60.0 - (double) (60 * pParty.uCurrentHour + pParty.uCurrentMinute - 300)) * 0.016666668;
        } else if (pParty.uCurrentHour < 20) { // Day.
            pWeather.bNight = false;
            return 0.0;
        } else if (pParty.uCurrentHour < 21) { // Dusk.
            pWeather.bNight = false;
            return ((double) (pParty.uCurrentHour - 20) * 60.0 + (double) pParty.uCurrentMinute) * 0.016666668;
        } else { // Night.
            pWeather.bNight = true;
            return 60.0 * 0.016666668;
        }
    }

    //----- (00488F5C) --------------------------------------------------------
    public InitializeResult initialize(String filename, int days_played, int respawn_interval_days) {
        decal_builder.reset(false);
        engine.particle_engine.resetParticles();

        if (!filename.isEmpty()) {
            release();

            boolean respawned = load(filename, days_played, respawn_interval_days);

            if (MapEnumFunctions.isMapUnderwater(engine._currentLoadedMapId))
                setUnderwaterFog();

            return new InitializeResult(true, respawned);
        }

        return new InitializeResult(false, false);
    }

    // bool Release2();

    /**
     * @param partyX                        Party x position, out of bounds when foot travel is possible.
     * @param partyY                        Party y position.
     * @return                              Neighbouring map the party walks into, and the start point it arrives at.
     *                                      Map is {@code MAP_INVALID} when there is nowhere to go.
     * @offset 0x48902E
     */
    // TODO(captainurist): also sets uDefaultTravelTime_ByFoot and clears party flags as a side effect, and the travel
    //                     dialog calls it every frame just to draw the map name. Split the lookup from the commit.
    public MapDestination getTravelDestination(int partyX, int partyY) {
        int direction;
        MapId currentMap = engine._currentLoadedMapId;

        if (!MapEnumFunctions.isMapOutdoor(currentMap))
            return new MapDestination();

        // Check which side of the map
        if (partyX < -maxPartyAxisDistance) {
            direction = 3; // west
        } else if (partyX > maxPartyAxisDistance) {
            direction = 2; // east
        } else if (partyY < -maxPartyAxisDistance) {
            direction = 1; // south
        } else if (partyY > maxPartyAxisDistance) {
            direction = 0; // north
        } else {
            return new MapDestination();
        }

        if (currentMap == MAP_AVLEE && direction == 3) { // to Shoals
            boolean wholePartyUnderwaterSuitEquipped = true;
            for (OeCharacter player : pParty.pCharacters) {
                if (!player.hasUnderwaterSuitEquipped()) {
                    wholePartyUnderwaterSuitEquipped = false;
                    break;
                }
            }

            if (wholePartyUnderwaterSuitEquipped) {
                startShoalsTravel();
                return new MapDestination(MAP_SHOALS, MAP_START_POINT_EAST);
            }
        } else if (currentMap == MAP_SHOALS && direction == 2) { // from Shoals
            startShoalsTravel();
            return new MapDestination(MAP_AVLEE, MAP_START_POINT_WEST);
        }

        int mapIndex = currentMap.value() - MAP_EMERALD_ISLAND.value();
        MapId destinationMap = footTravelDestinations[mapIndex][direction];
        if (destinationMap == MAP_INVALID)
            return new MapDestination();

        assert destinationMap.value() <= MAP_SHOALS.value();

        uDefaultTravelTime_ByFoot = footTravelTimes[mapIndex][direction];
        return new MapDestination(destinationMap, footTravelArrivalPoints[mapIndex][direction]);
    }

    private static void startShoalsTravel() {
        uDefaultTravelTime_ByFoot = 1;
        pParty.uFlags = pParty.uFlags.without(PartyFlag.PARTY_FLAG_BURNING)
                .without(PartyFlag.PARTY_FLAG_STANDING_ON_WATER).without(PartyFlag.PARTY_FLAG_WATER_DAMAGE);
    }

    //----- (004892E6) --------------------------------------------------------
    public void updateSunlightVectors() {
        if (pParty.uCurrentHour >= 5 && pParty.uCurrentHour < 21) {
            int minutes = pParty.uCurrentMinute + 60 * (pParty.uCurrentHour - 5);

            vSunlight = new Vec3f((float) Math.cos((minutes * Math.PI) / 960.0), 0,
                    (float) Math.sin((minutes * Math.PI) / 960.0));

            double v8 = minutes >= 480 ? 960 - minutes : minutes;
            max_terrain_dimming_level = (int) (20.0 - v8 / 480.0 * 20.0);
            uLastSunlightUpdateMinute = pParty.uCurrentMinute;
        }
    }

    //----- (004893C1) --------------------------------------------------------
    public void updateFog() {
        fFogDensity = (float) getFogDensityByTime();
    }

    public int getNumFoodRequiredToRestInCurrentPos(Vec3f pos) {
        ODMFloorLevel floor = odmGetFloorLevel(pos);
        if (pParty.isAirborne() || floor.faceId() != -1 || floor.onWater())
            return 2;

        return foodRequiredForTileset(pTerrain.tilesetByPos(pos));
    }

    //----- (00489487) --------------------------------------------------------
    public void setFog() {
        MapId map_id = engine._currentLoadedMapId;
        if (map_id == MAP_INVALID || map_id == MAP_CELESTE || map_id == MAP_PIT || map_id.value() > MAP_SHOALS.value())
            return;

        int chance = vrng.random(100);
        FogProbability probability = fog_probability_table[map_id.value() - MAP_EMERALD_ISLAND.value()];

        if (chance < probability.small()) {
            weather.flags = weather.flags.with(MapWeatherFlag.MAP_WEATHER_FOGGY);
            weather.fogWeakDistance = 4096;
            weather.fogStrongDistance = 8192;
        } else if (chance < probability.small() + probability.average()) {
            weather.fogWeakDistance = 0;
            weather.fogStrongDistance = 4096;
            weather.flags = weather.flags.with(MapWeatherFlag.MAP_WEATHER_FOGGY);
        } else if (probability.dense() != 0 &&
                chance < probability.small() + probability.average() + probability.dense()) {
            weather.fogWeakDistance = 0;
            weather.fogStrongDistance = 2048;
            weather.flags = weather.flags.with(MapWeatherFlag.MAP_WEATHER_FOGGY);
        } else {
            weather.flags = weather.flags.without(MapWeatherFlag.MAP_WEATHER_FOGGY);
        }

        if (MapEnumFunctions.isMapUnderwater(map_id))
            setUnderwaterFog();
    }

    //----- (00464851) --------------------------------------------------------
    public void setUnderwaterFog() {
        weather.fogWeakDistance = 50;
        weather.fogStrongDistance = 2000;
        // day_fogrange_3 = 25000;
    }

    //----- (00441CFF) --------------------------------------------------------
    public void draw() {
        pOutdoor.execDraw();

        engine.drawParticles();
        // Weather is drawn once a frame by Engine::DrawGUI, a second call doubles the snow speed.
        trail_particle_generator.updateParticles();
    }

    //----- (00436A40) --------------------------------------------------------
    public double getPolygonMaxZ(RenderVertexSoft[] pVertex, int unumverts) {
        float result = Float.MIN_VALUE;
        for (int i = 0; i < unumverts; i++) {
            if (pVertex[i].vWorldPosition.z() > result)
                result = pVertex[i].vWorldPosition.z();
        }
        return result;
    }

    //----- (00436A6D) --------------------------------------------------------
    public double getPolygonMinZ(RenderVertexSoft[] pVertices, int unumverts) {
        float result = Float.MAX_VALUE;
        for (int i = 0; i < unumverts; i++) {
            if (pVertices[i].vWorldPosition.z() < result)
                result = pVertices[i].vWorldPosition.z();
        }
        return result;
    }

    //----- (0041F54A) --------------------------------------------------------
    public static void loadActualSkyFrame() {
        assets.evict(rest_ui_sky_frame_current);

        rest_ui_sky_frame_current = assets.getIcon(
                String.format("TERRA%03d", pParty.uCurrentMinute / 6 + 10 * pParty.uCurrentHour));
    }

    public BLVFace face(Pid pid) {
        assert pid.type() == ObjectType.OBJECT_Face;
        return faces.get(pid.id());
    }

    //----- (0046BE0A) --------------------------------------------------------
    public static void odmUpdateUserInputAndOther() {
        odmProcessPartyActions();

        if (pParty.pos.x() < -maxPartyAxisDistance || pParty.pos.x() > maxPartyAxisDistance ||
                pParty.pos.y() < -maxPartyAxisDistance || pParty.pos.y() > maxPartyAxisDistance) {
            MapDestination destination = pOutdoor.getTravelDestination((int) pParty.pos.x(), (int) pParty.pos.y());
            if (!engine.isUnderwater() && (pParty.isAirborne() ||
                    pParty.uFlags.has(PartyFlag.PARTY_FLAG_STANDING_ON_WATER) ||
                    pParty.uFlags.has(PartyFlag.PARTY_FLAG_WATER_DAMAGE) ||
                    pParty.uFlags.has(PartyFlag.PARTY_FLAG_BURNING) || pParty.bFlying != 0) ||
                    destination.map() == MAP_INVALID) {
                pParty.pos = new Vec3f(Math.clamp(pParty.pos.x(), -maxPartyAxisDistance, maxPartyAxisDistance),
                        Math.clamp(pParty.pos.y(), -maxPartyAxisDistance, maxPartyAxisDistance), pParty.pos.z());
            } else {
                pDialogueWindow = replace(pDialogueWindow, new GUIWindowTravel()); // TravelUI_Load();
            }
        }

        updateActorsOdm();
    }

    public static ODMFloorLevel odmGetFloorLevel(Vec3f pos) {
        int[] current_Face_id = new int[20]; // dword_721110
        float[] odm_floor_level = new float[20];
        current_Face_id[0] = -1;
        odm_floor_level[0] = pOutdoor.pTerrain.heightByPos(pos);
        boolean isOnWater = pOutdoor.pTerrain.isWaterByPos(pos);

        int surface_count = 1;

        for (BSPModel model : pOutdoor.pBModels) {
            if (!model.boundingBox.containsXY((int) pos.x(), (int) pos.y()))
                continue;

            if (model.faces.length == 0)
                continue;

            for (int faceId : model.faces) {
                BLVFace face = pOutdoor.faces.get(faceId);
                if (face.ethereal())
                    continue;

                if (face.vertexIds.length == 0)
                    continue;

                if (face.polygonType != PolygonType.POLYGON_Floor
                        && face.polygonType != PolygonType.POLYGON_InBetweenFloorAndWall)
                    continue;

                if (!face.boundingBox.containsXY(pos.x(), pos.y()))
                    continue;

                if (!face.contains(pos, model.index, floorChecksEps(), Flags.of(FACE_XY_PLANE)))
                    continue;

                int floor_level;
                if (face.polygonType == PolygonType.POLYGON_Floor) {
                    floor_level = (int) pOutdoor.vertices.get(face.vertexIds[0]).z();
                } else {
                    floor_level = (int) face.zCalc.calculate(pos.x(), pos.y());
                }
                odm_floor_level[surface_count] = floor_level;
                current_Face_id[surface_count] = face.faceId;
                surface_count++;

                if (surface_count >= 20)
                    break;
            }

            if (surface_count >= 20)
                break; // The break above only exits the face loop, without this one the next model overruns the arrays.
        }

        if (surface_count == 1)
            return new ODMFloorLevel(odm_floor_level[0], isOnWater, -1); // No bmodels, just the terrain.

        float current_floor_level = odm_floor_level[0];
        int current_idx = 0;
        for (int i = 1; i < surface_count; ++i) {
            if (current_floor_level <= pos.z() + 5) {
                if (odm_floor_level[i] >= current_floor_level && odm_floor_level[i] <= pos.z() + 5) {
                    current_floor_level = odm_floor_level[i];
                    current_idx = i;
                }
            } else if (odm_floor_level[i] < current_floor_level) {
                current_floor_level = odm_floor_level[i];
                current_idx = i;
            }
        }
        int faceId = current_Face_id[current_idx];

        if (current_idx != 0)
            isOnWater = pOutdoor.faces.get(current_Face_id[current_idx]).isFluid();

        float z = Math.max(odm_floor_level[0], odm_floor_level[current_idx]);
        return new ODMFloorLevel(z, isOnWater, faceId);
    }

    public static CeilingHeight getCeilingHeight(int Party_X, int Party_Y, int Party_ZHeight) {
        int[] face_indices = new int[20];
        int[] ceiling_height_level = new int[20];
        face_indices[0] = -1;
        ceiling_height_level[0] = 10000; // no ceiling

        int ceiling_count = 1;

        for (BSPModel model : pOutdoor.pBModels) {
            if (!model.boundingBox.containsXY(Party_X, Party_Y))
                continue;

            for (int faceId : model.faces) {
                BLVFace face = pOutdoor.faces.get(faceId);
                if (face.ethereal())
                    continue;

                if (face.polygonType != PolygonType.POLYGON_Ceiling
                        && face.polygonType != PolygonType.POLYGON_InBetweenCeilingAndWall)
                    continue;

                if (!face.boundingBox.containsXY(Party_X, Party_Y))
                    continue;

                Vec3f pos = new Vec3f(Party_X, Party_Y, 0);
                if (!face.contains(pos, model.index, floorChecksEps(), Flags.of(FACE_XY_PLANE)))
                    continue;

                if (ceiling_count >= 20)
                    break;

                int height_level;
                if (face.polygonType == PolygonType.POLYGON_Ceiling) {
                    height_level = (int) pOutdoor.vertices.get(face.vertexIds[0]).z();
                } else {
                    height_level = (int) face.zCalc.calculate(Party_X, Party_Y);
                }

                ceiling_height_level[ceiling_count] = height_level;
                face_indices[ceiling_count] = face.faceId;

                ++ceiling_count;
            }
        }

        int result_idx = 0;
        for (int i = 0; i < ceiling_count; ++i) {
            if (ceiling_height_level[i] == ceiling_height_level[0]) {
                result_idx = i;
            } else if (ceiling_height_level[i] < ceiling_height_level[0]
                    && ceiling_height_level[0] > Party_ZHeight + 15) {
                result_idx = i;
            } else if (ceiling_height_level[i] > ceiling_height_level[0]
                    && ceiling_height_level[i] <= Party_ZHeight + 15) {
                result_idx = i;
            }
        }

        if (result_idx != 0) {
            return new CeilingHeight(ceiling_height_level[result_idx], face_indices[result_idx]);
        } else {
            return new CeilingHeight(ceiling_height_level[result_idx], 0);
        }
    }

    //----- (004706C6) --------------------------------------------------------
    public static void updateActorsOdm() {
        if (engine.config.debug.NoActors.value())
            return; // uNumActors = 0;

        for (Actor actor : pActors) {
            if (actor.aiState == AIState.Removed || actor.aiState == AIState.Disabled ||
                    actor.aiState == AIState.Materializing || actor.moveSpeed == 0)
                continue;

            boolean Water_Walk = supertypeForMonsterId(actor.monsterInfo.id) ==
                    MonsterSupertype.MONSTER_SUPERTYPE_WATER_ELEMENTAL;

            actor.sectorId = 0;

            boolean uIsFlying = actor.monsterInfo.flying;
            if (!actor.canAct())
                uIsFlying = false;

            boolean Slope_High = pOutdoor.pTerrain.isSlopeTooHighByPos(actor.pos);
            ODMFloorLevel floor = odmGetFloorLevel(actor.pos);
            float Floor_Level = floor.z();
            boolean uIsOnWater = floor.onWater();
            boolean Actor_On_Terrain = floor.faceId() == -1;

            boolean uIsAboveFloor = actor.pos.z() > (Floor_Level + 1);

            // make bloodsplat when the ground is hit
            if (!actor.donebloodsplat) {
                if (actor.aiState == AIState.Dead || actor.aiState == AIState.Dying) {
                    if (actor.pos.z() < Floor_Level + 30) { // 30 to provide small error / rounding factor
                        if (pMonsterStats.infos.get(actor.monsterInfo.id).bloodSplatOnDeath) {
                            if (engine.config.graphics.BloodSplats.value()) {
                                float splatRadius =
                                        actor.radius * engine.config.graphics.BloodSplatsMultiplier.value();
                                engine.decal_builder.addBloodsplat(
                                        new Vec3f(actor.pos.x(), actor.pos.y(), Floor_Level + 30), colorTable.Red,
                                        splatRadius);
                            }
                            actor.donebloodsplat = true;
                        }
                    }
                }
            }

            if (actor.aiState == AIState.Dead && uIsOnWater && !uIsAboveFloor) {
                actor.aiState = AIState.Removed;
                continue;
            }

            // MOVEMENT
            if (actor.currentActionAnimation == ActorAnimation.ANIM_Walking) {
                int Actor_Speed = actor.moveSpeed;
                if (actor.buffs.get(ActorBuff.ACTOR_BUFF_SLOWED).active())
                    Actor_Speed = (int) (Actor_Speed * 0.5);
                if (actor.aiState == AIState.Fleeing || actor.aiState == AIState.Pursuing)
                    Actor_Speed *= 2;
                if (pParty.bTurnBasedModeOn && IndoorLocation.turnEngineStep() == TurnEngineStep.TE_WAIT)
                    Actor_Speed = (int) (Actor_Speed * debug_turn_based_monster_movespeed_mul);
                if (Actor_Speed > 1000)
                    Actor_Speed = 1000;

                float velocityZ = actor.velocity.z();
                if (uIsFlying)
                    velocityZ = TrigLUT.sin(actor.pitchAngle) * Actor_Speed;
                actor.velocity = new Vec3f(TrigLUT.cos(actor.yawAngle) * Actor_Speed,
                        TrigLUT.sin(actor.yawAngle) * Actor_Speed, velocityZ);
            } else {
                float velocityZ = actor.velocity.z();
                if (uIsFlying)
                    velocityZ *= 0.83923339843f;
                actor.velocity = new Vec3f(actor.velocity.x() * 0.83923339843f, actor.velocity.y() * 0.83923339843f,
                        velocityZ);
            }

            // BELOW FLOOR - POP UPWARDS
            if (actor.pos.z() < Floor_Level) {
                actor.pos = actor.pos.withZ(Floor_Level);
                actor.velocity = actor.velocity.withZ(uIsFlying ? 0x14 : 0);
            }
            // GRAVITY
            if (!uIsAboveFloor || uIsFlying) {
                if (Slope_High && !uIsAboveFloor && Actor_On_Terrain) {
                    actor.pos = actor.pos.withZ(Floor_Level);
                    Vec3f Terrain_Norm = pOutdoor.pTerrain.normalByPos(actor.pos);
                    int Gravity = getGravityStrength();

                    // TODO(pskelton): common gravity code extract
                    actor.velocity = actor.velocity.withZ(
                            actor.velocity.z() + -16 * gameTimer.dt().ticks() * Gravity);
                    float v73 = Math.abs(Terrain_Norm.dot(actor.velocity)) * 2.0f;

                    actor.velocity = actor.velocity.plus(new Vec3f(v73 * Terrain_Norm.x(), v73 * Terrain_Norm.y(), 0));
                    actor.yawAngle = (actor.yawAngle - 32) & 0xFFFF;
                }
            } else {
                actor.velocity = actor.velocity.withZ(
                        actor.velocity.z() - gameTimer.dt().ticks() * getGravityStrength());
            }

            // ARMAGEDDON PANIC
            // TODO(captainurist): the push is a fixed amount per frame for a fixed number of frames, so how far the
            // actors fly depends on the frame rate. Armageddon should give them an acceleration that's applied over
            // frame time.
            if (pParty.armageddon_timer.isNonZero() && actor.canBeDamaged() && pParty.armageddonForceCount > 0) {
                float dx = grng.random(100) - 50;
                float dy = grng.random(100) - 50;
                float dz = grng.random(100) - 20;
                actor.velocity = actor.velocity.plus(new Vec3f(dx, dy, dz));
                actor.aiState = AIState.InPain;
                actor.yawAngle = (actor.yawAngle + grng.random(32) - 16) & 0xFFFF;
                actor.updateAnimation();
            }

            // TODO(pskelton): this cancels out the above - is this intended
            // MOVING TOO SLOW
            if (actor.velocity.xy().lengthSqr() < 400 && !Slope_High)
                actor.velocity = new Vec3f(0, 0, actor.velocity.z());

            // COLLISIONS
            processActorCollisionsODM(actor, uIsFlying);

            // WATER TILE CHECKING
            if (!Water_Walk)
                avoidWater(actor, uIsFlying, uIsAboveFloor, Actor_On_Terrain);
        }
    }

    private static void avoidWater(Actor actor, boolean uIsFlying, boolean uIsAboveFloor, boolean Actor_On_Terrain) {
        // tile on (1) tile heading (2)
        boolean tile1IsLand = !pOutdoor.pTerrain.isWaterByPos(actor.pos);
        boolean tile2IsLand = !pOutdoor.pTerrain.isWaterByPos(actor.pos.plus(actor.velocity));
        if (!uIsFlying && tile1IsLand && !tile2IsLand) {
            // approaching water - turn away
            if (actor.canAct()) {
                actor.yawAngle = (actor.yawAngle - 32) & 0xFFFF;
                actor.currentActionTime = new Duration();
                actor.currentActionLength = Duration.fromTicks(128);
                actor.aiState = AIState.Fleeing;
            }
        }
        if (!uIsFlying && !tile1IsLand && !uIsAboveFloor && Actor_On_Terrain) {
            // on water and shouldnt be
            boolean tileTestLand = false; // reset land found
            Vec2i gridPos = OutdoorTerrain.worldToGrid(actor.pos);
            for (int i = gridPos.x() - 1; i <= gridPos.x() + 1; i++) {
                // scan surrounding cells for land
                for (int j = gridPos.y() - 1; j <= gridPos.y() + 1; j++) {
                    tileTestLand = !pOutdoor.pTerrain.isWaterByGrid(new Vec2i(i, j));
                    if (tileTestLand) { // found land
                        Vec2i target = OutdoorTerrain.gridToWorld(new Vec2i(i, j));
                        if (actor.canAct()) { // head to land
                            actor.yawAngle = TrigLUT.atan2((int) (target.x() - actor.pos.x()),
                                    (int) (target.y() - actor.pos.y()));
                            actor.currentActionTime = new Duration();
                            actor.currentActionLength = Duration.fromTicks(128);
                            actor.aiState = AIState.Fleeing;
                            break;
                        }
                    }
                }
                if (tileTestLand) // break out nested loop
                    break;
            }
            if (!tileTestLand) {
                // no land found so drowning damage
                // actor.sCurrentHP -= 1;
                // logger->Warning("DROWNING");
            }
        }
    }

    //----- (00473893) --------------------------------------------------------
    public static void odmProcessPartyActions() {
        boolean waterWalkActive = false;
        pParty.uFlags = pParty.uFlags.without(PartyFlag.PARTY_FLAG_STANDING_ON_WATER);
        if (pParty.waterWalkActive()) {
            waterWalkActive = true;
            SpellBuff waterWalk = pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_WATER_WALK);
            if (!waterWalk.isGM && pParty.pCharacters[waterWalk.caster].mana <= 0)
                waterWalkActive = false;
        }

        ODMFloorLevel floor = odmGetFloorLevel(pParty.pos);
        float floorZ = floor.z();
        int floorFaceId = floor.faceId();
        boolean partyIsOnWater = floor.onWater();
        boolean partyNotOnModel = floorFaceId == -1;
        int currentGroundLevel = (int) (floorZ + 1);

        boolean partyHasFeatherFall = pParty.featherFallActive() ||
                pParty.wearsItem(ItemId.ITEM_ARTIFACT_LADYS_ESCORT) ||
                pParty.uFlags.has(PartyFlag.PARTY_FLAG_LANDING) || pParty.uFlags.has(PartyFlag.PARTY_FLAG_JUMPING);
        if (partyHasFeatherFall)
            pParty.uFallStartZ = (int) floorZ;

        // face id of any model ceiling face above party
        int ceilingFaceID = 0;
        // height of any model ceiling above party
        int ceilingHeight = -1;

        if (pParty.bFlying != 0) {
            CeilingHeight ceiling = getCeilingHeight((int) pParty.pos.x(), (int) pParty.pos.y(),
                    (int) (pParty.pos.z() + pParty.height));
            ceilingHeight = ceiling.height();
            ceilingFaceID = ceiling.faceId();
        }

        // is the party in the air - NB not accurate when on slopes of models
        boolean partyNotTouchingFloor = false;
        if (pParty.pos.z() <= currentGroundLevel) { // landing from flight
            ceilingHeight = -1;
            pParty.bFlying = 0;
            clearLandingAndJumping();
        } else {
            partyNotTouchingFloor = true;
        }

        boolean partyCloseToGround = pParty.pos.z() - currentGroundLevel <= 32;

        // check if we should be flying
        if (!engine.isUnderwater() && !pParty.flyActive()) {
            pParty.bFlying = 0;
            pParty.uFlags = pParty.uFlags.without(PartyFlag.PARTY_FLAG_LANDING);
        }

        // is party standing on any trigger faces
        int triggerID = 0;
        Pid triggerPid = new Pid();
        if (!partyNotTouchingFloor) {
            if (pParty.floor_face_id != floorFaceId && floorFaceId != -1) {
                BLVFace face = pOutdoor.faces.get(floorFaceId);
                if (face.attributes.has(FACE_PRESSURE_PLATE)) {
                    triggerID = face.eventId;
                    triggerPid = Pid.face(floorFaceId);
                }
            }
            pParty.floor_face_id = floorFaceId;
        }

        // set params before input
        float inputX = 0;
        float inputY = 0;
        float inputZ = pParty.velocity.z();
        if (pParty.bFlying != 0)
            inputZ = 0;
        int partyOldFlightZ = pParty.sPartySavedFlightZ;

        boolean partyAtHighSlope = pOutdoor.pTerrain.isSlopeTooHighByPos(pParty.pos);
        boolean partyIsRunning = false;
        boolean partyIsWalking = false;
        boolean noFlightBob = false;

        boolean flyDown = false;

        // TODO(captainurist): #time think about a better way to write this formula.
        long dturn = gameTimer.dt().ticks() * pParty._yawRotationSpeed * TrigTableLookup.uIntegerPi / 180 /
                Duration.TICKS_PER_REALTIME_SECOND;
        while (pPartyActionQueue.uNumActions != 0) {
            switch (pPartyActionQueue.next()) {
                case PARTY_FlyUp -> {
                    if (!pParty.flyActive() && !engine.isUnderwater())
                        break;

                    pParty.bFlying = 0;
                    if (canKeepFlying()) {
                        int maxFlightHeight = engine.config.gameplay.MaxFlightHeight.value();
                        if (pParty.sPartySavedFlightZ < maxFlightHeight || partyNotTouchingFloor) {
                            pParty.bFlying = 1;
                            pParty.velocity = pParty.velocity.withZ(0);
                            noFlightBob = true;
                            clearLandingAndJumping();
                            if (pParty.sPartySavedFlightZ < maxFlightHeight) {
                                inputZ = pParty.walkSpeed * 4;
                                partyOldFlightZ = (int) pParty.pos.z();
                            }
                        }
                    }
                }
                // Fly down behaviour is now handled below with landing
                case PARTY_FlyDown -> flyDown = true;
                case PARTY_TurnLeft -> turnParty(1, dturn * fTurnSpeedMultiplier);
                case PARTY_TurnRight -> turnParty(-1, dturn * fTurnSpeedMultiplier);
                case PARTY_FastTurnLeft -> turnParty(1, 2.0f * fTurnSpeedMultiplier * dturn);
                case PARTY_FastTurnRight -> turnParty(-1, 2.0f * fTurnSpeedMultiplier * dturn);
                case PARTY_StrafeLeft -> {
                    float dx = yawSin() * pParty.walkSpeed * fWalkSpeedMultiplier;
                    inputX -= 3 * dx / 4;

                    float dy = yawCos() * pParty.walkSpeed * fWalkSpeedMultiplier;
                    inputY += 3 * dy / 4;

                    partyIsWalking = true;
                }
                case PARTY_StrafeRight -> {
                    float dx = yawSin() * pParty.walkSpeed * fWalkSpeedMultiplier;
                    inputX += 3 * dx / 4;

                    float dy = yawCos() * pParty.walkSpeed * fWalkSpeedMultiplier;
                    inputY -= 3 * dy / 4;

                    partyIsWalking = true;
                }
                case PARTY_WalkForward -> {
                    float dx = yawCos() * pParty.walkSpeed * fWalkSpeedMultiplier;
                    float dy = yawSin() * pParty.walkSpeed * fWalkSpeedMultiplier;

                    int turbo = engine.config.debug.TurboSpeed.value() ? 12 : 1;
                    inputX += dx * turbo;
                    inputY += dy * turbo;

                    partyIsWalking = true;
                }
                case PARTY_RunForward -> {
                    float dx = yawCos() * pParty.walkSpeed * fWalkSpeedMultiplier;
                    float dy = yawSin() * pParty.walkSpeed * fWalkSpeedMultiplier;

                    boolean turbo = engine.config.debug.TurboSpeed.value();
                    if (pParty.bFlying != 0) {
                        inputX += (turbo ? 24 : 4) * dx;
                        inputY += (turbo ? 24 : 4) * dy;
                    } else if (partyAtHighSlope && floorFaceId == -1) {
                        inputX += dx;
                        inputY += dy;
                        partyIsWalking = true;
                    } else {
                        inputX += (turbo ? 12 : 2) * dx;
                        inputY += (turbo ? 12 : 2) * dy;
                        partyIsRunning = true;
                    }
                }
                case PARTY_WalkBackward -> {
                    inputX -= yawCos() * pParty.walkSpeed * fBackwardWalkSpeedMultiplier;
                    inputY -= yawSin() * pParty.walkSpeed * fBackwardWalkSpeedMultiplier;
                    partyIsWalking = true;
                }
                case PARTY_RunBackward -> {
                    float dx = yawCos() * pParty.walkSpeed * fBackwardWalkSpeedMultiplier;
                    float dy = yawSin() * pParty.walkSpeed * fBackwardWalkSpeedMultiplier;

                    if (pParty.bFlying != 0) {
                        inputX -= 4 * dx;
                        inputY -= 4 * dy;
                    } else {
                        inputX -= dx;
                        inputY -= dy;
                        partyIsWalking = true;
                    }
                }
                case PARTY_CenterView -> pParty._viewPitch = 0;
                case PARTY_LookUp -> {
                    pParty._viewPitch += engine.config.settings.VerticalTurnSpeed.value();
                    if (pParty._viewPitch > 128)
                        pParty._viewPitch = 128;
                    if (pParty.hasActiveCharacter())
                        pParty.activeCharacter().playReaction(SpeechId.SPEECH_LOOK_UP);
                }
                case PARTY_LookDown -> {
                    pParty._viewPitch -= engine.config.settings.VerticalTurnSpeed.value();
                    if (pParty._viewPitch < -128)
                        pParty._viewPitch = -128;
                    if (pParty.hasActiveCharacter())
                        pParty.activeCharacter().playReaction(SpeechId.SPEECH_LOOK_DOWN);
                }
                case PARTY_Jump -> {
                    // closeToGround avoids jump hesitancy when moving downhill
                    if ((!partyAtHighSlope || floorFaceId != -1) &&
                            (!partyNotTouchingFloor || (partyCloseToGround && inputZ <= 0)) &&
                            pParty.jump_strength != 0 &&
                            !(partyIsOnWater && partyNotOnModel && !waterWalkActive) &&
                            !pParty.uFlags.has(PartyFlag.PARTY_FLAG_BURNING)) {
                        partyNotTouchingFloor = true;
                        inputZ += pParty.jump_strength * 96.0f;
                        // boost party upwards slightly so we dont "land" straight away
                        pParty.pos = pParty.pos.withZ(pParty.pos.z() + 1);
                    }
                }
                case PARTY_Land -> {
                    if (pParty.bFlying != 0)
                        pParty.uFlags = pParty.uFlags.with(PartyFlag.PARTY_FLAG_LANDING);
                    pPartyActionQueue.uNumActions = 0;
                }
                default -> {
                    assert false;
                }
            }
        }

        // Behaviour divergence from vanilla - now treat landing process as flying down for consistency
        if (pParty.uFlags.has(PartyFlag.PARTY_FLAG_LANDING) || flyDown) {
            if (pParty.flyActive() || engine.isUnderwater()) {
                pParty.bFlying = 0;
                if (canKeepFlying()) {
                    partyOldFlightZ = (int) pParty.pos.z();
                    inputZ = -pParty.walkSpeed * 4;
                    pParty.bFlying = 1;
                    noFlightBob = true;
                    if (flyDown)
                        clearLandingAndJumping();
                }
            }
        }

        if (inputX * inputX + inputY * inputY < 400 && !partyAtHighSlope) {
            inputY = 0;
            inputX = 0;
        }

        Vec3f partyInputSpeed = new Vec3f(inputX, inputY, inputZ);
        float newZ = pParty.pos.z();

        //-------------------------------------------
        if (pParty.bFlying != 0) {
            // bob up and down in the air
            if (noFlightBob) {
                newZ = partyOldFlightZ;
            } else {
                newZ = partyOldFlightZ + 4 * TrigLUT.cos((int) gameTimer.time().realtimeMilliseconds());
            }

            pParty.uFallStartZ = (int) newZ;
        } else if (newZ < currentGroundLevel) {
            newZ = currentGroundLevel;
            partyInputSpeed = partyInputSpeed.withZ(0);
            pParty.uFallStartZ = currentGroundLevel;
            partyOldFlightZ = (int) newZ;
        } else {
            partyOldFlightZ = (int) newZ;
        }
        Vec3f partyNewPos = new Vec3f(pParty.pos.x(), pParty.pos.y(), newZ);
        //------------------------------------------

        if (partyNotTouchingFloor && pParty.bFlying == 0) { // add gravity
            partyInputSpeed = partyInputSpeed.withZ(
                    partyInputSpeed.z() + -2.0f * gameTimer.dt().ticks() * getGravityStrength());
        } else if (!partyNotTouchingFloor) {
            if (floorFaceId == -1) {
                // rolling down the hill
                // how it's done: you get a little bit pushed in the air along
                // terrain normal, getting in the air and falling to the gravity,
                // gradually sliding downwards. nice trick
                partyNewPos = partyNewPos.withZ(currentGroundLevel);
                if (partyAtHighSlope) {
                    Vec3f v98 = pOutdoor.pTerrain.normalByPos(partyNewPos);
                    partyInputSpeed = partyInputSpeed.withZ(
                            partyInputSpeed.z() + (8 * -(gameTimer.dt().ticks() * getGravityStrength())));
                    float dotp = Math.abs(partyInputSpeed.dot(v98));
                    partyInputSpeed = partyInputSpeed.plus(v98.times(dotp));
                }
            }
        }

        if (partyNotTouchingFloor) {
            if (!engine.isUnderwater() && partyInputSpeed.z() <= 0) {
                if (partyInputSpeed.z() < -500 && pParty.bFlying == 0 &&
                        pParty.pos.z() - currentGroundLevel > 1000 &&
                        !pParty.featherFallActive() &&
                        !(pParty.uFlags.has(PartyFlag.PARTY_FLAG_LANDING) ||
                                pParty.uFlags.has(PartyFlag.PARTY_FLAG_JUMPING))) { // falling scream
                    for (OeCharacter character : pParty.pCharacters)
                        if (!character.wearsEnchantedItem(ItemEnchantment.ITEM_ENCHANTMENT_OF_FEATHER_FALLING) &&
                                !character.wearsItem(ItemId.ITEM_ARTIFACT_HERMES_SANDALS) &&
                                character.canAct())
                            character.playReaction(SpeechId.SPEECH_FALLING);
                }
            }
        } else {
            pParty.uFallStartZ = (int) partyNewPos.z();
        }

        // has the party collided with a outdoor model
        boolean partyHasHitModel = false;

        float savedZSpeed = partyInputSpeed.z();
        // horizontal
        partyInputSpeed = partyInputSpeed.withZ(0);
        Collisions.PartyCollisionResultODM collision = processPartyCollisionsODM(partyNewPos, partyInputSpeed,
                floorFaceId, partyNotOnModel, partyHasHitModel, triggerID);
        // vertical - only when horizonal motion hasnt caused height gain
        if (collision.partyNewPos().z() <= pParty.pos.z()) {
            collision = processPartyCollisionsODM(collision.partyNewPos(), new Vec3f(0, 0, savedZSpeed),
                    collision.floorFaceId(), collision.partyNotOnModel(), collision.partyHasHitModel(),
                    collision.triggerID());
        }
        partyNewPos = collision.partyNewPos();
        partyInputSpeed = collision.partyInputSpeed();
        floorFaceId = collision.floorFaceId();
        partyNotOnModel = collision.partyNotOnModel();
        partyHasHitModel = collision.partyHasHitModel();
        triggerID = collision.triggerID();

        pParty.setAirborne(partyNotTouchingFloor && !partyCloseToGround);

        Vec3f partyOldPosition = pParty.pos;
        Vec2i partyOldGridPos = OutdoorTerrain.worldToGrid(pParty.pos);
        Vec2i partyNewGridPos = OutdoorTerrain.worldToGrid(partyNewPos);

        // this gets if tile is not water
        boolean partyCurrentOnLand = !pOutdoor.pTerrain.isWaterByGrid(partyOldGridPos);
        boolean partyNewXOnLand =
                !pOutdoor.pTerrain.isWaterByGrid(new Vec2i(partyNewGridPos.x(), partyOldGridPos.y()));
        boolean partyNewYOnLand =
                !pOutdoor.pTerrain.isWaterByGrid(new Vec2i(partyOldGridPos.x(), partyNewGridPos.y()));

        // -(update party co-ords)---------------------------------------
        boolean notWater = false;
        if (partyNewGridPos.equals(partyOldGridPos) && partyCurrentOnLand)
            notWater = true;

        if (!partyNotOnModel)
            notWater = true;

        if (notWater) {
            pParty.pos = partyNewPos;
            pParty.velocity = pParty.velocity.withZ(partyInputSpeed.z());
            pParty.sPartySavedFlightZ = partyOldFlightZ;
            clearBurningAndWaterDamage();
        } else {
            // we are on/approaching water tile
            boolean waterMoveX;
            boolean waterMoveY;

            if (pParty.bFlying != 0 || !partyCloseToGround || waterWalkActive || !partyCurrentOnLand) {
                waterMoveX = true;
            } else {
                waterMoveX = partyNewXOnLand;
            }

            boolean partyDrowningFlag = false;

            if (pParty.bFlying == 0 && partyCloseToGround && !waterWalkActive) {
                if (partyCurrentOnLand) {
                    waterMoveY = partyNewYOnLand;
                } else {
                    partyDrowningFlag = true;
                    waterMoveY = true;
                }
            } else {
                waterMoveY = true;
            }

            pParty.pos = new Vec3f(waterMoveX ? partyNewPos.x() : pParty.pos.x(),
                    waterMoveY ? partyNewPos.y() : pParty.pos.y(), pParty.pos.z());

            if (waterMoveY || waterMoveX) {
                if (waterWalkActive) {
                    pParty.uFlags = pParty.uFlags.without(PartyFlag.PARTY_FLAG_STANDING_ON_WATER);
                    if ((!partyNewXOnLand || !partyNewYOnLand) && pParty.bFlying == 0)
                        pParty.uFlags = pParty.uFlags.with(PartyFlag.PARTY_FLAG_STANDING_ON_WATER);
                }
            }

            pParty.pos = pParty.pos.withZ(partyNewPos.z());
            pParty.velocity = pParty.velocity.withZ(partyInputSpeed.z());
            pParty.sPartySavedFlightZ = partyOldFlightZ;

            clearBurningAndWaterDamage();

            if (partyDrowningFlag) {
                int pTerrainHeight = (int) pOutdoor.pTerrain.heightByPos(pParty.pos);
                if (pParty.pos.z() <= pTerrainHeight + 1)
                    pParty.uFlags = pParty.uFlags.with(PartyFlag.PARTY_FLAG_WATER_DAMAGE);
            }
        }

        // height restriction
        if (pParty.pos.z() > 8160) {
            pParty.uFallStartZ = 8160;
            pParty.pos = pParty.pos.withZ(8160);
        }

        // new ground level
        ODMFloorLevel newFloor = odmGetFloorLevel(partyNewPos);
        partyIsOnWater = newFloor.onWater();
        floorFaceId = newFloor.faceId();
        float newGroundLevel = newFloor.z() + 1;
        partyNewPos = partyNewPos.withZ(Math.max(partyNewPos.z(), newGroundLevel));

        // Falling damage, skipped when a triggered event moved the party
        boolean moved = false;
        if (triggerID != 0) {
            Processor.runEvent(new EvtContext(EVT_SOURCE_MAP, triggerID, triggerPid));
            moved = !pParty.pos.equals(partyNewPos);
        }
        if (!moved) {
            if ((pParty.pos.z() <= newGroundLevel || partyHasHitModel) && savedZSpeed < 0) {
                pParty.velocity = pParty.velocity.withZ(0);

                // Require that we have a bit of impact into water surface to cause a splash, -400 is just under the
                // z impact speed of a standing jump
                if (partyIsOnWater && savedZSpeed < -400.0f) {
                    // Party can never see its own splashes so just play the sound - only one splash at a time
                    pAudioPlayer.playSound(SoundId.SOUND_splash, SoundPlaybackMode.SOUND_MODE_EXCLUSIVE,
                            Pid.character(0));
                }

                if (!partyHasHitModel)
                    pParty.pos = pParty.pos.withZ(newGroundLevel);
                if (pParty.uFallStartZ - partyNewPos.z() > 512 && !partyHasFeatherFall &&
                        (partyNewPos.z() <= newGroundLevel || partyHasHitModel) &&
                        !engine.isUnderwater()) {
                    if (pParty.uFlags.has(PartyFlag.PARTY_FLAG_LANDING) ||
                            pParty.uFlags.has(PartyFlag.PARTY_FLAG_JUMPING)) {
                        clearLandingAndJumping();
                    } else {
                        pParty.giveFallDamage((int) (pParty.uFallStartZ - pParty.pos.z()));
                    }
                }
                pParty.uFallStartZ = (int) partyNewPos.z();
            }
            if (ceilingFaceID != 0 && pParty.pos.z() < ceilingHeight &&
                    (pParty.height + pParty.pos.z()) >= ceilingHeight) {
                pParty.pos = pParty.pos.withZ(ceilingHeight - pParty.height - 1);
                pParty.sPartySavedFlightZ = (int) pParty.pos.z();
            }
        }

        // walking / running sounds ------------------------
        if (engine.config.settings.WalkSound.value()) {
            boolean canStartNewSound = !pAudioPlayer.isWalkingSoundPlays();

            // Start sound processing only when actual movement is performed to avoid stopping sounds on high FPS
            if (gameTimer.dt().isNonZero()) {
                // TODO(Nik-RE-dev): use calculated velocity of party and walk/run flags instead of delta
                int walkDelta = (int) partyOldPosition.minus(pParty.pos).length();

                if (walkDelta < 2) {
                    // mute the walking sound when stopping
                    pAudioPlayer.stopWalkingSounds();
                } else {
                    // Delta limits for running/walking has been changed. Previously:
                    // - for run limit was >= 16
                    // - for walk limit was >= 8
                    // - stop sound if delta < 8
                    if (!partyNotTouchingFloor || partyCloseToGround) {
                        boolean isModelWalk = !partyNotOnModel && pParty.floor_face_id != -1 &&
                                pOutdoor.faces.get(pParty.floor_face_id).visible();
                        SoundId sound = SoundId.SOUND_Invalid;
                        if (partyIsRunning) {
                            if (walkDelta >= 4) {
                                sound = isModelWalk ? SoundId.SOUND_RunWood :
                                        walkSoundForTileset(pOutdoor.pTerrain.tilesetByPos(partyOldPosition), true);
                            }
                        } else if (partyIsWalking) {
                            if (walkDelta >= 2) {
                                sound = isModelWalk ? SoundId.SOUND_RunWood :
                                        walkSoundForTileset(pOutdoor.pTerrain.tilesetByPos(partyOldPosition), false);
                            }
                        }

                        if (!sound.equals(pParty.currentWalkingSound)) {
                            pAudioPlayer.stopWalkingSounds();
                            canStartNewSound = true;
                        }
                        if (!sound.equals(SoundId.SOUND_Invalid) && canStartNewSound) {
                            pParty.currentWalkingSound = sound;
                            pAudioPlayer.playWalkSound(sound);
                        }
                    } else {
                        pAudioPlayer.stopWalkingSounds();
                    }
                }
            }
        }
    }

    private static boolean canKeepFlying() {
        if (engine.isUnderwater())
            return true;
        SpellBuff fly = pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_FLY);
        return fly.isGM || pParty.pCharacters[fly.caster].mana > 0 || engine.config.debug.AllMagic.value();
    }

    private static void turnParty(int sign, float smoothTurn) {
        int discreteTurn = engine.config.settings.TurnSpeed.value();
        if (discreteTurn > 0) {
            pParty._viewYaw += sign * discreteTurn;
        } else {
            pParty._viewYaw = (int) (pParty._viewYaw + sign * smoothTurn);
        }
        pParty._viewYaw &= TrigTableLookup.uDoublePiMask;
    }

    private static float yawSin() {
        return (float) Math.sin((float) (2 * Math.PI * pParty._viewYaw / 2048.0));
    }

    private static float yawCos() {
        return (float) Math.cos((float) (2 * Math.PI * pParty._viewYaw / 2048.0));
    }

    private static void clearLandingAndJumping() {
        pParty.uFlags = pParty.uFlags.without(PartyFlag.PARTY_FLAG_LANDING).without(PartyFlag.PARTY_FLAG_JUMPING);
    }

    private static void clearBurningAndWaterDamage() {
        pParty.uFlags = pParty.uFlags.without(PartyFlag.PARTY_FLAG_BURNING).without(PartyFlag.PARTY_FLAG_WATER_DAMAGE);
    }

    /**
     * @offset 0x4610AA
     */
    public static void loadAndPrepareODM(MapId mapid, boolean bLoading) {
        pGameLoadingUI_ProgressBar.reset(8);
        uCurrentlyLoadedLevelType = LevelType.LEVEL_OUTDOOR;

        loadAndPrepareODMInternal(mapid);
        if (!bLoading)
            engine._pendingTransition.resolvePlacement().ifPresent(PartyPlacement::placeParty);

        viewparams.fn443365();
        AudioPlayer.playLevelMusic();

        // level decoration sound
        for (int decorIdx : decorationsWithSound) {
            DecorationData decoration =
                    pDecorationTable.decoration(pLevelDecorations.get(decorIdx).uDecorationDescID);
            pAudioPlayer.playSound(decoration.uSoundID, SoundPlaybackMode.SOUND_MODE_PID,
                    new Pid(ObjectType.OBJECT_Decoration, decorIdx));
        }
    }

    /**
     * @offset 0x47A384
     */
    private static void loadAndPrepareODMInternal(MapId mapid) {
        assert MapEnumFunctions.isMapOutdoor(mapid);

        pWeather.bRenderSnow = false;
        getAlertStatus(); // Result unused.
        pParty._delayedReactionTimer = new Duration();
        MapData mapData = pMapTable.pInfos.get(mapid);

        pOutdoor.weather.flags = pOutdoor.weather.flags.without(MapWeatherFlag.MAP_WEATHER_FOGGY);
        boolean outdoor_was_respawned = pOutdoor.initialize(mapData.fileName,
                pParty.getPlayingTime().toDays() + 1, (int) mapData.respawnIntervalDays).respawned();

        if (!engineFlags.has(EngineFlag.ENGINE_LOADING_SAVEGAME)) {
            Actor.initializeActors();
            SpriteObject.initializeSpriteObjects();
        }
        engineFlags = engineFlags.without(EngineFlag.ENGINE_LOADING_SAVEGAME);

        if (outdoor_was_respawned) {
            for (SpawnPoint spawn : pOutdoor.pSpawnPoints) {
                if (spawn.type == ObjectType.OBJECT_Actor) {
                    Actor.spawnEncounter(mapData, spawn);
                } else {
                    IndoorLocation.spawnRandomTreasure(mapData, spawn);
                }
            }
            LevelDecoration.respawnGlobalDecorations();
        }
        pOutdoor.prepareDecorations();
        SpriteObject.arrangeSpriteObjects();
        pGameLoadingUI_ProgressBar.progress();
        pOutdoor.initalizeActors(mapid);
        pWeather.initialize();
        pCamera3D._viewYaw = pParty._viewYaw;
        pCamera3D._viewPitch = pParty._viewPitch;
        pOutdoor.updateSunlightVectors();
    }

    public static Color getLevelFogColor() {
        assert uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR;

        if (engine.isUnderwater())
            return colorTable.Eucalyptus;

        if (pOutdoor.weather.flags.has(MapWeatherFlag.MAP_WEATHER_FOGGY)) {
            if (pWeather.bNight) { // night-time fog
                return colorTable.DarkGray;
            } else {
                long v1 = (long) ((1.0 - pOutdoor.fFogDensity) * 200.0 + pOutdoor.fFogDensity * 31.0);
                int out = (int) (v1 & 0xFF);
                return new Color(out, out, out);
            }
        }

        return new Color();
    }
}
