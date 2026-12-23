package org.jenroth.engine.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_XY_PLANE;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.library.geometry.BBoxf;
import org.jenroth.library.geometry.BBoxi;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;

class OutdoorLocationTest {
    @BeforeEach
    void createLocation() {
        pOutdoor = new OutdoorLocation();
        LocationFunctions.FloorChecksEps = new GameConfig().debug.FloorChecksEps;
    }

    @AfterEach
    void restoreGlobals() {
        pOutdoor = null;
        LocationFunctions.FloorChecksEps = null;
    }

    @Test
    void ceilingIsTakenFromModelFacesAboveThePoint() {
        pOutdoor.vertices.addAll(List.of(
                new Vec3f(0, 0, 300), new Vec3f(0, 100, 300), new Vec3f(100, 100, 300), new Vec3f(100, 0, 300)));
        BLVFace ceiling = new BLVFace();
        ceiling.vertexIds = new int[] {0, 1, 2, 3};
        ceiling.attributes = Flags.of(FACE_XY_PLANE);
        ceiling.polygonType = PolygonType.POLYGON_Ceiling;
        ceiling.boundingBox = new BBoxf(0, 100, 0, 100, 300, 300);
        ceiling.faceId = 0;
        pOutdoor.faces.add(ceiling);

        BSPModel model = new BSPModel();
        model.boundingBox = new BBoxi(0, 100, 0, 100, 300, 300);
        model.faces = new int[] {0};
        pOutdoor.pBModels.add(model);

        assertEquals(new OutdoorLocation.CeilingHeight(300, 0), OutdoorLocation.getCeilingHeight(50, 50, 0));
        assertEquals(new OutdoorLocation.CeilingHeight(10000, 0), OutdoorLocation.getCeilingHeight(150, 50, 0));
    }

    @Test
    void discoveredAreaIsFullyRevealedOnlyNearTheParty() {
        pOutdoor.updateDiscoveredArea(new Vec2i(64, 64));

        assertTrue(pOutdoor.isMapCellFullyRevealed(51, 44));
        assertFalse(pOutdoor.isMapCellFullyRevealed(52, 44));
        assertTrue(pOutdoor.isMapCellPartiallyRevealed(52, 44));
        assertTrue(pOutdoor.isMapCellPartiallyRevealed(34, 44));
        assertFalse(pOutdoor.isMapCellPartiallyRevealed(54, 44));
    }
}
