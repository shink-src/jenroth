package org.jenroth.engine.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.graphics.Collisions.collision_state;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_YZ_PLANE;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;

import java.nio.IntBuffer;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.core.time.Duration;
import org.jenroth.engine.Engine;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.Pid;
import org.jenroth.library.geometry.BBoxf;
import org.jenroth.library.geometry.Planef;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;

class CollisionsTest {
    private static final Duration TENTH_OF_A_SECOND = Duration.fromRealtimeMilliseconds(100);

    @BeforeEach
    void buildOneWall() {
        Engine.engine = new Engine(new GameConfig());
        pIndoor = new IndoorLocation();
        pIndoor.vertices.addAll(List.of(
                new Vec3f(100, -100, 0), new Vec3f(100, 100, 0), new Vec3f(100, 100, 200), new Vec3f(100, -100, 200)));

        BLVFace wall = new BLVFace();
        wall.vertexIds = new int[] {0, 1, 2, 3};
        wall.attributes = Flags.of(FACE_YZ_PLANE);
        wall.polygonType = PolygonType.POLYGON_VerticalWall;
        wall.facePlane = new Planef(new Vec3f(-1, 0, 0), 100);
        wall.boundingBox = new BBoxf(100, 100, -100, 100, 0, 200);
        pIndoor.faces.add(wall);

        BLVSector sector = new BLVSector();
        sector.wallIds = IntBuffer.wrap(new int[] {0});
        pIndoor.sectors.add(new BLVSector());
        pIndoor.sectors.add(sector);
    }

    @AfterEach
    void restoreGlobals() {
        Collisions.collision_state = new CollisionState();
        pIndoor = null;
        Engine.engine = null;
    }

    private void startMove(float y, float speedX) {
        collision_state.radius_lo = 30;
        collision_state.radius_hi = 30;
        collision_state.check_hi = false;
        collision_state.position_lo = new Vec3f(0, y, 31);
        collision_state.position_hi = new Vec3f(0, y, 100);
        collision_state.velocity = new Vec3f(speedX, 0, 0);
        collision_state.uSectorID = 1;
        assertFalse(collision_state.PrepareAndCheckIfStationary(TENTH_OF_A_SECOND));
    }

    @Test
    void moverStopsWhenItsSphereTouchesTheWall() {
        startMove(0, 1000);
        Collisions.CollideIndoorWithGeometry(true);

        assertEquals(70, collision_state.adjusted_move_distance, 0.001f);
        assertEquals(new Vec3f(100, 0, 31), collision_state.collisionPos);
        assertEquals(new Pid(ObjectType.OBJECT_Face, 0), collision_state.pid);
    }

    @Test
    void moverPassingTheEndOfTheWallTouchesItsEdge() {
        startMove(120, 1000);
        Collisions.CollideIndoorWithGeometry(true);

        assertEquals(100 - (float) Math.sqrt(30 * 30 - 20 * 20), collision_state.adjusted_move_distance, 0.001f);
        assertEquals(new Vec3f(100, 100, 31), collision_state.collisionPos);
    }

    @Test
    void moverHeadingAwayFromTheWallIsNotStopped() {
        startMove(0, -1000);
        float moveDistance = collision_state.move_distance;
        Collisions.CollideIndoorWithGeometry(true);

        assertEquals(moveDistance, collision_state.adjusted_move_distance);
        assertEquals(new Pid(), collision_state.pid);
    }

    @Test
    void motionlessMoverIsStationary() {
        assertTrue(collision_state.PrepareAndCheckIfStationary(TENTH_OF_A_SECOND));
    }

    @Test
    void shorterSolutionPicksTheFirstContactAheadOfTheMover() {
        // Roots 2 and 5.
        assertEquals(new Collisions.ShorterSolution(true, 2), Collisions.hasShorterSolution(1, -7, 10, 100));
        assertFalse(Collisions.hasShorterSolution(1, -7, 10, 1).found());
        assertFalse(Collisions.hasShorterSolution(1, 0, 1, 100).found());

        // Roots -2 and 5, so the mover starts inside.
        assertEquals(new Collisions.ShorterSolution(true, 5), Collisions.hasShorterSolution(1, -3, -10, 100));
        assertEquals(new Collisions.ShorterSolution(true, 0), Collisions.hasShorterSolution(1, -3, -10, 100, true));
    }
}
