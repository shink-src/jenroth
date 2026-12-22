package org.jenroth.engine.snapshots;

import static org.jenroth.engine.graphics.FaceAttribute.FACE_ANIMATED;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_EVENT_IS_HINT;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.tables.DecorationTable.pDecorationTable;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.tables.ObjectTable.pObjectTable;
import static org.jenroth.engine.tables.TileTable.pTileTable;

import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import org.jenroth.core.time.Time;
import org.jenroth.engine.PersistentVariables;
import org.jenroth.engine.Pid;
import org.jenroth.engine.SaveGame;
import org.jenroth.engine.SaveGameLite;
import org.jenroth.engine.SpawnPoint;
import org.jenroth.engine.data.TileEnumFunctions;
import org.jenroth.engine.data.TileVariant;
import org.jenroth.engine.data.Tileset;
import org.jenroth.engine.graphics.BLVDoor;
import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.BLVFaceExtra;
import org.jenroth.engine.graphics.BLVLight;
import org.jenroth.engine.graphics.BLVMapOutline;
import org.jenroth.engine.graphics.BLVSector;
import org.jenroth.engine.graphics.BSPModel;
import org.jenroth.engine.graphics.BSPNode;
import org.jenroth.engine.graphics.FaceAttribute;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.IndoorLocation;
import org.jenroth.engine.graphics.OutdoorLocation;
import org.jenroth.engine.graphics.OutdoorTerrain;
import org.jenroth.engine.graphics.SpriteFrame;
import org.jenroth.engine.graphics.SpriteFrameTable;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.Chest;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.LevelDecorationFlag;
import org.jenroth.engine.objects.LloydBeacon;
import org.jenroth.engine.objects.SpriteAttribute;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.library.geometry.BBoxi;
import org.jenroth.library.geometry.PlaneZCalcf;
import org.jenroth.library.geometry.Planef;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.geometry.Vec3i;
import org.jenroth.library.image.Pcx;
import org.jenroth.library.snapshots.CommonSnapshots;
import org.jenroth.utility.Flags;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;

/**
 * Conversions between the runtime structures and the contents of whole map and savegame files.
 */
public final class CompositeSnapshots {
    // Face attributes that are derived from map data at load time, they're not stored in map deltas.
    private static final Flags<FaceAttribute> RUNTIME_FACE_ATTRIBUTES = Flags.of(FACE_ANIMATED, FACE_EVENT_IS_HINT);

    private CompositeSnapshots() {}

    //
    // Face geometry.
    //

    static void dropDuplicateFaceVertices(BLVFace face) {
        // First pass - collapse everything that doesn't wrap around.
        int writeIdx = 0;
        for (int readIdx = 0; readIdx < face.vertexIds.length; readIdx++) {
            if (writeIdx > 0 && face.vertexIds[readIdx] == face.vertexIds[writeIdx - 1])
                continue; // AA -> A.
            if (writeIdx > 1 && face.vertexIds[readIdx] == face.vertexIds[writeIdx - 2]) {
                writeIdx--;
                continue; // ABA -> A.
            }
            if (readIdx != writeIdx)
                copyVertex(face, readIdx, writeIdx);
            writeIdx++;
        }

        // Second pass - collapse sequences that wrap around.
        int l = 0;
        int r = writeIdx - 1;
        while (l < r) {
            if (face.vertexIds[l] == face.vertexIds[r]) {
                r--; // A***A -> A***.
            } else if (r - l > 1 && face.vertexIds[l] == face.vertexIds[r - 1]) {
                r -= 2; // A***AB -> A***.
            } else if (r - l > 1 && face.vertexIds[l + 1] == face.vertexIds[r]) {
                l += 2; // BA***A -> ***A.
            } else {
                break; // No new sequences to collapse.
            }
        }

        // Final pass - shift if needed.
        if (l != 0)
            for (int i = l; i <= r; i++)
                copyVertex(face, i, i - l);

        resizeFace(face, r - l + 1);
    }

    private static void copyVertex(BLVFace face, int src, int dst) {
        face.vertexIds[dst] = face.vertexIds[src];
        face.textureUs[dst] = face.textureUs[src];
        face.textureVs[dst] = face.textureVs[src];
    }

    private static void resizeFace(BLVFace face, int size) {
        face.vertexIds = Arrays.copyOf(face.vertexIds, size);
        face.textureUs = Arrays.copyOf(face.textureUs, size);
        face.textureVs = Arrays.copyOf(face.textureVs, size);
    }

    /**
     * @param face                          Face to compute the normal of.
     * @param vertices                      Vertex positions, indexed by {@code face.vertexIds}.
     * @return                              Unit normal of the face, or {@code null} if the face has no area.
     */
    private static Vec3f faceNormal(BLVFace face, List<Vec3f> vertices) {
        // Compute the normal from the first non-degenerate edge pair.
        Vec3f normal = new Vec3f();
        for (int i = 0; i < face.vertexIds.length; i++) {
            normal = cornerCross(face, vertices, i);
            if (normal.lengthSqr() > 1e-12f)
                break;
        }

        if (normal.lengthSqr() <= 1e-12f)
            return null;

        // TODO(captainurist): just use Newell's method for everything & retrace.
        // For non-planar polygons a single edge pair can give a wrong normal. Check against the Newell's method
        // normal (sum of all cross products) and use it instead if the two disagree.
        Vec3f sumNormal = new Vec3f();
        for (int i = 0; i < face.vertexIds.length; i++)
            sumNormal = sumNormal.plus(cornerCross(face, vertices, i));
        if (normal.dot(sumNormal) <= 0)
            normal = sumNormal;

        return normal.dividedBy(normal.length());
    }

    private static Vec3f cornerCross(BLVFace face, List<Vec3f> vertices, int i) {
        Vec3f v0 = vertices.get(face.vertexIds[i]);
        Vec3f v1 = vertices.get(face.vertexIds[(i + 1) % face.vertexIds.length]);
        Vec3f v2 = vertices.get(face.vertexIds[(i + 2) % face.vertexIds.length]);
        return v1.minus(v0).cross(v2.minus(v1));
    }

    /**
     * Recomputes the plane of a face from its vertices, and collapses the face to two vertices if it has no area.
     *
     * @param face                          Face to repair.
     * @param vertices                      Vertex positions, indexed by {@code face.vertexIds}.
     * @param closedVertices                Vertex positions with every door closed, empty for outdoor models, which
     *                                      have no doors. A face with no area in {@code vertices} but some here is
     *                                      stretched by a door, and takes its normal from here instead of being
     *                                      collapsed.
     */
    static void repairFaceNormal(BLVFace face, List<Vec3f> vertices, List<Vec3f> closedVertices) {
        if (face.vertexIds.length < 3)
            return;

        Vec3f normal = faceNormal(face, vertices);
        if (normal == null && !closedVertices.isEmpty())
            normal = faceNormal(face, closedVertices);

        if (normal == null) {
            // TODO(captainurist): drop such faces instead, ids are referenced from sectors, doors, the bsp tree
            //                     and saves.
            resizeFace(face, 2);
            return;
        }

        face.facePlane = new Planef(normal, -normal.dot(vertices.get(face.vertexIds[0])));
        face.zCalc = PlaneZCalcf.of(face.facePlane);
    }

    private static void updateHintAttribute(BLVFace face) {
        if (face.eventId != 0)
            face.attributes = face.attributes.with(FACE_EVENT_IS_HINT, face.hasHintOnlyEvent());
    }

    //
    // Indoor maps.
    //

    public static void reconstruct(IndoorLocation_MM7 src, IndoorLocation dst) {
        CommonSnapshots.reconstruct(src.vertices, dst.vertices, EntitySnapshots::reconstructVec3f);
        CommonSnapshots.reconstruct(src.faces, dst.faces, BLVFace::new, EntitySnapshots::reconstruct);

        short[] faceData = src.faceData;
        for (int i = 0, j = 0; i < dst.faces.size(); ++i) {
            int vertexCount = src.faces.get(i).numVertices;
            BLVFace face = dst.faces.get(i);

            int stride = vertexCount + 1; // Each array has a closing vertex in the source data.
            int end = j + 6 * stride;
            if (end > faceData.length)
                throw new OeException("BLV face data overflow: offset {} exceeds size {}", end, faceData.length);

            face.vertexIds = new int[vertexCount];
            for (int k = 0; k < vertexCount; k++)
                face.vertexIds[k] = faceData[j + k];

            // The pXInterceptDisplacements, pYInterceptDisplacements and pZInterceptDisplacements arrays are skipped.
            face.textureUs = Arrays.copyOfRange(faceData, j + 4 * stride, j + 4 * stride + vertexCount);
            face.textureVs = Arrays.copyOfRange(faceData, j + 5 * stride, j + 5 * stride + vertexCount);
            j = end;
        }

        for (BLVFace face : dst.faces)
            dropDuplicateFaceVertices(face);

        for (int i = 0; i < dst.faces.size(); ++i)
            dst.faces.get(i).SetTexture(CommonSnapshots.reconstruct(src.faceTextures.get(i)));

        // additionalBitmapId is unused for some reason, so faceExtraTextures are ignored.
        List<BLVFaceExtra> faceExtras = new ArrayList<>();
        CommonSnapshots.reconstruct(src.faceExtras, faceExtras, BLVFaceExtra::new, EntitySnapshots::reconstruct);
        for (BLVFaceExtra extra : faceExtras)
            extra.additionalBitmapId = -1;

        for (int i = 0; i < dst.faces.size(); ++i) {
            BLVFace face = dst.faces.get(i);
            BLVFaceExtra extra = faceExtras.get(src.faces.get(i).faceExtraId);
            face.faceId = extra.faceId;
            face.additionalBitmapId = extra.additionalBitmapId;
            face.textureDeltaU = extra.textureDeltaU;
            face.textureDeltaV = extra.textureDeltaV;
            face.cogNumber = extra.cogNumber;
            face.eventId = extra.eventId;
            updateHintAttribute(face);
        }

        CommonSnapshots.reconstruct(src.sectors, dst.sectors, BLVSector::new, EntitySnapshots::reconstruct);
        dst.sectorData = src.sectorData.clone();
        reconstructSectorSpans(src.sectors, dst.sectors, dst.sectorData);
        dst.sectorLightData = src.sectorLightData.clone();
        reconstructSectorLightSpans(src.sectors, dst.sectors, dst.sectorLightData);

        reconstructDecorations(src.decorations, src.decorationNames);

        CommonSnapshots.reconstruct(src.lights, dst.lights, BLVLight::new, EntitySnapshots::reconstruct);
        CommonSnapshots.reconstruct(src.bspNodes, dst.nodes, BSPNode::new, EntitySnapshots::reconstruct);
        CommonSnapshots.reconstruct(src.spawnPoints, dst.pSpawnPoints, SpawnPoint::new, EntitySnapshots::reconstruct);
        CommonSnapshots.reconstruct(src.mapOutlines, dst.mapOutlines, BLVMapOutline::new,
                EntitySnapshots::reconstruct);
    }

    private static void reconstructDecorations(List<LevelDecoration_MM7> src, List<byte[]> names) {
        CommonSnapshots.reconstruct(src, pLevelDecorations, LevelDecoration::new, EntitySnapshots::reconstruct);
        for (int i = 0; i < pLevelDecorations.size(); ++i)
            pLevelDecorations.get(i).uDecorationDescID =
                    pDecorationTable.decorationId(CommonSnapshots.reconstruct(names.get(i)));
    }

    static void reconstructSectorSpans(List<BLVSector_MM7> src, List<BLVSector> dst, int[] sectorData) {
        for (int i = 0, j = 0; i < dst.size(); ++i) {
            BLVSector dstSector = dst.get(i);
            BLVSector_MM7 srcSector = src.get(i);

            // Fluids, cogs and markers are not used in OE, their ids are skipped.
            int end = j + srcSector.numFloors + srcSector.numWalls + srcSector.numCeilings + srcSector.numFluids
                    + srcSector.numPortals + srcSector.numFaces + srcSector.numCogs + srcSector.numDecorations
                    + srcSector.numMarkers;
            if (end > sectorData.length)
                throw new OeException("BLV sector data overflow: offset {} exceeds size {}", end, sectorData.length);

            dstSector.floorIds = span(sectorData, j, srcSector.numFloors);
            j += srcSector.numFloors;
            dstSector.wallIds = span(sectorData, j, srcSector.numWalls);
            j += srcSector.numWalls;
            dstSector.ceilingIds = span(sectorData, j, srcSector.numCeilings);
            j += srcSector.numCeilings + srcSector.numFluids;
            dstSector.portalIds = span(sectorData, j, srcSector.numPortals);
            j += srcSector.numPortals;
            dstSector.faceIds = span(sectorData, j, srcSector.numFaces);
            dstSector.nonBspFaceIds = span(sectorData, j, srcSector.numNonBspFaces);
            j += srcSector.numFaces + srcSector.numCogs;
            dstSector.decorationIds = span(sectorData, j, srcSector.numDecorations);
            j = end;
        }
    }

    static void reconstructSectorLightSpans(List<BLVSector_MM7> src, List<BLVSector> dst, int[] sectorLightData) {
        for (int i = 0, j = 0; i < dst.size(); ++i) {
            int count = src.get(i).numLights;
            if (j + count > sectorLightData.length)
                throw new OeException("BLV sector light data overflow: offset {} exceeds size {}", j + count,
                        sectorLightData.length);
            dst.get(i).lightIds = span(sectorLightData, j, count);
            j += count;
        }
    }

    private static IntBuffer span(int[] data, int offset, int size) {
        return IntBuffer.wrap(data, offset, size).slice();
    }

    public static void snapshot(IndoorLocation src, IndoorDelta_MM7 dst, PersistentVariables variables) {
        EntitySnapshots.snapshot(src.dlv, dst.header.info);
        dst.header.totalFacesCount = src.faces.size();
        dst.header.bmodelCount = 0;
        dst.header.decorationCount = pLevelDecorations.size();

        System.arraycopy(src._visible_outlines, 0, dst.visibleOutlines, 0, dst.visibleOutlines.length);

        dst.faceAttributes = snapshotFaceAttributes(src.faces);
        dst.decorationFlags = snapshotDecorationFlags();

        // TODO(captainurist): vanilla MM7 only allocated memory for 500 actors, 1000 sprite objects, and 20 chests at
        //                     runtime. We should either cap these or fail gracefully on save to maintain
        //                     compatibility.
        snapshotObjects(dst.actors, dst.spriteObjects, dst.chests);
        CommonSnapshots.snapshot(src.doors, dst.doors, BLVDoor_MM7::new, EntitySnapshots::snapshot);
        dst.doorsData = src.doorsData.clone();
        EntitySnapshots.snapshot(variables, dst.eventVariables);
        dst.weather = new MapWeather_MM7(); // Indoor maps have no weather.
        dst.lastVisitTime = src.lastVisitTime.ticks();
    }

    public static void reconstruct(IndoorDelta_MM7 src, IndoorLocation dst, PersistentVariables variables) {
        EntitySnapshots.reconstruct(src.header.info, dst.dlv); // XXX
        System.arraycopy(src.visibleOutlines, 0, dst._visible_outlines, 0, dst._visible_outlines.length);

        for (int i = 0; i < dst.mapOutlines.size(); ++i) {
            BLVMapOutline outline = dst.mapOutlines.get(i);
            if (((1 << (7 - i % 8)) & dst._visible_outlines[i / 8]) != 0)
                outline.uFlags |= 1;
        }

        reconstructFaceAttributes(src.faceAttributes, dst.faces);
        reconstructDecorationFlags(src.decorationFlags);
        reconstructObjects(src.actors, src.spriteObjects);

        for (SpriteObject object : SpriteObject.pSpriteObjects) {
            if (object.containing_item.itemId != ItemId.ITEM_NULL
                    && !object.uAttributes.has(SpriteAttribute.SPRITE_MISSILE)) {
                object.spriteId = pItemTable.items.get(object.containing_item.itemId).spriteId;
                object.uObjectDescID = pObjectTable.ObjectIDByItemID(object.spriteId);
            }
        }

        reconstructChests(src.chests);

        CommonSnapshots.reconstruct(src.doors, dst.doors, BLVDoor::new, EntitySnapshots::reconstruct);
        dst.doorsData = src.doorsData.clone();
        reconstructDoorSpans(dst.doors, dst.doorsData);

        for (BLVDoor door : dst.doors) {
            for (int j = 0; j < door.numFaces; ++j) {
                BLVFace face = dst.faces.get(door.pFaceIDs.get(j));
                door.pDeltaUs.put(j, face.textureDeltaU);
                door.pDeltaVs.put(j, face.textureDeltaV);
            }
        }

        List<Vec3f> closedVertices = new ArrayList<>();
        if (!dst.doors.isEmpty()) {
            closedVertices.addAll(dst.vertices);
            for (BLVDoor door : dst.doors)
                for (int i = 0; i < door.numVertices; ++i)
                    closedVertices.set(door.pVertexIDs.get(i),
                            door.direction.times(door.moveLength).plus(door.offsets.get(i)));
        }

        for (BLVFace face : dst.faces)
            repairFaceNormal(face, dst.vertices, closedVertices);

        EntitySnapshots.reconstruct(src.eventVariables, variables);
        dst.lastVisitTime = Time.fromTicks(src.lastVisitTime);
    }

    /** Sets up the data spans and the vertex offsets of every door, the data of all doors is stored contiguously. */
    static void reconstructDoorSpans(List<BLVDoor> doors, short[] doorsData) {
        int j = 0;
        for (BLVDoor door : doors) {
            int end = j + door.numVertices + 3 * door.numFaces + door.numSectors + 3 * door.numOffsets;
            if (end > doorsData.length)
                throw new OeException("BLV door data overflow: offset {} exceeds size {}", end, doorsData.length);

            door.pVertexIDs = span(doorsData, j, door.numVertices);
            j += door.numVertices;
            door.pFaceIDs = span(doorsData, j, door.numFaces);
            j += door.numFaces;
            door.pSectorIDs = span(doorsData, j, door.numSectors);
            j += door.numSectors;
            door.pDeltaUs = span(doorsData, j, door.numFaces);
            j += door.numFaces;
            door.pDeltaVs = span(doorsData, j, door.numFaces);
            j += door.numFaces;

            door.offsets = new ArrayList<>(door.numOffsets);
            for (int k = 0; k < door.numOffsets; ++k)
                door.offsets.add(new Vec3f(doorsData[j + k], doorsData[j + door.numOffsets + k],
                        doorsData[j + 2 * door.numOffsets + k]));
            j = end;
        }
    }

    private static ShortBuffer span(short[] data, int offset, int size) {
        return ShortBuffer.wrap(data, offset, size).slice();
    }

    //
    // Outdoor maps.
    //

    public static void reconstruct(BSPModelData_MM7 srcData, BSPModelExtras_MM7 srcExtras, BSPModel dst,
                                   List<Vec3f> locationVertices, List<BLVFace> locationFaces) {
        // dst.index is set externally.
        dst.position = srcData.position.toFloat();
        dst.boundingBox = new BBoxi(srcData.minX, srcData.maxX, srcData.minY, srcData.maxY, srcData.minZ,
                srcData.maxZ);
        dst.boundingCenter = srcData.boundingCenter.toFloat();
        dst.boundingRadius = srcData.boundingRadius;

        int vertexOffset = locationVertices.size();
        for (Vec3i vertex : srcExtras.vertices)
            locationVertices.add(vertex.toFloat());

        int faceOffset = locationFaces.size();
        for (int i = 0; i < srcExtras.faces.size(); i++) {
            BLVFace face = new BLVFace();
            EntitySnapshots.reconstruct(srcExtras.faces.get(i), face, faceOffset + i);
            for (int k = 0; k < face.vertexIds.length; k++)
                face.vertexIds[k] += vertexOffset;
            locationFaces.add(face);
        }
        List<BLVFace> faces = locationFaces.subList(faceOffset, locationFaces.size());

        for (BLVFace face : faces) {
            dropDuplicateFaceVertices(face);
            repairFaceNormal(face, locationVertices, List.of());
        }

        CommonSnapshots.reconstruct(srcExtras.bspNodes, dst.nodes, BSPNode::new, EntitySnapshots::reconstruct);

        for (int i = 0; i < faces.size(); ++i) {
            faces.get(i).SetTexture(CommonSnapshots.reconstruct(srcExtras.faceTextures.get(i)));
            updateHintAttribute(faces.get(i));
        }

        dst.faces = IntStream.range(faceOffset, faceOffset + faces.size()).toArray();
    }

    static int mapToGlobalTileId(int[] baseIds, int localTileId) {
        // Tiles in tilemap:
        // [0..90) are mapped as-is, but seem to be mostly invalid. Only global tile ids [1..12] are valid (all are
        //         dirt), the rest are "pending", effectively invalid.
        // [90..126) map to tileset #1.
        // [126..162) map to tileset #2.
        // [162..198) map to tileset #3.
        // [198..234) map to tileset #4 (road).
        // [234..255) are invalid.
        if (localTileId < 90)
            return localTileId;

        if (localTileId >= 234)
            return 0;

        int tilesetIndex = (localTileId - 90) / 36;
        int tilesetOffset = (localTileId - 90) % 36;
        return baseIds[tilesetIndex] + tilesetOffset;
    }

    public static void reconstruct(OutdoorLocation_MM7 src, OutdoorTerrain dst) {
        Tileset[] tilesets = dst.tilesets();
        int[] baseTileIds = new int[4];
        for (int i = 0; i < 4; i++) {
            tilesets[i] = EnumSnapshots.reconstruct(src.tileTypes[i].tileset);
            baseTileIds[i] = pTileTable.tileId(tilesets[i], TileEnumFunctions.isRoad(tilesets[i])
                    ? TileVariant.TILE_VARIANT_ROAD_N_S_E_W : TileVariant.TILE_VARIANT_BASE1);
        }

        for (int y = 0; y < 128; y++)
            for (int x = 0; x < 128; x++)
                dst.heightMap().set(x, y, src.heightMap[y * 128 + x]);

        short[][] originalTileMap = dst.originalTileMap();
        for (int y = 0; y < 127; y++)
            for (int x = 0; x < 127; x++)
                originalTileMap[y][x] = (short) mapToGlobalTileId(baseTileIds, src.tileMap[y * 128 + x]);

        dst.recalculateNormals();

        // Transition tiles are patched into the tile map by OutdoorTerrain.changeSeason().
        short[][] tileMap = dst.tileMap();
        for (int y = 0; y < 127; y++)
            System.arraycopy(originalTileMap[y], 0, tileMap[y], 0, 127);
    }

    public static void reconstruct(OutdoorLocation_MM7 src, OutdoorLocation dst) {
        dst.sky_texture_filename = CommonSnapshots.reconstruct(src.skyTexture);
        reconstruct(src, dst.pTerrain);

        dst.pBModels.clear();
        dst.vertices.clear();
        dst.faces.clear();
        for (int i = 0; i < src.models.size(); i++) {
            BSPModel model = new BSPModel();
            model.index = i;
            dst.pBModels.add(model);
            reconstruct(src.models.get(i), src.modelExtras.get(i), model, dst.vertices, dst.faces);

            // Recalculate bounding spheres, the ones stored in data files are borked.
            model.boundingCenter = model.boundingBox.center().toFloat();
            model.boundingRadius = model.boundingBox.size().toFloat().length() / 2.0f;
        }

        reconstructDecorations(src.decorations, src.decorationNames);

        dst.pFaceIDLIST.clear();
        for (int packed : src.decorationPidList)
            dst.pFaceIDLIST.add(Pid.fromPacked(packed));
        System.arraycopy(src.decorationMap, 0, dst.pOMAP, 0, dst.pOMAP.length);
        CommonSnapshots.reconstruct(src.spawnPoints, dst.pSpawnPoints, SpawnPoint::new, EntitySnapshots::reconstruct);
    }

    public static void snapshot(OutdoorLocation src, OutdoorDelta_MM7 dst, PersistentVariables variables) {
        EntitySnapshots.snapshot(src.ddm, dst.header.info);
        dst.header.totalFacesCount = src.faces.size();
        dst.header.bmodelCount = src.pBModels.size();
        dst.header.decorationCount = pLevelDecorations.size();

        snapshotCells(src.uFullyRevealedCellOnMap, dst.fullyRevealedCells);
        snapshotCells(src.uPartiallyRevealedCellOnMap, dst.partiallyRevealedCells);

        dst.faceAttributes = snapshotFaceAttributes(src.faces);
        dst.decorationFlags = snapshotDecorationFlags();

        // TODO(captainurist): vanilla MM7 only allocated memory for 500 actors, 1000 sprite objects, and 20 chests at
        //                     runtime. We should either cap these or fail gracefully on save to maintain
        //                     compatibility.
        snapshotObjects(dst.actors, dst.spriteObjects, dst.chests);
        EntitySnapshots.snapshot(variables, dst.eventVariables);
        EntitySnapshots.snapshot(src.weather, dst.weather);
        dst.lastVisitTime = src.lastVisitTime.ticks();
    }

    public static void reconstruct(OutdoorDelta_MM7 src, OutdoorLocation dst, PersistentVariables variables) {
        EntitySnapshots.reconstruct(src.header.info, dst.ddm);
        reconstructCells(src.fullyRevealedCells, dst.uFullyRevealedCellOnMap);
        reconstructCells(src.partiallyRevealedCells, dst.uPartiallyRevealedCellOnMap);

        reconstructFaceAttributes(src.faceAttributes, dst.faces);
        reconstructDecorationFlags(src.decorationFlags);
        reconstructObjects(src.actors, src.spriteObjects);
        reconstructChests(src.chests);

        EntitySnapshots.reconstruct(src.eventVariables, variables);
        EntitySnapshots.reconstruct(src.weather, dst.weather);
        dst.lastVisitTime = Time.fromTicks(src.lastVisitTime);
    }

    private static void snapshotCells(byte[][] src, int[][] dst) {
        for (int i = 0; i < src.length; i++)
            for (int j = 0; j < src[i].length; j++)
                dst[i][j] = src[i][j] & 0xFF;
    }

    private static void reconstructCells(int[][] src, byte[][] dst) {
        for (int i = 0; i < dst.length; i++)
            for (int j = 0; j < dst[i].length; j++)
                dst[i][j] = (byte) src[i][j];
    }

    //
    // Map state shared by indoor and outdoor maps.
    //

    private static int[] snapshotFaceAttributes(List<BLVFace> faces) {
        return faces.stream().mapToInt(face -> face.attributes.without(RUNTIME_FACE_ATTRIBUTES).value()).toArray();
    }

    // Not all of the attributes need to be restored.
    private static void reconstructFaceAttributes(int[] src, List<BLVFace> faces) {
        for (int i = 0; i < faces.size(); i++) {
            BLVFace face = faces.get(i);
            face.attributes = face.attributes.and(RUNTIME_FACE_ATTRIBUTES)
                    .with(Flags.<FaceAttribute>fromValue(src[i]).without(RUNTIME_FACE_ATTRIBUTES));
        }
    }

    private static int[] snapshotDecorationFlags() {
        return pLevelDecorations.stream().mapToInt(decoration -> decoration.uFlags.value()).toArray();
    }

    private static void reconstructDecorationFlags(int[] src) {
        for (int i = 0; i < pLevelDecorations.size(); ++i)
            pLevelDecorations.get(i).uFlags = Flags.<LevelDecorationFlag>fromValue(src[i]);
    }

    private static void snapshotObjects(List<Actor_MM7> actors, List<SpriteObject_MM7> spriteObjects,
                                        List<Chest_MM7> chests) {
        CommonSnapshots.snapshot(Actor.pActors, actors, Actor_MM7::new, EntitySnapshots::snapshot);
        CommonSnapshots.snapshot(SpriteObject.pSpriteObjects, spriteObjects, SpriteObject_MM7::new,
                EntitySnapshots::snapshot);
        CommonSnapshots.snapshot(Chest.vChests, chests, Chest_MM7::new, EntitySnapshots::snapshot);
    }

    private static void reconstructObjects(List<Actor_MM7> actors, List<SpriteObject_MM7> spriteObjects) {
        CommonSnapshots.reconstruct(actors, Actor.pActors, Actor::new, EntitySnapshots::reconstruct);
        Actor.nextActorReuseScanStart = 0;
        for (int i = 0; i < Actor.pActors.size(); i++)
            Actor.pActors.get(i).id = i;

        CommonSnapshots.reconstruct(spriteObjects, SpriteObject.pSpriteObjects, SpriteObject::new,
                EntitySnapshots::reconstruct);
    }

    private static void reconstructChests(List<Chest_MM7> chests) {
        Chest.vChests.clear();
        for (int i = 0; i < chests.size(); ++i) {
            Chest chest = new Chest();
            EntitySnapshots.reconstruct(chests.get(i), chest, i);
            Chest.vChests.add(chest);
        }
    }

    //
    // Savegames.
    //

    public static void snapshot(SaveGame src, SaveGame_MM7 dst) {
        EntitySnapshots.snapshot(src.header, dst.header);
        EntitySnapshots.snapshot(src.party, dst.party);
        EntitySnapshots.snapshot(src.eventTimer, dst.eventTimer);
        EntitySnapshots.snapshot(src.overlays, dst.overlays);
        CommonSnapshots.snapshot(src.npcData, dst.npcData, EntitySnapshots::snapshot);
        System.arraycopy(src.npcGroups, 0, dst.npcGroups, 0, dst.npcGroups.length);

        // Share map deltas.
        dst.mapDeltas.clear();
        src.mapDeltas.forEach((name, delta) -> dst.mapDeltas.put(name, Blob.share(delta)));

        // Encode Lloyd's Beacon images from party.
        dst.lloydImages.clear();
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 5; j++) {
                LloydBeacon beacon = src.party.pCharacters[i].vBeacons[j];
                if (beacon != null && beacon.uBeaconTime.isValid() && beacon.image != null)
                    dst.lloydImages.put(new SaveGame_MM7.BeaconKey(i, j), Pcx.encode(beacon.image.rgba()));
            }
        }

        dst.thumbnail = Blob.share(src.thumbnail);
    }

    public static void reconstruct(SaveGame_MM7 src, SaveGame dst) {
        EntitySnapshots.reconstruct(src.header, dst.header);
        EntitySnapshots.reconstruct(src.party, dst.party);
        EntitySnapshots.reconstruct(src.eventTimer, dst.eventTimer);
        EntitySnapshots.reconstruct(src.overlays, dst.overlays);
        CommonSnapshots.reconstruct(src.npcData, dst.npcData, EntitySnapshots::reconstruct);
        System.arraycopy(src.npcGroups, 0, dst.npcGroups, 0, dst.npcGroups.length);

        // Share map deltas.
        dst.mapDeltas.clear();
        src.mapDeltas.forEach((name, delta) -> dst.mapDeltas.put(name, Blob.share(delta)));

        // Decode Lloyd's Beacon images into party.
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 5; j++) {
                LloydBeacon beacon = dst.party.pCharacters[i].vBeacons[j];
                if (beacon == null)
                    continue;
                Blob image = src.lloydImages.get(new SaveGame_MM7.BeaconKey(i, j));
                if (image == null)
                    throw new OeException("Savegame has no image for beacon {} of character {}", j, i);
                beacon.image = GraphicsImage.Create(Pcx.decode(image));
            }
        }

        dst.thumbnail = Blob.share(src.thumbnail);
    }

    public static void reconstruct(SaveGameLite_MM7 src, SaveGameLite dst) {
        EntitySnapshots.reconstruct(src.header, dst.header);
        dst.thumbnail = Blob.share(src.thumbnail);
    }

    //
    // Tables.
    //

    public static void reconstruct(SpriteFrameTable_MM7 src, SpriteFrameTable dst) {
        CommonSnapshots.reconstruct(src.frames, dst.pSpriteSFrames, SpriteFrame::new, EntitySnapshots::reconstruct);
        dst.pSpriteEFrames.clear();
        for (int eframe : src.eframes)
            dst.pSpriteEFrames.add(eframe);
    }
}
