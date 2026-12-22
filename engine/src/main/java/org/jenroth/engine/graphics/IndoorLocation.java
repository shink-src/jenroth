package org.jenroth.engine.graphics;

import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.EngineFlag;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.LocationInfo;
import org.jenroth.engine.MapEnumFunctions;
import org.jenroth.engine.MapEnums;
import org.jenroth.engine.MapId;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.PartyFlag;
import org.jenroth.engine.PartyPlacement;
import org.jenroth.engine.Pid;
import org.jenroth.engine.SaveLoad;
import org.jenroth.engine.SpawnPoint;
import org.jenroth.engine.SpellFxRenderer;
import org.jenroth.engine.data.DecorationData;
import org.jenroth.engine.data.DecorationDataFlag;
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
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemEnchantment;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.ItemTreasureLevel;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.LevelDecorationFlag;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.MonsterHostility;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.RandomItemType;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.resources.LOD;
import org.jenroth.engine.snapshots.CompositeSnapshots;
import org.jenroth.engine.snapshots.IndoorDelta_MM7;
import org.jenroth.engine.snapshots.IndoorLocation_MM7;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.library.binary.BinaryReadable;
import org.jenroth.library.binary.BlobSerialization;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.BBoxf;
import org.jenroth.library.geometry.PlaneZCalcf;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.lodformats.LodFormats;
import org.jenroth.media.audio.AudioPlayer;
import org.jenroth.utility.Flags;
import org.jenroth.utility.OeException;
import org.jenroth.utility.math.FloatUtils;
import org.jenroth.utility.math.TrigTableLookup;
import org.jenroth.utility.memory.Blob;

import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static org.jenroth.engine.Engine.GetGravityStrength;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.EngineGlobals.engineFlags;
import static org.jenroth.engine.Mm7_data._4E94D0_light_type;
import static org.jenroth.engine.Mm7_data.debug_turn_based_monster_movespeed_mul;
import static org.jenroth.engine.Mm7_data.fBackwardWalkSpeedMultiplier;
import static org.jenroth.engine.Mm7_data.fTurnSpeedMultiplier;
import static org.jenroth.engine.Mm7_data.fWalkSpeedMultiplier;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Party.pPartyActionQueue;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.gui.GUIProgressBar.pGameLoadingUI_ProgressBar;
import static org.jenroth.engine.data.SoundEnums.doorClosedSound;
import static org.jenroth.engine.evt.EvtSource.EVT_SOURCE_MAP;
import static org.jenroth.engine.graphics.BLVRenderParams.pBLVRenderParams;
import static org.jenroth.engine.graphics.BspRenderer.pBspRenderer;
import static org.jenroth.engine.graphics.Camera3D.pCamera3D;
import static org.jenroth.engine.graphics.Collisions.ProcessActorCollisionsBLV;
import static org.jenroth.engine.graphics.Collisions.ProcessPartyCollisionsBLV;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_ETHEREAL;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_INDOOR_CARPET;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_INDOOR_SKY;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_IsLava;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_PRESSURE_PLATE;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_TexAlignBottom;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_TexAlignDown;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_TexAlignLeft;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_TexAlignRight;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_TexMoveByDoor;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_XY_PLANE;
import static org.jenroth.engine.graphics.Lighting._43F55F_get_billboard_light_level;
import static org.jenroth.engine.graphics.Lighting.pMobileLightsStack;
import static org.jenroth.engine.graphics.Lighting.pStationaryLightsStack;
import static org.jenroth.engine.graphics.LocationFunctions.GetAlertStatus;
import static org.jenroth.engine.graphics.LocationFunctions.floorChecksEps;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.ODM_GetFloorLevel;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.graphics.ParticleEngine.trail_particle_generator;
import static org.jenroth.engine.graphics.SpriteEnumFunctions.billboardFlagsForSprite;
import static org.jenroth.engine.graphics.SpriteFrameTable.pSpriteFrameTable;
import static org.jenroth.engine.graphics.Viewport.viewparams;
import static org.jenroth.engine.graphics.renderer.Renderer.pBillboardRenderList;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.graphics.renderer.Renderer.uNumBillboardsToDraw;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.ItemEnumFunctions.allSpawnableRandomItemTypes;
import static org.jenroth.engine.objects.LevelDecoration.decorationsWithSound;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.objects.MonsterStats.pMonsterStats;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.tables.DecorationTable.pDecorationTable;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.engine.tables.ObjectTable.pObjectTable;
import static org.jenroth.engine.turnengine.TurnEngine.pTurnEngine;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.library.logger.Logger.MM_ERROR;
import static org.jenroth.library.logger.Logger.MM_TRACE;
import static org.jenroth.library.logger.Logger.MM_WARNING;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;
import static org.jenroth.utility.math.TrigTableLookup.TrigLUT;

public class IndoorLocation {
    public static IndoorLocation pIndoor = null;

    /**
     * Result of {@code BLV_GetFloorLevel}.
     *
     * @param z                             Z coordinate of the floor.
     * @param faceId                        Id of the floor face, or -1.
     */
    public record BLVFloorLevel(float z, int faceId) {}

    /**
     * Result of {@code GetIndoorFloorZ}.
     *
     * @param z                             Z coordinate of the floor.
     * @param sectorId                      Actor's sector id, or 0 if the actor is out of level bounds.
     * @param faceId                        Id of the floor face, or -1.
     */
    public record IndoorFloorZ(float z, int sectorId, int faceId) {}

    public String filename = "";
    public int bLoaded = 0;
    public List<Vec3f> vertices = new ArrayList<>();
    public List<BLVFace> faces = new ArrayList<>();
    public List<BLVSector> sectors = new ArrayList<>();
    public List<BLVLight> lights = new ArrayList<>();
    public List<BLVDoor> doors = new ArrayList<>();
    public List<BSPNode> nodes = new ArrayList<>();
    public List<BLVMapOutline> mapOutlines = new ArrayList<>();
    public int[] sectorData = new int[0];
    public short[] doorsData = new short[0];
    public int[] sectorLightData = new int[0];
    public List<SpawnPoint> pSpawnPoints = new ArrayList<>();
    public LocationInfo dlv = new LocationInfo();
    public Time lastVisitTime = new Time();
    public byte[] _visible_outlines = new byte[875];
    public byte padding;

    public DecalBuilder decal_builder;
    public SpellFxRenderer spell_fx_renderer;

    //----- (00462592) --------------------------------------------------------
    public IndoorLocation() {}

    /**
     * @param sX                            X coordinate.
     * @param sY                            Y coordinate.
     * @param sZ                            Z coordinate.
     * @return                              Sector id at (X,Y,Z), or zero if (X,Y,Z) is outside the level bounds.
     */
    //----- (0049AC17) --------------------------------------------------------
    public int GetSector(float sX, float sY, float sZ) {
        if (uCurrentlyLoadedLevelType != LevelType.LEVEL_INDOOR)
            return 0;

        if (sectors.size() < 2)
            return 0;

        List<Integer> foundFaces = new ArrayList<>(); // Floor faces whose horizontal projection contains the point.
        int backupboundingsector = 0;
        int foundSector = -1;
        boolean singleSectorFound = false;

        // loop through sectors
        for (int i = 1; i < sectors.size(); ++i) {
            BLVSector pSector = sectors.get(i);

            if (!pSector.boundingBox.intersectsCuboid(new Vec3f(sX, sY, sZ), new Vec3f(5, 5, 64)))
                continue;  // outside sector bounding

            if (backupboundingsector == 0)
                backupboundingsector = i;

            // nothing in sector to check against so skip
            if (pSector.floorIds.limit() == 0 && pSector.portalIds.limit() == 0)
                continue;

            if (foundSector == -1) {
                foundSector = i;
                singleSectorFound = true;
            } else if (foundSector != i) {
                singleSectorFound = false;
            }

            // loop over floor and portal faces
            for (IntBuffer faceIds : List.of(pSector.floorIds, pSector.portalIds)) {
                for (int k = 0; k < faceIds.limit(); k++) {
                    int faceId = faceIds.get(k);
                    BLVFace pFace = faces.get(faceId);
                    if (pFace.polygonType != PolygonType.POLYGON_Floor &&
                            pFace.polygonType != PolygonType.POLYGON_InBetweenFloorAndWall)
                        continue;

                    // add found faces into store
                    if (pFace.Contains(new Vec3f(sX, sY, 0), MapEnums.MODEL_INDOOR, floorChecksEps(),
                            Flags.of(FACE_XY_PLANE)))
                        foundFaces.add(faceId);
                }
            }
        }

        // only one face found
        if (foundFaces.size() == 1)
            return faces.get(foundFaces.get(0)).sectorId;

        // only one sector found
        if (singleSectorFound)
            return foundSector;

        // No face found - outside of level
        if (foundFaces.isEmpty()) {
            if (backupboundingsector == 0) {
                MM_WARNING("GetSector fail: {}, {}, {}", sX, sY, sZ);
                return 0;
            } else {
                MM_WARNING("GetSector fail: {}, {}, {}  Returning backup sector bounding!", sX, sY, sZ);
                return backupboundingsector;
            }
        }

        // when multiple possibilities are found - cycle through and use the closer one to party
        int pSectorID = 0, backupID = 0;
        int MinZDist = Integer.MAX_VALUE;
        int CalcZDist = MinZDist;
        for (int faceId : foundFaces) {
            BLVFace face = faces.get(faceId);
            // calc distance between this face and party
            if (face.polygonType == PolygonType.POLYGON_Floor)
                CalcZDist = (int) (sZ - vertices.get(face.vertexIds[0]).z());
            if (face.polygonType == PolygonType.POLYGON_InBetweenFloorAndWall)
                CalcZDist = (int) (sZ - face.zCalc.calculate(sX, sY));

            // use this face if its smaller than the current min - prefer faces below party
            if (CalcZDist < MinZDist) {
                if (CalcZDist >= 0) {
                    pSectorID = face.sectorId;
                    MinZDist = CalcZDist;
                } else {
                    backupID = face.sectorId;
                }
            }
        }

        if (pSectorID == 0) {
            if (backupID == 0) {
                // TODO(captainurist): asserts are on in release builds, so the line below is unreachable. Work out
                //                     whether every face can really be above the party here, and drop it if not.
                assert false; // doesnt choose - so default to first - SHOULDNT GET HERE
                pSectorID = faces.get(foundFaces.get(0)).sectorId;
            } else {
                // there is a face above the party to use
                pSectorID = backupID;
            }
        }

        return pSectorID;
    }

    public int GetSector(Vec3f pos) {
        return GetSector(pos.x(), pos.y(), pos.z());
    }

    //----- (00498B15) --------------------------------------------------------
    public void Release() {
        doorsData = new short[0];
        sectorData = new int[0];
        sectorLightData = new int[0];
        pSpawnPoints.clear();
        sectors.clear();
        faces.clear();
        vertices.clear();
        nodes.clear();
        doors.clear();
        lights.clear();
        mapOutlines.clear();

        render.ReleaseBSP();

        bLoaded = 0;
    }

    /**
     * @return                              Whether the location was respawned.
     */
    //----- (00498E0A) --------------------------------------------------------
    public boolean Load(String filename, int num_days_played, int respawn_interval_days) {
        decal_builder.Reset(false);
        engine.particle_engine.ResetParticles();

        assert bLoaded == 0 : "BLV is already loaded!";

        String blv_filename = filename.substring(0, filename.length() - 4) + ".blv";

        this.filename = filename;

        Release();

        bLoaded = 1;

        IndoorLocation_MM7 location = loadGeometry(blv_filename);

        // TODO(captainurist): this should be a data patch.
        if (pMapTable.GetMapInfo(filename) == MapId.MAP_TEMPLE_OF_BAA && faces.size() > 406) {
            // The wall beside a doorway, "T1S2B" in the 1.0 games.lod. The Millennium Edition's games.lod retextures it
            // to match the rest of the room.
            faces.get(406).SetTexture("T6s1bs");
        }

        String dlv_filename = filename.substring(0, filename.length() - 4) + ".dlv";

        DeltaRespawn respawn = loadDelta(location, dlv_filename, num_days_played, respawn_interval_days);

        // TODO(captainurist): this should be a data patch.
        // The tunnel under the prison bed opens at the bottom of a steep chute, and the party can't get low enough there
        // to fit under the wall above the opening. These are the wall strips around the opening and the tunnel ceiling
        // just inside. This comes after the delta because the .dlv and saves carry face attributes.
        if (pMapTable.GetMapInfo(filename) == MapId.MAP_CASTLE_HARMONDALE && faces.size() > 4606) {
            for (int faceId : new int[] {385, 386, 387, 388, 405, 4602, 4606}) {
                BLVFace face = faces.get(faceId);
                face.attributes = face.attributes.with(FACE_ETHEREAL);
            }
        }

        if (respawn.respawnTimed() || respawn.respawnInitial())
            dlv.lastRespawnDay = num_days_played;
        if (respawn.respawnTimed())
            dlv.respawnCount++;

        return respawn.respawnTimed() || respawn.respawnInitial();
    }

    private IndoorLocation_MM7 loadGeometry(String blvFilename) {
        IndoorLocation_MM7 location = BlobSerialization.deserialize(
                LodFormats.decodeMaybeCompressed(LOD.pGames_LOD.read(blvFilename)), IndoorLocation_MM7::read);
        CompositeSnapshots.reconstruct(location, this);
        return location;
    }

    private record DeltaRespawn(boolean respawnInitial, boolean respawnTimed) {}

    // Applies the saved delta of the level, or the one from games.lod if the level is to be respawned.
    private DeltaRespawn loadDelta(IndoorLocation_MM7 location, String dlvFilename, int numDaysPlayed,
            int respawnIntervalDays) {
        boolean respawnInitial = false; // Perform initial location respawn?
        boolean respawnTimed = false; // Perform timed location respawn?
        BinaryReadable<IndoorDelta_MM7> deltaType = reader -> IndoorDelta_MM7.read(reader, location);
        IndoorDelta_MM7 delta = new IndoorDelta_MM7();
        Blob blob = LodFormats.decodeMaybeCompressed(
                Objects.requireNonNull(SaveLoad.pMapDeltas.get(dlvFilename), dlvFilename));
        if (!blob.isEmpty()) {
            try {
                delta = BlobSerialization.deserialize(blob, deltaType);

                // Level was changed externally and we have a save there? Don't crash, just respawn.
                if (delta.header.totalFacesCount > 0 && delta.header.decorationCount > 0 &&
                        (delta.header.totalFacesCount != faces.size() ||
                                delta.header.decorationCount != pLevelDecorations.size()))
                    respawnInitial = true;

                // Entering the level for the 1st time?
                if (delta.header.info.lastRespawnDay == 0)
                    respawnInitial = true;

                if (engineFlags.has(EngineFlag.ENGINE_LOADING_SAVEGAME))
                    respawnIntervalDays = 0x1BAF800;

                if (!respawnInitial && numDaysPlayed - delta.header.info.lastRespawnDay >= respawnIntervalDays &&
                        pMapTable.GetMapInfo(filename) != MapId.MAP_CASTLE_HARMONDALE)
                    respawnTimed = true;
            } catch (OeException e) {
                MM_ERROR("Failed to load '{}', respawning location: {}", dlvFilename, e.getMessage());
                respawnInitial = true;
            }
        }

        assert !(respawnInitial && respawnTimed);

        if (respawnInitial) {
            delta = BlobSerialization.deserialize(
                    LodFormats.decodeMaybeCompressed(LOD.pGames_LOD.read(dlvFilename)), deltaType);
        } else if (respawnTimed) {
            IndoorDelta_MM7 saved = delta;
            delta = BlobSerialization.deserialize(
                    LodFormats.decodeMaybeCompressed(LOD.pGames_LOD.read(dlvFilename)), deltaType);
            delta.header = saved.header;
            delta.visibleOutlines = saved.visibleOutlines;
        }

        CompositeSnapshots.reconstruct(delta, this, engine._persistentVariables);
        return new DeltaRespawn(respawnInitial, respawnTimed);
    }

    //----- (00441BD4) --------------------------------------------------------
    public void Draw() {
        PrepareDrawLists_BLV();
        if (pBLVRenderParams.uPartySectorID != 0)
            DrawIndoorFaces();
        render.TransformBillboards();
        engine.DrawParticles();
        trail_particle_generator.UpdateParticles();
    }

    /**
     * @offset 0x4488F7
     */
    public void toggleLight(int sLightID, int bToggle) {
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR &&
                (sLightID <= pIndoor.lights.size() - 1) && (sLightID >= 0)) {
            BLVLight light = pIndoor.lights.get(sLightID);
            if (bToggle != 0) {
                light.uAtributes = (short) (light.uAtributes & ~8);
            } else {
                light.uAtributes = (short) (light.uAtributes | 8);
            }
        }
    }

    //----- (00440B44) --------------------------------------------------------
    public void DrawIndoorFaces() {
        render.DrawIndoorFaces();
    }

    //----- (0043FA33) --------------------------------------------------------
    public void PrepareDecorationsRenderList_BLV(int uDecorationID, int uSectorID) {
        LevelDecoration levelDecoration = pLevelDecorations.get(uDecorationID);
        if (levelDecoration.uFlags.has(LevelDecorationFlag.LEVEL_DECORATION_INVISIBLE))
            return;

        DecorationData decoration = pDecorationTable.decoration(levelDecoration.uDecorationDescID);

        if (decoration.uFlags.has(DecorationDataFlag.DECORATION_DATA_EMITS_FIRE)) {
            spell_fx_renderer.addFireParticle(levelDecoration.vPosition); // Fire, like at the Pit's tavern.
            return;
        }

        if (decoration.dontDraw())
            return;

        int v8 = levelDecoration._yawAngle + (TrigTableLookup.uIntegerPi >> 3) -
                TrigLUT.atan2((int) (levelDecoration.vPosition.x() - pCamera3D.vCameraPos.x()),
                        (int) (levelDecoration.vPosition.y() - pCamera3D.vCameraPos.y()));
        int v9 = ((TrigTableLookup.uIntegerPi + v8) >> 8) & 7;
        Duration v37 = gameTimer.time();
        if (pParty.bTurnBasedModeOn)
            v37 = animTimer.time();
        int v10 = (int) Math.abs(levelDecoration.vPosition.x() + levelDecoration.vPosition.y());
        SpriteFrame v11 = pSpriteFrameTable.GetFrame(decoration.uSpriteID, v37.plus(Duration.fromTicks(v10)));

        // error catching
        assert !v11.spriteName.equals("null");

        Flags<BillboardFlag> v30 = billboardFlagsForSprite(v11.flags, v9);

        render.AddBillboardIfVisible(v11.sprites[v9], v11.paletteId, levelDecoration.vPosition,
                new Vec2f(v11.scale, v11.scale), v30, new Pid(ObjectType.OBJECT_Decoration, uDecorationID), uSectorID);
    }

    //----- (0046BDF1) --------------------------------------------------------
    public static void BLV_UpdateUserInputAndOther() {
        BLV_ProcessPartyActions();
        BLV_UpdateActors();
        BLV_UpdateDoors();
    }

    /**
     * @param pos                           Actor's position.
     * @param uSectorID                     Actor's sector id.
     * @return                              Float Z coordinate of the floor/ceiling face for the given position, and
     *                                      the id of the closest floor/ceiling face. If wrong sector is supplied or
     *                                      actor is out of bounds, the face id is {@code -1} and {@code -30000} is
     *                                      returned. If vertically transitioning between sectors {@code -29000} is
     *                                      returned.
     */
    //----- (0046CEC3) --------------------------------------------------------
    public static BLVFloorLevel BLV_GetFloorLevel(Vec3f pos, int uSectorID) {
        // stores faces and floor z levels
        int FacesFound = 0;
        float[] blv_floor_z = new float[5];
        int[] blv_floor_id = new int[5];

        BLVSector pSector = pIndoor.sectors.get(uSectorID);

        // loop over all floor faces
        for (int i = 0; i < pSector.floorIds.limit(); i++) {
            if (FacesFound >= 5)
                break;

            int floorId = pSector.floorIds.get(i);
            BLVFace pFloor = pIndoor.faces.get(floorId);
            if (pFloor.Ethereal())
                continue;

            if (!pFloor.Contains(pos, MapEnums.MODEL_INDOOR, floorChecksEps(), Flags.of(FACE_XY_PLANE)))
                continue;

            // TODO: Does POLYGON_Ceiling really belong here?
            // Returned z is then used like this in UpdateActors_BLV:
            //
            // if (actor.z <= z) {
            //     actor.z = z + 1;
            //
            // And if this z is ceiling z, then this will place the actor above the ceiling.
            float z_calc;
            if (pFloor.polygonType == PolygonType.POLYGON_Floor || pFloor.polygonType == PolygonType.POLYGON_Ceiling) {
                z_calc = pIndoor.vertices.get(pFloor.vertexIds[0]).z(); // POLYGON_Floor has normal (0,0,1)
            } else {
                z_calc = pFloor.zCalc.calculate(pos.x(), pos.y());
            }

            blv_floor_z[FacesFound] = z_calc;
            blv_floor_id[FacesFound] = floorId;
            FacesFound++;
        }

        // as above but for sector portal faces
        if (pSector.flags.has(SectorFlag.SECTOR_HAS_PORTALS)) {
            for (int i = 0; i < pSector.portalIds.limit(); i++) {
                if (FacesFound >= 5)
                    break;

                int portalId = pSector.portalIds.get(i);
                BLVFace portal = pIndoor.faces.get(portalId);
                if (portal.polygonType != PolygonType.POLYGON_Floor)
                    continue;

                if (!portal.Contains(pos, MapEnums.MODEL_INDOOR, floorChecksEps(), Flags.of(FACE_XY_PLANE)))
                    continue;

                blv_floor_z[FacesFound] = -29000; // moving vertically through portal
                blv_floor_id[FacesFound] = portalId;
                FacesFound++;
            }
        }

        // one face found
        if (FacesFound == 1)
            return new BLVFloorLevel(blv_floor_z[0], blv_floor_id[0]);

        // no face found - probably wrong sector supplied
        if (FacesFound == 0) {
            MM_TRACE("Floorlvl fail: {} {} {}", pos.x(), pos.y(), pos.z());
            return new BLVFloorLevel(-30000, -1);
        }

        // multiple faces found - pick nearest
        float result = blv_floor_z[0];
        int faceId = blv_floor_id[0];
        for (int i = 1; i < FacesFound; ++i) {
            float v38 = blv_floor_z[i];

            if (Math.abs(pos.z() - v38) <= Math.abs(pos.z() - result)) {
                result = blv_floor_z[i];
                faceId = blv_floor_id[i];
            }
        }

        return new BLVFloorLevel(result, faceId);
    }

    /**
     * Initialises all door geometry into starting position on load.
     */
    public static void BLV_InitialiseDoors() {
        for (BLVDoor door : pIndoor.doors) {
            int distance = 0;
            if (door.state == DoorState.DOOR_OPEN) {
                distance = 0;
            } else if (door.state == DoorState.DOOR_OPENING) {
                distance = (int) (door.moveLength -
                        (door.timeSinceTriggered.realtimeMilliseconds() * door.openSpeed / 1000));
                if (distance <= 0) {
                    distance = 0;
                    door.state = DoorState.DOOR_OPEN;
                }
            } else if (door.state == DoorState.DOOR_CLOSED || door.attributes.has(DoorAttribute.DOOR_TRIGGERED)) {
                distance = door.moveLength;
            } else if (door.state == DoorState.DOOR_CLOSING) {
                distance = (int) (door.timeSinceTriggered.realtimeMilliseconds() * door.closeSpeed / 1000);
                if (distance >= door.moveLength) {
                    distance = door.moveLength;
                    door.state = DoorState.DOOR_CLOSED;
                }
            } else {
                assert false : "Invalid door state when initalising doors - please provide a save game";
            }

            BLV_UpdateDoorGeometry(door, distance);
        }
    }

    /**
     * Updates all door geometry into current position and plays sounds if moving.
     *
     * @offset 0x46F228
     */
    public static void BLV_UpdateDoors() {
        SoundId eDoorSoundID = SoundId.SOUND_wood_door0101;
        if (engine._currentLoadedMapId != MapId.MAP_INVALID)
            eDoorSoundID = doorSoundId(engine._currentLoadedMapId);

        // loop over all doors
        for (int i = 0; i < pIndoor.doors.size(); ++i) {
            BLVDoor door = pIndoor.doors.get(i);

            // door not moving currently
            if (door.state == DoorState.DOOR_OPEN || door.state == DoorState.DOOR_CLOSED)
                continue;

            boolean shouldPlaySound = !door.attributes.has(DoorAttribute.DOOR_NOSOUND) && door.numVertices != 0;

            door.timeSinceTriggered = door.timeSinceTriggered.plus(gameTimer.dt());

            int closeDistance = 0;
            if (door.state == DoorState.DOOR_CLOSING) {
                closeDistance = (int) (door.timeSinceTriggered.realtimeMilliseconds() * door.closeSpeed / 1000);

                if (closeDistance >= door.moveLength) {
                    closeDistance = door.moveLength;
                    door.state = DoorState.DOOR_CLOSED;
                    if (shouldPlaySound)
                        playDoorSound(doorClosedSound(eDoorSoundID), i);
                } else if (shouldPlaySound) {
                    playDoorSound(eDoorSoundID, i);
                }
            } else {
                assert door.state == DoorState.DOOR_OPENING;

                int openDistance = (int) (door.timeSinceTriggered.realtimeMilliseconds() * door.openSpeed / 1000);
                if (openDistance >= door.moveLength) {
                    closeDistance = 0;
                    door.state = DoorState.DOOR_OPEN;
                    if (shouldPlaySound)
                        playDoorSound(doorClosedSound(eDoorSoundID), i);
                } else {
                    closeDistance = door.moveLength - openDistance;
                    if (shouldPlaySound)
                        playDoorSound(eDoorSoundID, i);
                }
            }

            BLV_UpdateDoorGeometry(door, closeDistance);
        }
    }

    private static void playDoorSound(SoundId sound, int doorId) {
        pAudioPlayer.playSound(sound, SoundPlaybackMode.SOUND_MODE_PID, new Pid(ObjectType.OBJECT_Door, doorId));
    }

    private static SoundId doorSoundId(MapId mapId) {
        return switch (mapId) {
            case MAP_DRAGON_CAVES, MAP_BREEDING_ZONE, MAP_MAZE, MAP_BARROW_X, MAP_ZOKARRS_TOMB, MAP_HIDDEN_TOMB ->
                SoundId.SOUND_stone_door0301;
            case MAP_ERATHIAN_SEWERS, MAP_GRAND_TEMPLE_OF_THE_SUN, MAP_BARROW_V, MAP_TUNNELS_TO_EEOFOL, MAP_SMALL_HOUSE ->
                SoundId.SOUND_stone_door0101;
            case MAP_TEMPLE_OF_THE_DARK, MAP_THUNDERFIST_MOUNTAIN -> SoundId.SOUND_stone_door0401;
            case MAP_MERCENARY_GUILD -> SoundId.SOUND_stone_door0501;
            case MAP_LORD_MARKHAMS_MANOR, MAP_WHITE_CLIFF_CAVE, MAP_FORT_RIVERSTRIDE, MAP_COLONY_ZOD ->
                SoundId.SOUND_wood_door0201;
            case MAP_TEMPLE_OF_THE_MOON, MAP_WALLS_OF_MIST, MAP_TIDEWATER_CAVERNS, MAP_BARROW_XII, MAP_NIGHON_TUNNELS,
                    MAP_STRANGE_TEMPLE ->
                SoundId.SOUND_wood_door0301;
            case MAP_BANDIT_CAVES, MAP_WATCHTOWER_6, MAP_STONE_CITY -> SoundId.SOUND_wood_door0401;
            case MAP_HAUNTED_MANSION, MAP_CASTLE_HARMONDALE, MAP_CLANKERS_LABORATORY, MAP_HALL_OF_THE_PIT,
                    MAP_SCHOOL_OF_SORCERY, MAP_RED_DWARF_MINES ->
                SoundId.SOUND_wood_door0501;
            default -> SoundId.SOUND_wood_door0101;
        };
    }

    /**
     * Updates the geomtry position of the supplied door.
     *
     * @param door                          Door to update.
     * @param distance                      Distance the door is displaced. 0 is open, door.moveLength when closed.
     */
    public static void BLV_UpdateDoorGeometry(BLVDoor door, int distance) {
        // adjust verts to how open the door is
        for (int j = 0; j < door.numVertices; ++j)
            pIndoor.vertices.set(door.pVertexIDs.get(j), door.direction.times(distance).plus(door.offsets.get(j)));

        for (int j = 0; j < door.numFaces; ++j) {
            BLVFace face = pIndoor.faces.get(door.pFaceIDs.get(j));
            Vec3f facePoint = pIndoor.vertices.get(face.vertexIds[0]);
            face.facePlane = face.facePlane.withDist(-facePoint.dot(face.facePlane.normal()));
            face.zCalc = PlaneZCalcf.of(face.facePlane);

            BLVFace.TextureUV uv = face.textureUV();
            face.textureDeltaU = 0;
            face.textureDeltaV = 0;

            float minU = Float.POSITIVE_INFINITY;
            float minV = Float.POSITIVE_INFINITY;
            float maxU = Float.NEGATIVE_INFINITY;
            float maxV = Float.NEGATIVE_INFINITY;
            for (int k = 0; k < face.vertexIds.length; ++k) {
                Vec3f point = pIndoor.vertices.get(face.vertexIds[k]);
                float pointU = point.dot(uv.u());
                float pointV = point.dot(uv.v());
                minU = Math.min(minU, pointU);
                minV = Math.min(minV, pointV);
                maxU = Math.max(maxU, pointU);
                maxV = Math.max(maxV, pointV);
                face.textureUs[k] = (short) pointU;
                face.textureVs[k] = (short) pointV;
            }

            if (face.attributes.has(FACE_TexAlignLeft)) {
                face.textureDeltaU = (short) (face.textureDeltaU - minU);
            } else if (face.attributes.has(FACE_TexAlignRight)) {
                face.textureDeltaU = (short) (face.textureDeltaU - (maxU + face.GetTexture().width()));
            }

            if (face.attributes.has(FACE_TexAlignDown)) {
                face.textureDeltaV = (short) (face.textureDeltaV - minV);
            } else if (face.attributes.has(FACE_TexAlignBottom)) {
                face.textureDeltaV = (short) (face.textureDeltaV - (maxV + face.GetTexture().height()));
            }

            if (face.attributes.has(FACE_TexMoveByDoor)) {
                float udot = door.direction.dot(uv.u());
                float vdot = door.direction.dot(uv.v());
                face.textureDeltaU = (short) (-udot * distance + door.pDeltaUs.get(j));
                face.textureDeltaV = (short) (-vdot * distance + door.pDeltaVs.get(j));
            }
        }
    }

    //----- (0046F90C) --------------------------------------------------------
    public static void BLV_UpdateActors() {
        if (engine.config.debug.NoActors.value())
            return;

        for (Actor actor : pActors) {
            if (actor.aiState == AIState.Removed || actor.aiState == AIState.Disabled ||
                    actor.aiState == AIState.Materializing || actor.moveSpeed == 0)
                continue;

            IndoorFloorZ floor = GetIndoorFloorZ(actor.pos.plus(new Vec3f(0, 0, actor.radius)), actor.sectorId);
            float floorZ = floor.z();
            int uFaceID = floor.faceId();
            actor.sectorId = floor.sectorId();

            if (actor.sectorId == 0 || floorZ <= -30000 || uFaceID == -1) {
                // TODO(pskelton): asserts trips on test 416 with Dragons OOB - consider running actor check on file load
                // to correct positions so this assert can be reinstated.
                continue;
            }

            boolean isFlying = actor.monsterInfo.flying;
            if (!actor.CanAct())
                isFlying = false;

            boolean isAboveGround = actor.pos.z() > floorZ + 1;

            // make bloodsplat when the ground is hit
            if (!actor.donebloodsplat) {
                if (actor.aiState == AIState.Dead || actor.aiState == AIState.Dying) {
                    if (actor.pos.z() < floorZ + 30) { // 30 to provide small error / rounding factor
                        if (pMonsterStats.infos.get(actor.monsterInfo.id).bloodSplatOnDeath) {
                            if (engine.config.graphics.BloodSplats.value()) {
                                float splatRadius =
                                        actor.radius * engine.config.graphics.BloodSplatsMultiplier.value();
                                engine.decal_builder.AddBloodsplat(
                                        new Vec3f(actor.pos.x(), actor.pos.y(), floorZ + 30), colorTable.Red,
                                        splatRadius);
                            }
                            actor.donebloodsplat = true;
                        }
                    }
                }
            }

            if (actor.currentActionAnimation == ActorAnimation.ANIM_Walking) { // actor is moving
                int moveSpeed = actor.moveSpeed;

                if (actor.buffs.get(ActorBuff.ACTOR_BUFF_SLOWED).Active()) {
                    int power = actor.buffs.get(ActorBuff.ACTOR_BUFF_SLOWED).power;
                    if (power != 0) {
                        moveSpeed = actor.moveSpeed / power;
                    } else {
                        moveSpeed = actor.moveSpeed / 2;
                    }
                }

                if (actor.aiState == AIState.Pursuing || actor.aiState == AIState.Fleeing)
                    moveSpeed *= 2;

                if (pParty.bTurnBasedModeOn && turnEngineStep() == TurnEngineStep.TE_WAIT)
                    moveSpeed = (int) (moveSpeed * debug_turn_based_monster_movespeed_mul);

                if (moveSpeed > 1000)
                    moveSpeed = 1000;

                float velocityZ = actor.velocity.z();
                if (isFlying)
                    velocityZ = TrigLUT.sin(actor.pitchAngle) * moveSpeed;
                actor.velocity = new Vec3f(TrigLUT.cos(actor.yawAngle) * moveSpeed,
                        TrigLUT.sin(actor.yawAngle) * moveSpeed, velocityZ);
            } else {
                // actor is not moving
                // fixpoint(55000) = 0.83923339843, appears to be velocity decay.
                float velocityZ = actor.velocity.z();
                if (isFlying)
                    velocityZ *= 0.83923339843f;
                actor.velocity = new Vec3f(actor.velocity.x() * 0.83923339843f, actor.velocity.y() * 0.83923339843f,
                        velocityZ);
            }

            // TODO(pskelton): why 8? doesnt match party
            if (!isFlying)
                actor.velocity = actor.velocity.withZ(
                        actor.velocity.z() + -8 * gameTimer.dt().ticks() * GetGravityStrength());

            if (actor.velocity.xy().lengthSqr() < 400) {
                actor.velocity = new Vec3f(0, 0, actor.velocity.z());
                if (pIndoor.faces.get(uFaceID).attributes.has(FACE_INDOOR_SKY) && actor.aiState == AIState.Dead)
                    actor.aiState = AIState.Removed;
            }

            Vec3f oldPos = actor.pos;
            Vec3f savedSpeed = actor.velocity;

            actor.velocity = actor.velocity.withZ(0);
            ProcessActorCollisionsBLV(actor, isAboveGround, isFlying);

            if (actor.pos.z() <= oldPos.z()) {
                actor.velocity = new Vec3f(0, 0, savedSpeed.z());
                ProcessActorCollisionsBLV(actor, isAboveGround, isFlying);
            }

            // update actor direction based on movement - better navigation if hit obstacle
            Vec3f travel = actor.pos.minus(oldPos);
            if (travel.lengthSqr() > 128.f)
                actor.yawAngle = TrigLUT.atan2((int) travel.x(), (int) travel.y());

            // Update actor sector after movement
            actor.sectorId = pIndoor.GetSector(actor.pos);
        }
    }

    //----- (00472866) --------------------------------------------------------
    public static void BLV_ProcessPartyActions() { // could this be combined with odm process actions?
        int faceEvent = 0;
        Pid faceEventPid = new Pid();

        boolean party_running_flag = false;
        boolean party_walking_flag = false;
        boolean not_high_fall = false;
        boolean on_water = false;
        boolean bFeatherFall;

        IndoorFloorZ floor = GetIndoorFloorZ(pParty.pos.plus(new Vec3f(0, 0, pParty.radius)),
                pBLVRenderParams.uPartySectorID);
        pBLVRenderParams.uPartySectorID = floor.sectorId();

        pParty.bFlying = 0; // disable flight indoors

        if (floor.z() == -30000 || floor.faceId() == -1) {
            floor = GetApproximateIndoorFloorZ(pParty.pos.plus(new Vec3f(0, 0, pParty.radius)));
            pBLVRenderParams.uPartySectorID = floor.sectorId();
            if (floor.z() == -30000 || floor.faceId() == -1) {
                assert false : "level built with errors";
                return;
            }
        }
        float floorZ = floor.z();
        int faceId = floor.faceId();

        int fall_start;
        if (pParty.FeatherFallActive() || pParty.wearsItem(ItemId.ITEM_ARTIFACT_LADYS_ESCORT) ||
                pParty.uFlags.has(PartyFlag.PARTY_FLAG_LANDING) || pParty.uFlags.has(PartyFlag.PARTY_FLAG_JUMPING)) {
            fall_start = (int) floorZ;
            bFeatherFall = true;
            pParty.uFallStartZ = (int) floorZ;
        } else {
            bFeatherFall = false;
            fall_start = pParty.uFallStartZ;
        }

        if (fall_start - pParty.pos.z() > 512 && !bFeatherFall && pParty.pos.z() <= floorZ + 1) { // fall damage
            if (pParty.uFlags.has(PartyFlag.PARTY_FLAG_LANDING) || pParty.uFlags.has(PartyFlag.PARTY_FLAG_JUMPING)) {
                // flying was previously used to prevent fall damage from jump spell
                pParty.uFlags = pParty.uFlags.without(PartyFlag.PARTY_FLAG_LANDING)
                        .without(PartyFlag.PARTY_FLAG_JUMPING);
            } else if (!engine.config.gameplay.NoIndoorFallDamage.value()) {
                pParty.giveFallDamage((int) (pParty.uFallStartZ - pParty.pos.z()));
            }
        }

        boolean isAboveGround = pParty.pos.z() > floorZ + 1;

        if (!isAboveGround) {
            pParty.uFallStartZ = (int) pParty.pos.z();
        } else if (pParty.pos.z() <= floorZ + 32) {
            not_high_fall = true;
        }

        // not hovering & stepped onto a new face => activate potential pressure plate.
        if (!isAboveGround && pParty.floor_face_id != -1 && pParty.floor_face_id != faceId &&
                pIndoor.faces.get(faceId).attributes.has(FACE_PRESSURE_PLATE)) {
            faceEvent = pIndoor.faces.get(faceId).eventId;
            faceEventPid = Pid.face(faceId);
        }

        if (!isAboveGround)
            pParty.floor_face_id = faceId;

        // party is on water?
        if (pIndoor.faces.get(faceId).isFluid())
            on_water = true;

        // Calculate rotation in ticks (1024 ticks per 180 degree).
        // TODO(captainurist): #time think about a better way to write this formula.
        int rotation = (int) (gameTimer.dt().ticks() * pParty._yawRotationSpeed * TrigTableLookup.uIntegerPi / 180 /
                Duration.TICKS_PER_REALTIME_SECOND);

        pParty.velocity = new Vec3f(0, 0, pParty.velocity.z());

        while (pPartyActionQueue.uNumActions != 0) {
            int turnSpeed = engine.config.settings.TurnSpeed.value();
            switch (pPartyActionQueue.Next()) {
                case PARTY_TurnLeft -> {
                    int turn = turnSpeed > 0 ? turnSpeed : (int) (rotation * fTurnSpeedMultiplier);
                    pParty._viewYaw = TrigTableLookup.uDoublePiMask & (pParty._viewYaw + turn);
                }
                case PARTY_TurnRight -> {
                    int turn = turnSpeed > 0 ? turnSpeed : (int) (rotation * fTurnSpeedMultiplier);
                    pParty._viewYaw = TrigTableLookup.uDoublePiMask & (pParty._viewYaw - turn);
                }
                case PARTY_FastTurnLeft -> {
                    int turn = turnSpeed > 0 ? turnSpeed : (int) (2.0f * rotation * fTurnSpeedMultiplier);
                    pParty._viewYaw = TrigTableLookup.uDoublePiMask & (pParty._viewYaw + turn);
                }
                case PARTY_FastTurnRight -> {
                    int turn = turnSpeed > 0 ? turnSpeed : (int) (2.0f * rotation * fTurnSpeedMultiplier);
                    pParty._viewYaw = TrigTableLookup.uDoublePiMask & (pParty._viewYaw - turn);
                }
                case PARTY_StrafeLeft -> {
                    addPartyVelocity(-(TrigLUT.sin(pParty._viewYaw) * pParty.walkSpeed * fWalkSpeedMultiplier / 2),
                            TrigLUT.cos(pParty._viewYaw) * pParty.walkSpeed * fWalkSpeedMultiplier / 2);
                    party_walking_flag = true;
                }
                case PARTY_StrafeRight -> {
                    addPartyVelocity(TrigLUT.sin(pParty._viewYaw) * pParty.walkSpeed * fWalkSpeedMultiplier / 2,
                            -(TrigLUT.cos(pParty._viewYaw) * pParty.walkSpeed * fWalkSpeedMultiplier / 2));
                    party_walking_flag = true;
                }
                case PARTY_WalkForward -> {
                    addPartyVelocity(TrigLUT.cos(pParty._viewYaw) * pParty.walkSpeed * fWalkSpeedMultiplier,
                            TrigLUT.sin(pParty._viewYaw) * pParty.walkSpeed * fWalkSpeedMultiplier);
                    party_walking_flag = true;
                }
                case PARTY_WalkBackward -> {
                    addPartyVelocity(-(TrigLUT.cos(pParty._viewYaw) * pParty.walkSpeed * fBackwardWalkSpeedMultiplier),
                            -(TrigLUT.sin(pParty._viewYaw) * pParty.walkSpeed * fBackwardWalkSpeedMultiplier));
                    party_walking_flag = true;
                }
                case PARTY_RunForward -> {
                    addPartyVelocity(TrigLUT.cos(pParty._viewYaw) * 2 * pParty.walkSpeed * fWalkSpeedMultiplier,
                            TrigLUT.sin(pParty._viewYaw) * 2 * pParty.walkSpeed * fWalkSpeedMultiplier);
                    party_running_flag = true;
                }
                case PARTY_RunBackward -> {
                    addPartyVelocity(-(TrigLUT.cos(pParty._viewYaw) * pParty.walkSpeed * fBackwardWalkSpeedMultiplier),
                            -(TrigLUT.sin(pParty._viewYaw) * pParty.walkSpeed * fBackwardWalkSpeedMultiplier));
                    party_walking_flag = true;
                }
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
                case PARTY_CenterView -> pParty._viewPitch = 0;
                case PARTY_Jump -> {
                    if ((!isAboveGround || pParty.pos.z() <= floorZ + 6 && pParty.velocity.z() <= 0) &&
                            pParty.jump_strength != 0) {
                        isAboveGround = true;
                        pParty.velocity = pParty.velocity.withZ(pParty.velocity.z() + pParty.jump_strength * 96);
                    }
                }
                default -> {}
            }
        }

        pParty.velocity = pParty.velocity.withZ(
                pParty.velocity.z() + -2.0f * gameTimer.dt().ticks() * GetGravityStrength());

        if (isAboveGround) {
            if (pParty.velocity.z() < -500 && !bFeatherFall && pParty.pos.z() - floorZ > 1000) {
                for (OeCharacter character : pParty.pCharacters) {
                    if (!character.wearsEnchantedItem(ItemEnchantment.ITEM_ENCHANTMENT_OF_FEATHER_FALLING) &&
                            !character.wearsItem(ItemId.ITEM_ARTIFACT_HERMES_SANDALS) &&
                            character.CanAct()) { // was 8
                        character.playReaction(SpeechId.SPEECH_FALLING);
                    }
                }
            }
        }

        if (!isAboveGround || pParty.velocity.z() > 0)
            pParty.uFallStartZ = (int) pParty.pos.z();

        // If party movement delta is lower then this number then the party remains stationary.
        long elapsed_time_bounded = Math.min(gameTimer.dt().ticks(), 10000);
        int min_party_move_delta_sqr = (int) (400 * elapsed_time_bounded * elapsed_time_bounded / 8);

        if (pParty.velocity.xy().lengthSqr() < min_party_move_delta_sqr)
            pParty.velocity = new Vec3f(0, 0, pParty.velocity.z());

        Vec3f oldPos = pParty.pos;
        Vec3f savedspeed = pParty.velocity;

        // Only the face event found above runs, the ones the collisions report are dropped.
        // horizontal
        pParty.velocity = pParty.velocity.withZ(0);
        faceId = ProcessPartyCollisionsBLV(pBLVRenderParams.uPartySectorID, min_party_move_delta_sqr, faceId, 0)
                .faceId();
        // vertical -  only when horizonal motion hasnt caused height gain
        if (pParty.pos.z() <= oldPos.z()) {
            pParty.velocity = new Vec3f(0, 0, savedspeed.z());
            faceId = ProcessPartyCollisionsBLV(pBLVRenderParams.uPartySectorID, min_party_move_delta_sqr, faceId, 0)
                    .faceId();
        }

        // walking / running sounds ------------------------
        if (engine.config.settings.WalkSound.value()) {
            boolean canStartNewSound = !pAudioPlayer.isWalkingSoundPlays();

            // Start sound processing only when actual movement is performed to avoid stopping sounds on high FPS
            if (gameTimer.dt().ticks() != 0) {
                // TODO(Nik-RE-dev): use calculated velocity of party and walk/run flags instead of delta
                int walkDelta = (int) oldPos.minus(pParty.pos).length();

                if (walkDelta < 2) {
                    // mute the walking sound when stopping
                    pAudioPlayer.stopWalkingSounds();
                } else {
                    // Delta limits for running/walking has been changed. Previously:
                    // - for run limit was >= 16
                    // - for walk limit was >= 8
                    // - stop sound if delta < 8
                    if (!isAboveGround || not_high_fall) {
                        SoundId sound = SoundId.SOUND_Invalid;
                        if (party_running_flag) {
                            if (walkDelta >= 4) {
                                if (on_water) {
                                    sound = SoundId.SOUND_RunWaterIndoor;
                                } else if (pIndoor.faces.get(faceId).attributes.has(FACE_INDOOR_CARPET)) {
                                    sound = SoundId.SOUND_RunCarpet;
                                } else {
                                    // TODO(Nik-RE-dev): need to probe surface
                                    sound = SoundId.SOUND_RunWood;
                                }
                            }
                        } else if (party_walking_flag) {
                            if (walkDelta >= 2) {
                                if (on_water) {
                                    sound = SoundId.SOUND_WalkWaterIndoor;
                                } else if (pIndoor.faces.get(faceId).attributes.has(FACE_INDOOR_CARPET)) {
                                    sound = SoundId.SOUND_WalkCarpet;
                                } else {
                                    // TODO(Nik-RE-dev): need to probe surface
                                    sound = SoundId.SOUND_WalkWood;
                                }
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
        //-------------------------------------------------------------

        pParty.setAirborne(isAboveGround && !not_high_fall);

        pParty.uFlags = pParty.uFlags.without(PartyFlag.PARTY_FLAG_BURNING).without(PartyFlag.PARTY_FLAG_WATER_DAMAGE);

        if (faceId >= 0) // TODO(pskelton): investigate why this happens
            if (!isAboveGround && pIndoor.faces.get(faceId).attributes.has(FACE_IsLava))
                pParty.uFlags = pParty.uFlags.with(PartyFlag.PARTY_FLAG_BURNING);

        if (faceEvent != 0)
            Processor.runEvent(new EvtContext(EVT_SOURCE_MAP, faceEvent, faceEventPid));
    }

    private static void addPartyVelocity(float x, float y) {
        pParty.velocity = pParty.velocity.plus(new Vec3f(x, y, 0));
    }

    static TurnEngineStep turnEngineStep() {
        return pTurnEngine.turn_stage;
    }

    /**
     * @offset 0x449A49
     */
    public static void switchDoorAnimation(int uDoorID, DoorAction action) {
        BLVDoor door = null;
        for (BLVDoor candidate : pIndoor.doors) {
            if (candidate.doorId == uDoorID) {
                door = candidate;
                break;
            }
        }
        if (door == null) {
            MM_ERROR("Unable to find Door ID: {}!", uDoorID);
            return;
        }

        if (action == DoorAction.DOOR_ACTION_TRIGGER) {
            if (door.state == DoorState.DOOR_OPENING || door.state == DoorState.DOOR_CLOSING)
                return;

            door.timeSinceTriggered = new Duration();

            if (door.state == DoorState.DOOR_CLOSED) {
                door.state = DoorState.DOOR_OPENING;
            } else {
                assert door.state == DoorState.DOOR_OPEN;
                door.state = DoorState.DOOR_CLOSING;
            }
        } else if (action == DoorAction.DOOR_ACTION_OPEN) {
            if (door.state == DoorState.DOOR_OPEN || door.state == DoorState.DOOR_OPENING)
                return;

            if (door.state == DoorState.DOOR_CLOSED) {
                door.timeSinceTriggered = new Duration();
            } else {
                assert door.state == DoorState.DOOR_CLOSING;
                int totalTimeMs = 1000 * door.moveLength / door.openSpeed;
                int timeLeftMs = (int) (door.timeSinceTriggered.realtimeMilliseconds() * door.closeSpeed /
                        door.openSpeed);
                door.timeSinceTriggered = Duration.fromRealtimeMilliseconds(totalTimeMs - timeLeftMs);
            }
            door.state = DoorState.DOOR_OPENING;
        } else if (action == DoorAction.DOOR_ACTION_CLOSE) {
            if (door.state == DoorState.DOOR_CLOSED || door.state == DoorState.DOOR_CLOSING)
                return;

            if (door.state == DoorState.DOOR_OPEN) {
                door.timeSinceTriggered = new Duration();
            } else {
                assert door.state == DoorState.DOOR_OPENING;
                int totalTimeMs = 1000 * door.moveLength / door.closeSpeed;
                int timeLeftMs = (int) (door.timeSinceTriggered.realtimeMilliseconds() * door.openSpeed /
                        door.closeSpeed);
                door.timeSinceTriggered = Duration.fromRealtimeMilliseconds(totalTimeMs - timeLeftMs);
            }
            door.state = DoorState.DOOR_CLOSING;
        }
    }

    //----- (004088E9) --------------------------------------------------------
    public static int CalcDistPointToLine(int x1, int y1, int x2, int y2, int x3, int y3) {
        // calculates distance from point x3y3 to line x1y1->x2y2

        int result = new Vec2i(x2 - x1, y2 - y1).length();

        // orthogonal projection from line to point
        if (result != 0)
            result = Math.abs(((x2 - x1) * (y1 - y3) - (y2 - y1) * (x1 - x3)) / result);

        return result;
    }

    //----- (0043F39E) --------------------------------------------------------
    public static void PrepareDrawLists_BLV() {
        pBLVRenderParams.Reset();
        uNumBillboardsToDraw = 0;

        pMobileLightsStack.uNumLightsActive = 0;
        engine.StackPartyTorchLight();

        pBspRenderer.Render();

        pOutdoor.DrawSpriteObjects();
        pOutdoor.PrepareActorsDrawList();

        for (int i = 0; i < pBspRenderer.uNumVisibleNotEmptySectors; ++i) {
            int sectorId = pBspRenderer.pVisibleSectorIDs_toDrawDecorsActorsEtcFrom[i];
            BLVSector sector = pIndoor.sectors.get(sectorId);

            for (int j = 0; j < sector.decorationIds.limit(); j++)
                pIndoor.PrepareDecorationsRenderList_BLV(sector.decorationIds.get(j), sectorId);
        }

        FindBillboardsLightLevels_BLV();
    }

    /**
     * @offset 0x460A78
     */
    public static void loadAndPrepareBLV(MapId mapid, boolean bLoading) {
        pGameLoadingUI_ProgressBar.Reset(8);
        uCurrentlyLoadedLevelType = LevelType.LEVEL_INDOOR;
        pBLVRenderParams.uPartySectorID = 0;
        pBLVRenderParams.uPartyEyeSectorID = 0;
        pBspRenderer.Clear();

        engine.SetUnderwater(MapEnumFunctions.isMapUnderwater(mapid));

        pParty._delayedReactionTimer = new Duration();

        MapData mapData = pMapTable.pInfos.get(mapid);
        String mapFilename = mapData.fileName;
        int respawn_interval = (int) mapData.respawnIntervalDays;
        boolean alertStatus = GetAlertStatus();

        pStationaryLightsStack.uNumLightsActive = 0;
        boolean indoor_was_respawned = pIndoor.Load(mapFilename,
                (int) (pParty.GetPlayingTime().toDays() + 1), respawn_interval);
        if (!engineFlags.has(EngineFlag.ENGINE_LOADING_SAVEGAME)) {
            Actor.InitializeActors();
            SpriteObject.InitializeSpriteObjects();
        }
        engineFlags = engineFlags.without(EngineFlag.ENGINE_LOADING_SAVEGAME);

        if (indoor_was_respawned) {
            for (SpawnPoint spawn : pIndoor.pSpawnPoints) {
                if (spawn.type == ObjectType.OBJECT_Actor) {
                    Actor.SpawnEncounter(mapData, spawn);
                } else {
                    SpawnRandomTreasure(mapData, spawn);
                }
            }
            LevelDecoration.RespawnGlobalDecorations();
        }

        BLV_InitialiseDoors();

        pGameLoadingUI_ProgressBar.Progress();
        decorationsWithSound.clear();

        int interactiveDecorationsNum = 0;
        for (int i = 0; i < pLevelDecorations.size(); ++i) {
            LevelDecoration levelDecoration = pLevelDecorations.get(i);
            DecorationData decoration = pDecorationTable.decoration(levelDecoration.uDecorationDescID);

            if (!decoration.uSoundID.equals(SoundId.SOUND_Invalid))
                decorationsWithSound.add(i);

            if (!levelDecoration.uFlags.has(LevelDecorationFlag.LEVEL_DECORATION_INVISIBLE)) {
                if (!decoration.dontDraw()) {
                    if (decoration.uLightRadius != 0) {
                        Color color = engine.config.graphics.ColoredLights.value() ? decoration.uColoredLight :
                                colorTable.White;
                        Vec3f lightPos = levelDecoration.vPosition.plus(new Vec3f(0, 0, decoration.uDecorationHeight));
                        // TODO(captainurist): take the sector from the decoration, `GetSector` reads floors that doors
                        //                     move. A few decorations that add a light are in no sector's
                        //                     `decorationIds`, like one torch each in MM7's d09, d19 and d32, and need
                        //                     a fallback.
                        int lightSectorId = pIndoor.GetSector(lightPos);
                        pStationaryLightsStack.AddLight(lightPos, lightSectorId, decoration.uLightRadius, color,
                                (byte) _4E94D0_light_type);
                    }
                }
            }

            if (levelDecoration.uEventID == 0) {
                if (levelDecoration.IsInteractive()) {
                    if (interactiveDecorationsNum < 124) {
                        levelDecoration.eventVarId = (short) interactiveDecorationsNum;
                        if (engine._persistentVariables.decorVars[interactiveDecorationsNum] == 0)
                            levelDecoration.uFlags =
                                    levelDecoration.uFlags.with(LevelDecorationFlag.LEVEL_DECORATION_INVISIBLE);
                        interactiveDecorationsNum++;
                    }
                }
            }
        }

        pGameLoadingUI_ProgressBar.Progress();

        SpriteObject.arrangeSpriteObjects();

        // INDOOR initialize actors
        alertStatus = false; // TODO(captainurist): Vanilla MM7 keeps the alert status read above.

        for (Actor actor : pActors) {
            boolean v28;
            if (actor.attributes.has(ActorAttribute.ACTOR_UNKNOW7)) {
                v28 = !alertStatus;
            } else {
                v28 = alertStatus;
            }

            if (!v28) {
                actor.PrepareSprites(0);
                actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_FRIENDLY;
                if (actor.monsterInfo.field_3E != 11 &&
                        actor.monsterInfo.field_3E != 19 &&
                        (actor.hp == 0 || actor.monsterInfo.hp == 0)) {
                    actor.monsterInfo.field_3E = 5;
                    actor.UpdateAnimation();
                }
            } else {
                actor.monsterInfo.field_3E = 19;
                actor.attributes = actor.attributes.with(ActorAttribute.ACTOR_UNKNOW11);
            }
        }

        pGameLoadingUI_ProgressBar.Progress();

        // Party to start position
        if (!bLoading) {
            pParty._viewPitch = 0;
            pParty._viewYaw = 0;
            pParty.pos = new Vec3f();
            pParty.velocity = new Vec3f();
            pParty.uFallStartZ = 0;
            engine._pendingTransition.resolvePlacement().ifPresent(PartyPlacement::placeParty);
            pBLVRenderParams.Reset();
        }
        viewparams._443365();
        AudioPlayer.PlayLevelMusic();

        // Active character speaks.
        if (!bLoading && indoor_was_respawned) {
            int id = pParty.getRandomActiveCharacterId(vrng);

            if (id != -1)
                pParty.setDelayedReaction(SpeechId.SPEECH_ENTER_DUNGEON, id);
        }
    }

    // TODO(captainurist): Rename to spawnRestEncounter.
    /**
     * Spawns a rest encounter's monsters near the party. Spawns nothing while {@code GetAlertStatus()} is true.
     *
     * @param mapData                       Map whose encounter to spawn.
     * @param encounterIndex                Index into {@code mapData.encounters}.
     * @return                              Whether a spot for the monsters was found.
     * @offset 0x45063B
     */
    public static boolean SpawnEncounterMonsters(MapData mapData, int encounterIndex) {
        boolean failed_point = false;
        float angle_from_party;
        int dist_from_party;
        int loop_cnt = 0;

        SpawnPoint enc_spawn_point = new SpawnPoint();
        enc_spawn_point.type = ObjectType.OBJECT_Actor;
        enc_spawn_point.monsterIndex = encounterIndex + 1;

        // TODO(captainurist): Vanilla MM7 spawns nothing unless an actor on the map can act, not counting
        // `MONSTER_TYPE_PEASANT_DWARF_FEMALE_C`, `MONSTER_TYPE_PEASANT_DWARF_MALE_A` and
        // `MONSTER_TYPE_PEASANT_ELF_FEMALE_A`.

        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
            boolean nearModel = false;

            for (; loop_cnt < 100; ++loop_cnt) {
                dist_from_party = grng.random(1024) + 512;
                angle_from_party = (float) ((grng.random(TrigTableLookup.uIntegerDoublePi) * 2 * Math.PI) /
                        TrigTableLookup.uIntegerDoublePi);
                enc_spawn_point.position = new Vec3f(
                        pParty.pos.x() + (float) Math.cos(angle_from_party) * dist_from_party,
                        pParty.pos.y() + (float) Math.sin(angle_from_party) * dist_from_party,
                        pParty.pos.z());

                enc_spawn_point.position = enc_spawn_point.position.withZ(
                        ODM_GetFloorLevel(enc_spawn_point.position).z());

                for (BSPModel model : pOutdoor.pBModels) {
                    int dist_y = (int) (enc_spawn_point.position.y() - model.boundingCenter.y());
                    int dist_x = (int) (enc_spawn_point.position.x() - model.boundingCenter.x());
                    // TODO(captainurist): Outdoors, rest encounters spawn only near a model, is this a bug? Vanilla MM7
                    // does the same.
                    if (new Vec2i(dist_x, dist_y).length() < model.boundingRadius + 256) {
                        nearModel = true;
                        break;
                    }
                }

                if (nearModel)
                    break;
            }
            failed_point = loop_cnt == 100;
        } else if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
            int party_sectorID = pBLVRenderParams.uPartySectorID;

            for (loop_cnt = 0; loop_cnt < 100; ++loop_cnt) {
                dist_from_party = grng.random(512) + 256;
                angle_from_party = (float) ((grng.random(TrigTableLookup.uIntegerDoublePi) * 2 * Math.PI) /
                        TrigTableLookup.uIntegerDoublePi);
                enc_spawn_point.position = new Vec3f(
                        pParty.pos.x() + (float) Math.cos(angle_from_party) * dist_from_party,
                        pParty.pos.y() + (float) Math.sin(angle_from_party) * dist_from_party,
                        pParty.pos.z());

                int mon_sectorID = pIndoor.GetSector(enc_spawn_point.position);
                if (mon_sectorID == party_sectorID) {
                    int indoor_floor_level = (int) BLV_GetFloorLevel(enc_spawn_point.position, mon_sectorID).z();
                    enc_spawn_point.position = enc_spawn_point.position.withZ(indoor_floor_level);
                    if (indoor_floor_level != -30000 && Math.abs(indoor_floor_level - pParty.pos.z()) <= 1024)
                        break; // Spawn point is okay.
                }
            }
            failed_point = loop_cnt == 100;
        }

        if (failed_point)
            return false;

        Actor.SpawnEncounter(mapData, enc_spawn_point, -1, Flags.of(ActorAttribute.ACTOR_AGGRESSOR));
        return true;
    }

    // TODO(captainurist): Rename to dropTreasureAt.
    //----- (00450521) --------------------------------------------------------
    public static int DropTreasureAt(ItemTreasureLevel trs_level, RandomItemType trs_type, Vec3f pos, int facing) {
        SpriteObject a1 = new SpriteObject();
        pItemTable.generateItem(trs_level, trs_type, a1.containing_item);
        a1.spriteId = pItemTable.items.get(a1.containing_item.itemId).spriteId;
        a1.uObjectDescID = pObjectTable.ObjectIDByItemID(a1.spriteId);
        a1.vPosition = pos;
        a1.uFacing = facing & 0xFFFF;
        a1.uAttributes = Flags.none();
        a1.uSectorID = pIndoor.GetSector(a1.vPosition);
        a1.timeSinceCreated = new Duration();
        return a1.Create(0, 0, 0, 0);
    }

    // TODO(captainurist): Rename to spawnTreasureAt.
    /**
     * Spawns gold, an item, an artifact or nothing at an item spawn point.
     *
     * @param mapData                       Map whose treasure level remaps the spawn point's treasure level.
     * @param spawn                         Item spawn point.
     * @offset 0x44FFD8
     */
    public static void SpawnRandomTreasure(MapData mapData, SpawnPoint spawn) {
        assert spawn.type == ObjectType.OBJECT_Sprite;

        SpriteObject spawnedObject = new SpriteObject();
        spawnedObject.containing_item.Reset();

        int typeRandom = grng.random(100);
        ItemTreasureLevel levelRandom = grng.randomSample(
                Item.RemapTreasureLevel(spawn.treasureLevel, mapData.mapTreasureLevel));
        if (levelRandom != ItemTreasureLevel.ITEM_TREASURE_LEVEL_7) {
            // TODO(pskelton): configurable thresholds for treasure
            // [0, 20) -- nothing
            // [20, 60) -- gold
            // [60, 100) -- item

            if (typeRandom < 20)
                return;

            if (typeRandom >= 60) {
                DropTreasureAt(levelRandom, grng.randomSample(allSpawnableRandomItemTypes()), spawn.position, 0);
                return;
            }

            // TODO(captainurist): Like vanilla MM7, rolls gold for the spawn point's level, not `levelRandom`. A level 7
            // spawn point that remaps below 7 asserts here, where vanilla spawns an object with no item.
            spawnedObject.containing_item.generateGold(spawn.treasureLevel);
            spawnedObject.spriteId = pItemTable.items.get(spawnedObject.containing_item.itemId).spriteId;
            spawnedObject.uObjectDescID = pObjectTable.ObjectIDByItemID(spawnedObject.spriteId);
        } else {
            if (!spawnedObject.containing_item.GenerateArtifact())
                return;

            spawnedObject.spriteId = pItemTable.items.get(spawnedObject.containing_item.itemId).spriteId;
            spawnedObject.uObjectDescID = pObjectTable.ObjectIDByItemID(spawnedObject.spriteId);
            // TODO(captainurist): Leaves an object that looks like the artifact but holds no item. Vanilla MM7 does
            // the same.
            spawnedObject.containing_item.Reset();
        }

        spawnedObject.uAttributes = Flags.none();
        spawnedObject.uFacing = 0;
        spawnedObject.vPosition = spawn.position;
        spawnedObject.spell_skill = Mastery.MASTERY_NONE;
        spawnedObject.spell_level = 0;
        spawnedObject.uSpellID = SpellId.SPELL_NONE;
        spawnedObject.spell_target_pid = new Pid();
        spawnedObject.spell_caster_pid = new Pid();
        spawnedObject.timeSinceCreated = new Duration();
        spawnedObject.uSectorID = pIndoor.GetSector(spawn.position);
        spawnedObject.Create(0, 0, 0, 0);
    }

    //----- (0043F515) --------------------------------------------------------
    public static void FindBillboardsLightLevels_BLV() {
        for (int i = 0; i < uNumBillboardsToDraw; ++i) {
            RenderBillboard billboard = pBillboardRenderList[i];
            if (billboard.flags.has(BillboardFlag.BILLBOARD_LIT) ||
                    uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR && billboard.uIndoorSectorID == 0) {
                billboard.dimming_level = 0;
            } else {
                billboard.dimming_level = _43F55F_get_billboard_light_level(billboard, -1);
            }
        }
    }

    /**
     * TODO: looks like this also works for ceilings, reflect in docs?
     *
     * @param pos                           Actor's position.
     * @param sectorId                      Actor's cached sector id. If the cached sector id is no longer valid (e.g.
     *                                      an actor has already moved to another sector), then the new sector id is
     *                                      returned in the result. If the actor moves out of level bounds (this
     *                                      happens), then the returned sector id is 0.
     * @return                              Z coordinate for the floor at (X, Y), {@code -30000} if actor is outside
     *                                      the level boundaries, or {@code -29000} if the position is inside a
     *                                      vertical portal opening between sectors and there is no real floor
     *                                      underneath. The face id is that of the floor face on which the actor is
     *                                      standing, or {@code -1} if actor is outside the level boundaries.
     */
    public static IndoorFloorZ GetIndoorFloorZ(Vec3f pos, int sectorId) {
        if (sectorId != 0) {
            BLVFloorLevel floor = BLV_GetFloorLevel(pos, sectorId);
            int result = (int) floor.z();
            if (result != -30000 && result != -29000 && result <= pos.z() + 50)
                return new IndoorFloorZ(result, sectorId, floor.faceId());
        }

        sectorId = pIndoor.GetSector(pos);
        if (sectorId == 0)
            return new IndoorFloorZ(-30000, 0, -1);

        BLVFloorLevel floor = BLV_GetFloorLevel(pos, sectorId);
        return new IndoorFloorZ(floor.z(), sectorId, floor.faceId());
    }

    /**
     * Same as {@code GetIndoorFloorZ}, but also tries jiggling the party around a bit if the collision point couldn't
     * be found.
     *
     * @see #GetIndoorFloorZ
     * @offset 0x0047272C.
     */
    public static IndoorFloorZ GetApproximateIndoorFloorZ(Vec3f pos) {
        Vec3f[] attempts = {
                pos.plus(new Vec3f(-2, 0, 40)),
                pos.plus(new Vec3f(2, 0, 40)),
                pos.plus(new Vec3f(0, -2, 40)),
                pos.plus(new Vec3f(0, 2, 40)),
                pos.plus(new Vec3f(0, 0, 140))
        };

        IndoorFloorZ result = null;
        for (Vec3f attempt : attempts) {
            // A zero sector id makes GetIndoorFloorZ calculate it from the provided coordinates.
            result = GetIndoorFloorZ(attempt, 0);
            if (result.z() != -30000)
                return result;
        }
        return result; // Return the last result anyway.
    }

    /**
     * @param target                        Vec3f of position to check line of sight to
     * @param from                          Vec3f of position to check line of sight from
     * @return                              True if line of sight clear to target
     */
    //----- (00407A1C) --------------------------------------------------------
    public static boolean Check_LineOfSight(Vec3f target, Vec3f from) {
        int AngleToTarget = TrigLUT.atan2((int) (from.x() - target.x()), (int) (from.y() - target.y()));
        boolean LOS_Obscurred = false;
        boolean LOS_Obscurred2 = false;
        boolean LOS_ObscurredStr = false;

        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
            // check straight point to point
            LOS_ObscurredStr = Check_LOS_Obscurred_Indoors(target, from);

            if (LOS_ObscurredStr) {
                // offset 32 to side and check LOS
                Vec3f targetmod = target.plus(Vec3f.fromPolar(32, AngleToTarget + TrigTableLookup.uIntegerHalfPi, 0));
                Vec3f frommod = from.plus(Vec3f.fromPolar(32, AngleToTarget + TrigTableLookup.uIntegerHalfPi, 0));
                LOS_Obscurred2 = Check_LOS_Obscurred_Indoors(targetmod, frommod);

                if (LOS_Obscurred2) {
                    // offset other side and repeat check
                    targetmod = target.plus(Vec3f.fromPolar(32, AngleToTarget - TrigTableLookup.uIntegerHalfPi, 0));
                    frommod = from.plus(Vec3f.fromPolar(32, AngleToTarget - TrigTableLookup.uIntegerHalfPi, 0));
                    LOS_Obscurred = Check_LOS_Obscurred_Indoors(targetmod, frommod);
                }
            }
        } else if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
            // TODO(pskelton): Need to add check against terrain
            // check straight point to point
            LOS_ObscurredStr = Check_LOS_Obscurred_Outdoors_Bmodels(target, from);

            if (LOS_ObscurredStr) {
                // offset 32 to side and check LOS
                Vec3f targetmod = target.plus(Vec3f.fromPolar(32, AngleToTarget + TrigTableLookup.uIntegerHalfPi, 0));
                Vec3f frommod = from.plus(Vec3f.fromPolar(32, AngleToTarget + TrigTableLookup.uIntegerHalfPi, 0));
                LOS_Obscurred2 = Check_LOS_Obscurred_Outdoors_Bmodels(targetmod, frommod);

                if (LOS_Obscurred2) {
                    // offset other side and repeat check
                    targetmod = target.plus(Vec3f.fromPolar(32, AngleToTarget - TrigTableLookup.uIntegerHalfPi, 0));
                    frommod = from.plus(Vec3f.fromPolar(32, AngleToTarget - TrigTableLookup.uIntegerHalfPi, 0));
                    LOS_Obscurred = Check_LOS_Obscurred_Outdoors_Bmodels(targetmod, frommod);
                }
            }
        }

        boolean result = !LOS_Obscurred2 || !LOS_Obscurred || !LOS_ObscurredStr;
        return result;  // true if LOS clear
    }

    /**
     * @param target                        Vec3f of position to check line of sight to
     * @param from                          Vec3f of position to check line of sight from
     * @return                              True if line of sight obscurred by level geometery
     */
    public static boolean Check_LOS_Obscurred_Indoors(Vec3f target, Vec3f from) {
        Vec3f dir = from.minus(target);
        float dist = dir.length();
        dir = dir.normalized();

        BBoxf bbox = BBoxf.forPoints(from, target);

        for (int sectargetrflip = 0; sectargetrflip < 2; sectargetrflip++) {
            int SectargetrID = 0;
            if (sectargetrflip != 0) {
                SectargetrID = pIndoor.GetSector(target);
            } else {
                SectargetrID = pIndoor.GetSector(from);
            }

            // loop over sector faces
            BLVSector sector = pIndoor.sectors.get(SectargetrID);
            for (int i = 0; i < sector.faceIds.limit(); i++) {
                BLVFace face = pIndoor.faces.get(sector.faceIds.get(i));
                if (face.isPortal() || face.Ethereal())
                    continue;

                // dot product
                float dirDotNormal = dir.dot(face.facePlane.normal());
                boolean FaceIsParallel = FloatUtils.fuzzyIsNull(dirDotNormal);
                if (FaceIsParallel)
                    continue;

                // skip further checks
                if (!bbox.intersects(face.boundingBox))
                    continue;

                float NegFacePlaceDist = -face.facePlane.signedDistanceTo(target);
                // are we on same side of plane
                if (dirDotNormal <= 0) {
                    if (NegFacePlaceDist > 0)
                        continue;
                } else {
                    if (NegFacePlaceDist < 0)
                        continue;
                }

                // TODO(captainurist): what's going on in this check?
                if (Math.abs(NegFacePlaceDist) / 16384.0f <= Math.abs(dirDotNormal)) {
                    float IntersectionDist = NegFacePlaceDist / dirDotNormal;
                    // less than zero means intersection is behind target point
                    // greater than dist means intersection is behind the caster
                    if (IntersectionDist >= 0.0 && IntersectionDist <= dist) {
                        Vec3f pos = target.plus(dir.times(IntersectionDist));
                        if (face.Contains(pos, MapEnums.MODEL_INDOOR))
                            return true;
                    }
                }
            }
        }

        return false;
    }

    /**
     * @param target                        Vec3f of position to check line of sight to
     * @param from                          Vec3f of position to check line of sight from
     * @return                              True if line of sight obscurred by outdoor models
     */
    public static boolean Check_LOS_Obscurred_Outdoors_Bmodels(Vec3f target, Vec3f from) {
        Vec3f dir = from.minus(target);
        float dist = dir.length();
        dir = dir.normalized();

        BBoxf bbox = BBoxf.forPoints(from, target);

        for (BSPModel model : pOutdoor.pBModels) {
            if (CalcDistPointToLine((int) target.x(), (int) target.y(), (int) from.x(), (int) from.y(),
                    (int) model.position.x(), (int) model.position.y()) <= model.boundingRadius + 128) {
                for (int faceId : model.faces) {
                    BLVFace face = pOutdoor.faces.get(faceId);
                    if (face.Ethereal())
                        continue;

                    float dirDotNormal = dir.dot(face.facePlane.normal());
                    boolean FaceIsParallel = FloatUtils.fuzzyIsNull(dirDotNormal);
                    if (FaceIsParallel)
                        continue;

                    // bounds check
                    if (!bbox.intersects(face.boundingBox))
                        continue;

                    // point target plane distacne
                    float NegFacePlaceDist = -face.facePlane.signedDistanceTo(target);

                    // are we on same side of plane
                    if (dirDotNormal <= 0) {
                        // angle obtuse - is target underneath plane
                        if (NegFacePlaceDist > 0)
                            continue;  // can never hit
                    } else {
                        // angle acute - is target above plane
                        if (NegFacePlaceDist < 0)
                            continue;  // can never hit
                    }

                    if (Math.abs(NegFacePlaceDist) / 16384.0f <= Math.abs(dirDotNormal)) {
                        // calc how far along line interesction is
                        float IntersectionDist = NegFacePlaceDist / dirDotNormal;
                        // less than zero means intersection is behind target point
                        // greater than dist means intersection is behind the caster
                        if (IntersectionDist >= 0.0 && IntersectionDist <= dist) {
                            Vec3f pos = target.plus(dir.times(IntersectionDist));
                            if (face.Contains(pos, model.index))
                                return true;
                        }
                    }
                }
            }
        }

        return false;
    }
}
