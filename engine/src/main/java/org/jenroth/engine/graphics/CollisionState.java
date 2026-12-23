package org.jenroth.engine.graphics;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.Pid;
import org.jenroth.library.geometry.BBoxf;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.math.FloatUtils;

import static org.jenroth.engine.Timer.gameTimer;

/**
 * State of the collision checks of one mover, modeled as two spheres, "feet" and "head".
 */
public final class CollisionState {
    public static final float COLLISIONS_EPS = 0.01f;
    // Minimal movement distance, anything below this value gets rounded down to zero.
    private static final float COLLISIONS_MIN_MOVE_DISTANCE = 0.5f;

    public boolean check_hi = false; // Check the hi sphere collisions. If not set, only the lo sphere is checked.
    public float radius_lo = 0; // Radius of the lo ("feet") sphere.
    public float radius_hi = 0; // Radius of the hi ("head") sphere.
    public Vec3f position_lo = new Vec3f(); // Center of the lo sphere.
    public Vec3f position_hi = new Vec3f(); // Center of the hi sphere.
    public Vec3f new_position_lo = new Vec3f(); // Desired new position for the center of the lo sphere.
    public Vec3f new_position_hi = new Vec3f(); // Desired new position for the center of the hi sphere.
    public Vec3f velocity = new Vec3f(); // Movement vector.
    public Vec3f direction = new Vec3f(); // Movement direction, basically velocity as a unit vector.
    public float speed = 0; // Velocity magnitude.
    public float total_move_distance = 0; // Total move distance, accumulated between collision iterations.
    public float move_distance = 0; // Desired movement distance for this iteration, minus the distance already covered.
    public float adjusted_move_distance = 0; // Movement distance for this iteration, adjusted after collision checks.
    public int uSectorID = 0; // Indoor sector id.
    public Pid pid = new Pid(); // Pid of the object that we've collided with.
    public BBoxf bbox = new BBoxf();
    public float heightOffset = 0.0f; // Height offset from low point for slide origin calc.
    public Vec3f collisionPos = new Vec3f(); // Point at which nearest collision occurs (touching radii).

    public boolean prepareAndCheckIfStationary() {
        return prepareAndCheckIfStationary(new Duration());
    }

    /**
     * Fills all the necessary fields, and checks whether there is actually no movement.
     *
     * @param dt                            Time delta, or zero to take it from {@code gameTimer}.
     * @return                              Whether there is no movement.
     * @offset 0x0047050A.
     */
    public boolean prepareAndCheckIfStationary(Duration dt) {
        float dtf = dt.isNonZero() ? dt.realtimeSecondsFloat() : gameTimer.dt().realtimeSecondsFloat();

        speed = velocity.length();
        if (FloatUtils.fuzzyIsNull(speed, COLLISIONS_EPS))
            return true;

        direction = velocity.dividedBy(speed);

        move_distance = dtf * speed - total_move_distance;
        if (move_distance <= COLLISIONS_MIN_MOVE_DISTANCE)
            return true;

        new_position_hi = position_hi.plus(direction.times(move_distance));
        new_position_lo = position_lo.plus(direction.times(move_distance));

        bbox = BBoxf.cubic(position_lo, radius_lo)
                .or(BBoxf.cubic(new_position_lo, radius_lo))
                .or(BBoxf.cubic(position_hi, radius_hi))
                .or(BBoxf.cubic(new_position_hi, radius_hi));

        pid = new Pid();
        adjusted_move_distance = move_distance;

        return false;
    }
}
