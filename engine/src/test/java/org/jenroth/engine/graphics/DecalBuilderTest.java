package org.jenroth.engine.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.library.color.ColorTable.colorTable;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.library.geometry.BBoxf;
import org.jenroth.library.geometry.Planef;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;

class DecalBuilderTest {
    private static final Planef FLOOR = new Planef(new Vec3f(0, 0, 1), 0);

    private static RenderVertexSoft[] squareFloor() {
        List<Vec3f> corners = List.of(
                new Vec3f(0, 0, 0), new Vec3f(100, 0, 0), new Vec3f(100, 100, 0), new Vec3f(0, 100, 0));
        return corners.stream().map(corner -> {
            RenderVertexSoft vertex = new RenderVertexSoft();
            vertex.vWorldPosition = corner;
            return vertex;
        }).toArray(RenderVertexSoft[]::new);
    }

    @Test
    void splatOnTheEdgeOfAFaceIsClippedToTheFace() {
        BLVFace face = new BLVFace();
        face.facePlane = FLOOR;
        face.boundingBox = new BBoxf(0, 100, 0, 100, 0, 0);

        DecalBuilder builder = new DecalBuilder();
        builder.reset(false);
        builder.addBloodsplat(new Vec3f(0, 50, 0), colorTable.Red, 20);
        builder.addBloodsplat(new Vec3f(500, 500, 0), colorTable.Red, 20);

        builder.applyBloodsplatDecalsToFace(face);
        builder.buildAndApplyDecals(31, Flags.none(), FLOOR, 4, squareFloor(), (byte) 0, 0);

        assertEquals(1, builder.DecalsCount);
        Decal decal = builder.Decals[0];
        float doubleArea = 0;
        for (int i = 0; i < decal.uNumVertices; i++) {
            Vec3f current = decal.pVertices[i].vWorldPosition;
            Vec3f next = decal.pVertices[(i + 1) % decal.uNumVertices].vWorldPosition;
            doubleArea += current.x() * next.y() - next.x() * current.y();
            assertTrue(current.x() >= -0.01f, () -> "Vertex outside of the face: " + current);
        }
        assertEquals(800, Math.abs(doubleArea) / 2, 1);
        builder.reset(false);
    }
}
