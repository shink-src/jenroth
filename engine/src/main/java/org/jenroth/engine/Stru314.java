package org.jenroth.engine;

import org.jenroth.library.geometry.Vec3f;

// TODO(captainurist): this is a facet plane plus a decal basis - rename the struct and its field_* members
//                     accordingly.
public class Stru314 { // facet normals face / wall / celings
    public Vec3f Normal = new Vec3f();
    public Vec3f field_10 = new Vec3f(); // For decal application: u vector, perpendicular to Normal
    public Vec3f field_1C = new Vec3f(); // For decal application: v vector, perpendicular to Normal and u
    public float dist = 0;

    //----- (00489B60) --------------------------------------------------------
    public Stru314() {}

    public Stru314 copy() {
        Stru314 result = new Stru314();
        result.Normal = Normal;
        result.field_10 = field_10;
        result.field_1C = field_1C;
        result.dist = dist;
        return result;
    }

    /**
     * Computes the facet-local u and v axes from {@code Normal} and stores them in {@code field_10} and
     * {@code field_1C}.
     */
    //----- (00436932) --------------------------------------------------------
    public void computeBasis() {
        if (Math.abs(Normal.z()) < 1e-6f) {
            // Vertical wall.
            field_1C = new Vec3f(-Normal.y(), Normal.x(), 0.0f);
            field_10 = new Vec3f(0.0f, 0.0f, 1.0f);
        } else if (Math.abs(Normal.x()) < 1e-6f && Math.abs(Normal.y()) < 1e-6f) {
            // Floor.
            field_1C = new Vec3f(1.0f, 0.0f, 0.0f);
            field_10 = new Vec3f(0.0f, 1.0f, 0.0f);
        } else {
            // Other.
            if (Math.abs(Normal.z()) < 0.70811361) {
                field_1C = new Vec3f(-Normal.y(), Normal.x(), 0.0f).normalized();
                field_10 = new Vec3f(0.0f, 0.0f, 1.0f);
            } else {
                field_1C = new Vec3f(1.0f, 0.0f, 0.0f);
                field_10 = new Vec3f(0.0f, 1.0f, 0.0f);
            }
        }
    }
}
