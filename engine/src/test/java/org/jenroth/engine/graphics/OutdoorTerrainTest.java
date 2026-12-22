package org.jenroth.engine.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;

class OutdoorTerrainTest {
    @Test
    void worldToGridTruncatesTowardsNegativeInfinity() {
        assertEquals(new Vec2i(63, 63), OutdoorTerrain.worldToGrid(new Vec3f(-0.5f, 0.5f, 0)));
        assertEquals(new Vec2i(62, 65), OutdoorTerrain.worldToGrid(new Vec3f(-880, -880, 0)));
    }

    @Test
    void slopedCellIsSplitIntoTwoTriangles() {
        // The north-east corner of the cell at the center of the map is raised.
        OutdoorTerrain terrain = new OutdoorTerrain();
        terrain.heightMap().set(65, 64, 20);
        terrain.recalculateNormals();

        Vec3f upperRight = new Vec3f(384, -128, 0);
        Vec3f lowerLeft = new Vec3f(128, -384, 0);

        assertEquals(320, terrain.heightByPos(upperRight));
        assertEquals(0, terrain.heightByPos(lowerLeft));

        Vec3f slopeNormal = new Vec3f(-1.25f, -1.25f, 1).normalized();
        Vec3f normal = terrain.normalByPos(upperRight);
        assertEquals(slopeNormal.x(), normal.x(), 1e-5f);
        assertEquals(slopeNormal.y(), normal.y(), 1e-5f);
        assertEquals(slopeNormal.z(), normal.z(), 1e-5f);
        assertEquals(new Vec3f(0, 0, 1), terrain.normalByPos(lowerLeft));

        assertTrue(terrain.isSlopeTooHighByPos(upperRight));
        assertFalse(terrain.isSlopeTooHighByPos(lowerLeft));
    }
}
