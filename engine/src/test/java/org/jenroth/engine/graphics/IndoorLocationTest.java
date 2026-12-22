package org.jenroth.engine.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_TexAlignLeft;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_XY_PLANE;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;

import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.core.time.Duration;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.MapEnums;
import org.jenroth.library.geometry.BBoxf;
import org.jenroth.library.geometry.PlaneZCalcf;
import org.jenroth.library.geometry.Planef;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;

class IndoorLocationTest {
    private BLVFace floor;

    @BeforeEach
    void buildOneFloorLevel() {
        pIndoor = new IndoorLocation();
        LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_INDOOR;
        LocationFunctions.FloorChecksEps = new GameConfig().debug.FloorChecksEps;

        pIndoor.vertices.addAll(List.of(
                new Vec3f(10, 0, 0), new Vec3f(110, 0, 0), new Vec3f(110, 100, 0), new Vec3f(10, 100, 0)));

        floor = new BLVFace();
        floor.vertexIds = new int[] {0, 1, 2, 3};
        floor.textureUs = new short[4];
        floor.textureVs = new short[4];
        floor.attributes = Flags.of(FACE_XY_PLANE, FACE_TexAlignLeft);
        floor.polygonType = PolygonType.POLYGON_Floor;
        floor.facePlane = new Planef(new Vec3f(0, 0, 1), 0);
        floor.zCalc = PlaneZCalcf.of(floor.facePlane);
        floor.boundingBox = new BBoxf(10, 110, 0, 100, 0, 0);
        floor.sectorId = 1;
        pIndoor.faces.add(floor);

        BLVSector sector = new BLVSector();
        sector.floorIds = IntBuffer.wrap(new int[] {0});
        sector.boundingBox = new BBoxf(10, 110, 0, 100, 0, 200);
        pIndoor.sectors.add(new BLVSector());
        pIndoor.sectors.add(sector);
    }

    @AfterEach
    void restoreGlobals() {
        pIndoor = null;
        LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_NULL;
        LocationFunctions.FloorChecksEps = null;
    }

    @Test
    void faceContainsPointsWithinSlackOfItsEdges() {
        assertTrue(floor.Contains(new Vec3f(60, 50, 0), MapEnums.MODEL_INDOOR));
        assertFalse(floor.Contains(new Vec3f(113, 50, 0), MapEnums.MODEL_INDOOR));
        assertTrue(floor.Contains(new Vec3f(113, 50, 0), MapEnums.MODEL_INDOOR, 5));
    }

    @Test
    void floorQueryFindsTheSectorFromThePosition() {
        assertEquals(new IndoorLocation.IndoorFloorZ(0, 1, 0),
                IndoorLocation.GetIndoorFloorZ(new Vec3f(60, 50, 10), 0));
        assertEquals(new IndoorLocation.IndoorFloorZ(-30000, 0, -1),
                IndoorLocation.GetIndoorFloorZ(new Vec3f(600, 50, 10), 0));
    }

    @Test
    void closingDoorMovesItsFacesAndReversesFromTheSamePosition() {
        BLVDoor door = new BLVDoor();
        door.doorId = 7;
        door.state = DoorState.DOOR_CLOSING;
        door.timeSinceTriggered = Duration.fromRealtimeMilliseconds(500);
        door.direction = new Vec3f(0, 0, 1);
        door.moveLength = 200;
        door.openSpeed = 50;
        door.closeSpeed = 100;
        door.pVertexIDs = ShortBuffer.wrap(new short[] {0, 1, 2, 3});
        door.pFaceIDs = ShortBuffer.wrap(new short[] {0});
        door.offsets = List.copyOf(pIndoor.vertices);
        door.numVertices = 4;
        door.numFaces = 1;
        pIndoor.doors.add(door);

        IndoorLocation.BLV_InitialiseDoors();

        assertEquals(new Vec3f(10, 0, 50), pIndoor.vertices.get(0));
        assertEquals(50, floor.zCalc.calculate(60, 50));
        assertEquals(110, floor.textureUs[1]);
        assertEquals(-10, floor.textureDeltaU);

        IndoorLocation.switchDoorAnimation(7, DoorAction.DOOR_ACTION_OPEN);
        assertEquals(DoorState.DOOR_OPENING, door.state);
        IndoorLocation.BLV_InitialiseDoors();

        assertEquals(new Vec3f(10, 0, 50), pIndoor.vertices.get(0));
    }
}
