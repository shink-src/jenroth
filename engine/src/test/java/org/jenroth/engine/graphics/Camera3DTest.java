package org.jenroth.engine.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.graphics.Camera3D.pCamera3D;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.engine.LevelType;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec3f;

class Camera3DTest {
    private Recti viewport;

    @BeforeEach
    void setUpIndoorCamera() {
        viewport = Viewport.pViewport;
        Viewport.pViewport = new Recti(0, 0, 640, 480);
        LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_INDOOR;
        Camera3D.pCamera3D = new Camera3D();
        look(0);
    }

    @AfterEach
    void restoreGlobals() {
        Viewport.pViewport = viewport;
        LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_NULL;
        Camera3D.pCamera3D = new Camera3D();
    }

    private static void look(int yaw) {
        pCamera3D.CalculateRotations(yaw, 0);
        pCamera3D.CreateViewMatrixAndProjectionScale();
        pCamera3D.BuildViewFrustum();
    }

    private static Vec2f projectWorld(Vec3f pos) {
        return pCamera3D.Project(pCamera3D.ViewTransform(pos));
    }

    @Test
    void positiveYIsLeftAndPositiveZIsUpWhenFacingEast() {
        assertEquals(new Vec2f(320, 240), projectWorld(new Vec3f(100, 0, 0)));
        assertTrue(projectWorld(new Vec3f(100, 10, 0)).x() < 320);
        assertTrue(projectWorld(new Vec3f(100, 0, 10)).y() < 240);
    }

    @Test
    void quarterTurnFacesNorth() {
        look(512);

        Vec2f center = projectWorld(new Vec3f(0, 100, 0));
        assertEquals(320, center.x(), 0.001f);
        assertEquals(240, center.y(), 0.001f);
    }

    @Test
    void frustumRejectsSpheresOutsideTheFieldOfView() {
        assertTrue(Vis.IsSphereInFrustum(new Vec3f(100, 0, 0), 1));
        assertFalse(Vis.IsSphereInFrustum(new Vec3f(-100, 0, 0), 1));
        assertFalse(Vis.IsSphereInFrustum(new Vec3f(100, 70, 0), 1));
        assertTrue(Vis.IsSphereInFrustum(new Vec3f(100, 70, 0), 20));
        assertFalse(Vis.IsSphereInFrustum(new Vec3f(100, 0, 60), 1));
    }
}
