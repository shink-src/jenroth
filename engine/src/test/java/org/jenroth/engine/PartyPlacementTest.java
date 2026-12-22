package org.jenroth.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_XY_PLANE;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.tables.DecorationTable.pDecorationTable;

import java.nio.IntBuffer;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.data.DecorationData;
import org.jenroth.engine.data.DecorationId;
import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.BLVSector;
import org.jenroth.engine.graphics.IndoorLocation;
import org.jenroth.engine.graphics.LocationFunctions;
import org.jenroth.engine.graphics.PolygonType;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.tables.DecorationTable;
import org.jenroth.library.geometry.BBoxf;
import org.jenroth.library.geometry.PlaneZCalcf;
import org.jenroth.library.geometry.Planef;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;

class PartyPlacementTest {
    private Party _savedParty;

    @BeforeEach
    void buildOneFloorLevel() {
        Engine.engine = new Engine(new GameConfig());
        _savedParty = Party.pParty;
        Party.pParty = new Party();
        LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_INDOOR;
        LocationFunctions.FloorChecksEps = new GameConfig().debug.FloorChecksEps;
        IndoorLocation.pIndoor = new IndoorLocation();

        pIndoor.vertices.addAll(List.of(
                new Vec3f(10, 0, 0), new Vec3f(110, 0, 0), new Vec3f(110, 100, 0), new Vec3f(10, 100, 0)));

        BLVFace floor = new BLVFace();
        floor.vertexIds = new int[] {0, 1, 2, 3};
        floor.textureUs = new short[4];
        floor.textureVs = new short[4];
        floor.attributes = Flags.of(FACE_XY_PLANE);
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
        pLevelDecorations.clear();
        DecorationTable.pDecorationTable = null;
        IndoorLocation.pIndoor = null;
        LocationFunctions.FloorChecksEps = null;
        LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_NULL;
        Party.pParty = _savedParty;
        Engine.engine = null;
    }

    @Test
    void minusOneYawKeepsTheFacingAndTargetsOutsideTheMapAreIgnored() {
        pParty._viewYaw = 100;

        PartyPlacement.placeParty(new PartyPlacement(new Vec3f(60, 50, 10), -1, 5, 7));
        assertEquals(new Vec3f(60, 50, 10), pParty.pos);
        assertEquals(new Vec3f(0, 0, 7), pParty.velocity);
        assertEquals(10, pParty.uFallStartZ);
        assertEquals(100, pParty._viewYaw);
        assertEquals(5, pParty._viewPitch);

        PartyPlacement.placeParty(new PartyPlacement(new Vec3f(600, 50, 10), 200, 0, 0));
        assertEquals(new Vec3f(60, 50, 10), pParty.pos);
        assertEquals(100, pParty._viewYaw);
    }

    @Test
    void startPointsPutThePartyOnTheFloorBelowTheDecoration() {
        DecorationTable.pDecorationTable = new DecorationTable();
        DecorationData northStart = new DecorationData();
        northStart.internalName = "north start";
        pDecorationTable.decorations.add(new DecorationData());
        pDecorationTable.decorations.add(northStart);
        LevelDecoration decoration = new LevelDecoration();
        decoration.uDecorationDescID = DecorationId.of(1);
        decoration.vPosition = new Vec3f(60, 50, 10);
        decoration._yawAngle = 512;
        pLevelDecorations.add(decoration);
        Engine.engine._currentLoadedMapId = MapId.MAP_EMERALD_ISLAND;

        assertEquals(Optional.of(new PartyPlacement(new Vec3f(60, 50, 0), 512, 0, 0)),
                new MapDestination(MapId.MAP_EMERALD_ISLAND, MapStartPoint.MAP_START_POINT_NORTH).resolvePlacement());
    }
}
