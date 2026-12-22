package org.jenroth.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.jenroth.library.geometry.Vec3f;

class SpellFX_BillboardTest {
    @Test
    void nearClipCutsOffTheVertexBehindThePlane() {
        SpellFX_Billboard billboard = new SpellFX_Billboard();
        billboard.field_64[0].pos = new Vec3f(5, 0, 0);
        billboard.field_64[1].pos = new Vec3f(15, 10, 0);
        billboard.field_64[2].pos = new Vec3f(15, 0, 10);
        billboard.uNumVertices = 3;

        assertEquals(4, billboard.SpellFXNearClipAdjust(10));
        assertEquals(new Vec3f(10, 5, 0), billboard.field_B4[0].pos);
        assertEquals(new Vec3f(15, 10, 0), billboard.field_B4[1].pos);
        assertEquals(new Vec3f(15, 0, 10), billboard.field_B4[2].pos);
        assertEquals(new Vec3f(10, 0, 5), billboard.field_B4[3].pos);
    }
}
