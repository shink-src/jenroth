package org.jenroth.engine;

import static org.jenroth.engine.graphics.Camera3D.pCamera3D;
import static org.jenroth.engine.graphics.renderer.Renderer.render;

import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec3f;

public class SpellFX_Billboard {
    // billboard quad vertex
    public static class local_01 {
        public Vec3f pos = new Vec3f();
        public Color diffuse = new Color();
    }

    // spellfx verts
    public int uNumVertices = 0;
    public final local_01[] field_14 = new local_01[5]; // world coords of verts
    public final local_01[] field_64 = new local_01[5]; // view coords
    public final local_01[] field_B4 = new local_01[5]; // clipped view coords
    public final local_01[] field_104 = new local_01[5]; // projected billboard coords

    //----- (004775B1) --------------------------------------------------------
    public SpellFX_Billboard() {
        for (int i = 0; i < 5; i++) {
            field_14[i] = new local_01();
            field_64[i] = new local_01();
            field_B4[i] = new local_01();
            field_104[i] = new local_01();
        }
        uNumVertices = 0;
    }

    //----- (004775ED) --------------------------------------------------------
    public int SpellFXNearClipAdjust(float NearClip) { // near clip adjust - needs diffuse sorting properly??
        if (uNumVertices == 0)
            return 0;

        // copies first vert to position 4
        field_64[uNumVertices].pos = field_64[0].pos;
        field_64[uNumVertices].diffuse = field_64[0].diffuse;

        boolean currvert = field_64[0].pos.x() <= NearClip;
        boolean nextvert = false;
        int ProducedVerts = 0;
        double Tmult;

        for (int i = 0; i < uNumVertices; ++i) { // cycle through
            nextvert = field_64[i + 1].pos.x() <= NearClip;
            Vec3f curr = field_64[i].pos;
            Vec3f next = field_64[i + 1].pos;

            if (currvert ^ nextvert) { // XOR
                if (nextvert) { // adjust verts and copy out
                    Tmult = (NearClip - curr.x()) / (next.x() - curr.x());

                    // x view = nearclip
                    field_B4[ProducedVerts].pos = new Vec3f(NearClip,
                            (float) ((next.y() - curr.y()) * Tmult + curr.y()),
                            (float) ((next.z() - curr.z()) * Tmult + curr.z()));
                    field_B4[ProducedVerts].diffuse = field_64[i].diffuse;
                } else { // currvert
                    Tmult = (NearClip - curr.x()) / (curr.x() - next.x());

                    // x view = nearclip
                    field_B4[ProducedVerts].pos = new Vec3f(NearClip,
                            (float) ((curr.y() - next.y()) * Tmult + curr.y()),
                            (float) ((curr.z() - next.z()) * Tmult + curr.z()));
                    field_B4[ProducedVerts].diffuse = field_64[i].diffuse;
                }
                ++ProducedVerts;
            }

            if (!nextvert) {
                // copy out - vert doesnt need adjusting

                field_B4[ProducedVerts].pos = field_64[i + 1].pos;
                field_B4[ProducedVerts].diffuse = field_64[i + 1].diffuse;

                ++ProducedVerts;
            }
            currvert = nextvert;
        }

        return this.uNumVertices = ProducedVerts;
    }

    //----- (00477927) --------------------------------------------------------
    public int SpellFXFarClipAdjust(float farclip) { // far clip adjust - needs diffuse sorting properly??
        // refactored but not tested

        if (uNumVertices == 0)
            return 0;

        // copies first vert to position 4
        field_64[uNumVertices].pos = field_64[0].pos;
        field_64[uNumVertices].diffuse = field_64[0].diffuse;

        boolean currvert = field_64[0].pos.x() >= farclip;
        boolean nextvert = false;
        int ProducedVerts = 0;
        double Tmult;

        for (int i = 0; i < uNumVertices; ++i) { // cycle through
            nextvert = field_64[i + 1].pos.x() >= farclip;
            Vec3f curr = field_64[i].pos;
            Vec3f next = field_64[i + 1].pos;

            if (currvert ^ nextvert) { // XOR
                if (nextvert) { // adjust verts and copy out
                    Tmult = (farclip - curr.x()) / (next.x() - curr.x());

                    // x view = nearclip
                    field_B4[ProducedVerts].pos = new Vec3f(farclip,
                            (float) ((next.y() - curr.y()) * Tmult + curr.y()),
                            (float) ((next.z() - curr.z()) * Tmult + curr.z()));
                    field_B4[ProducedVerts].diffuse = field_64[i].diffuse;
                } else { // currvert
                    Tmult = (farclip - curr.x()) / (curr.x() - next.x());

                    // x view = nearclip
                    field_B4[ProducedVerts].pos = new Vec3f(farclip,
                            (float) ((curr.y() - next.y()) * Tmult + curr.y()),
                            (float) ((curr.z() - next.z()) * Tmult + curr.z()));
                    field_B4[ProducedVerts].diffuse = vertexPastField64(i * 4 + 3).diffuse;
                }
                ++ProducedVerts;
            }

            if (!nextvert) {
                // copy out - vert doesnt need adjusting

                field_B4[ProducedVerts].pos = field_64[i + 1].pos;
                field_B4[ProducedVerts].diffuse = field_64[i + 1].diffuse;

                ++ProducedVerts;
            }
            currvert = nextvert;
        }

        return this.uNumVertices = ProducedVerts;
    }

    // Indices past the end of field_64 continue into field_B4 and then field_104.
    private local_01 vertexPastField64(int index) {
        if (index < 5)
            return field_64[index];
        return index < 10 ? field_B4[index - 5] : field_104[index - 10];
    }

    //----- (00477C61) --------------------------------------------------------
    public int SpellFXViewTransform() {
        for (int v2 = 0; v2 < this.uNumVertices; ++v2) {
            field_64[v2].pos = pCamera3D.ViewTransform(field_14[v2].pos);
            field_64[v2].diffuse = field_14[v2].diffuse;
        }

        this.uNumVertices = 3;
        return 1;
    }

    //----- (00477F63) --------------------------------------------------------
    public boolean SpellFXViewClip() {
        boolean NeedNearClip = false;
        boolean NeedFarClip = false;
        float NearClip = pCamera3D.GetNearClip();
        float FarClip = pCamera3D.GetFarClip();

        for (int v6 = 0; v6 < this.uNumVertices; v6++) {
            if (NearClip >= field_64[v6].pos.x() || field_64[v6].pos.x() >= FarClip) {
                if (NearClip < field_64[v6].pos.x()) {
                    NeedFarClip = true;
                } else {
                    NeedNearClip = true;
                }
            }
        }

        if (!NeedNearClip) {
            if (NeedFarClip) {
                this.SpellFXFarClipAdjust(FarClip);
                return this.uNumVertices != 0;
            }

            // no clipping required- copy out
            for (int i = 0; i < uNumVertices; ++i) {
                field_B4[i].pos = field_64[i].pos;
                field_B4[i].diffuse = field_64[i].diffuse;
            }
            return this.uNumVertices != 0;
        }

        SpellFXNearClipAdjust(NearClip);
        return this.uNumVertices != 0;
    }

    //----- (0047802A) --------------------------------------------------------
    public int SpellFXProject() { // project to billboard coords
        int Result = 0;

        for (int i = 0; i < this.uNumVertices; i++) {
            Vec2f screenPos = pCamera3D.Project(this.field_B4[i].pos);
            field_104[i].pos = new Vec3f(screenPos.x(), screenPos.y(), field_B4[i].pos.x());
            field_104[i].diffuse = field_B4[i].diffuse;
            Result = 1;
        }

        return Result;
    }

    //----- (0047829F) --------------------------------------------------------
    public void _47829F_sphere_particle(Vec3f center, float scale, Color diffuse) {
        for (int i = 0; i < sphereVertInd.length / 3; ++i) {
            int ind = i * 3;

            for (int k = 0; k < 3; k++) {
                field_14[k].pos = center.plus(sphereVertPos[sphereVertInd[ind + k]].times(scale));
                field_14[k].diffuse = diffuse;
            }

            uNumVertices = 3;
            if (SpellFXViewTransform() != 0 && SpellFXViewClip() && SpellFXProject() != 0)
                render.BillboardSphereSpellFX(this, diffuse);
        }
    }

    private static final Vec3f[] sphereVertPos = { // Unit sphere.
            new Vec3f(0.0f, 0.0f, 1.0f), new Vec3f(0.0f, 0.382683f, 0.9238799f),
            new Vec3f(0.382683f, 0.0f, 0.9238799f), new Vec3f(0.408248f, 0.408248f, 0.816497f),
            new Vec3f(0.0f, 0.707107f, 0.707107f), new Vec3f(0.707107f, 0.0f, 0.707107f),
            new Vec3f(0.408248f, 0.816497f, 0.408248f), new Vec3f(0.816497f, 0.408248f, 0.408248f),
            new Vec3f(0.707107f, 0.707107f, 0.0f), new Vec3f(0.0f, 0.9238799f, 0.382683f),
            new Vec3f(0.382683f, 0.9238799f, 0.0f), new Vec3f(0.0f, 1.0f, 0.0f),
            new Vec3f(0.9238799f, 0.382683f, 0.0f), new Vec3f(0.9238799f, 0.0f, 0.382683f),
            new Vec3f(1.0f, 0.0f, 0.0f), new Vec3f(0.0f, -0.382683f, 0.9238799f),
            new Vec3f(0.408248f, -0.408248f, 0.816497f), new Vec3f(0.0f, -0.707107f, 0.707107f),
            new Vec3f(0.816497f, -0.408248f, 0.408248f), new Vec3f(0.408248f, -0.816497f, 0.408248f),
            new Vec3f(0.707107f, -0.707107f, 0.0f), new Vec3f(0.9238799f, -0.382683f, 0.0f),
            new Vec3f(0.382683f, -0.9238799f, 0.0f), new Vec3f(0.0f, -0.9238799f, 0.382683f),
            new Vec3f(0.0f, -1.0f, 0.0f), new Vec3f(-0.382683f, 0.0f, 0.9238799f),
            new Vec3f(-0.408248f, -0.408248f, 0.816497f), new Vec3f(-0.707107f, 0.0f, 0.707107f),
            new Vec3f(-0.408248f, -0.816497f, 0.408248f), new Vec3f(-0.816497f, -0.408248f, 0.408248f),
            new Vec3f(-0.707107f, -0.707107f, 0.0f), new Vec3f(-0.382683f, -0.9238799f, 0.0f),
            new Vec3f(-0.9238799f, -0.382683f, 0.0f), new Vec3f(-0.9238799f, 0.0f, 0.382683f),
            new Vec3f(-1.0f, 0.0f, 0.0f), new Vec3f(-0.408248f, 0.408248f, 0.816497f),
            new Vec3f(-0.816497f, 0.408248f, 0.408248f), new Vec3f(-0.408248f, 0.816497f, 0.408248f),
            new Vec3f(-0.707107f, 0.707107f, 0.0f), new Vec3f(-0.9238799f, 0.382683f, 0.0f),
            new Vec3f(-0.382683f, 0.9238799f, 0.0f), new Vec3f(0.0f, 0.0f, -1.0f),
            new Vec3f(0.0f, 0.382683f, -0.9238799f), new Vec3f(0.382683f, 0.0f, -0.9238799f),
            new Vec3f(0.408248f, 0.408248f, -0.816497f), new Vec3f(0.0f, 0.707107f, -0.707107f),
            new Vec3f(0.707107f, 0.0f, -0.707107f), new Vec3f(0.408248f, 0.816497f, -0.408248f),
            new Vec3f(0.816497f, 0.408248f, -0.408248f), new Vec3f(0.0f, 0.9238799f, -0.382683f),
            new Vec3f(0.9238799f, 0.0f, -0.382683f), new Vec3f(0.0f, -0.382683f, -0.9238799f),
            new Vec3f(0.408248f, -0.408248f, -0.816497f), new Vec3f(0.0f, -0.707107f, -0.707107f),
            new Vec3f(0.816497f, -0.408248f, -0.408248f), new Vec3f(0.408248f, -0.816497f, -0.408248f),
            new Vec3f(0.0f, -0.9238799f, -0.382683f), new Vec3f(-0.382683f, 0.0f, -0.9238799f),
            new Vec3f(-0.408248f, -0.408248f, -0.816497f), new Vec3f(-0.707107f, 0.0f, -0.707107f),
            new Vec3f(-0.408248f, -0.816497f, -0.408248f), new Vec3f(-0.816497f, -0.408248f, -0.408248f),
            new Vec3f(-0.9238799f, 0.0f, -0.382683f), new Vec3f(-0.408248f, 0.408248f, -0.816497f),
            new Vec3f(-0.816497f, 0.408248f, -0.408248f), new Vec3f(-0.408248f, 0.816497f, -0.408248f),
    };

    private static final int[] sphereVertInd = {
            0, 1, 2, 1, 3, 2, 1, 4, 3, 3, 5, 2, 4, 6, 3, 6, 7, 3, 6, 8, 7, 7, 5, 3,
            4, 9, 6, 9, 10, 6, 9, 11, 10, 10, 8, 6, 8, 12, 7, 12, 13, 7, 12, 14, 13, 13, 5, 7,
            0, 2, 15, 2, 16, 15, 2, 5, 16, 16, 17, 15, 5, 18, 16, 18, 19, 16, 18, 20, 19, 19, 17, 16,
            5, 13, 18, 13, 21, 18, 13, 14, 21, 21, 20, 18, 20, 22, 19, 22, 23, 19, 22, 24, 23, 23, 17, 19,
            0, 15, 25, 15, 26, 25, 15, 17, 26, 26, 27, 25, 17, 28, 26, 28, 29, 26, 28, 30, 29, 29, 27, 26,
            17, 23, 28, 23, 31, 28, 23, 24, 31, 31, 30, 28, 30, 32, 29, 32, 33, 29, 32, 34, 33, 33, 27, 29,
            0, 25, 1, 25, 35, 1, 25, 27, 35, 35, 4, 1, 27, 36, 35, 36, 37, 35, 36, 38, 37, 37, 4, 35,
            27, 33, 36, 33, 39, 36, 33, 34, 39, 39, 38, 36, 38, 40, 37, 40, 9, 37, 40, 11, 9, 9, 4, 37,
            41, 42, 43, 42, 44, 43, 42, 45, 44, 44, 46, 43, 45, 47, 44, 47, 48, 44, 47, 8, 48, 48, 46, 44,
            45, 49, 47, 49, 10, 47, 49, 11, 10, 10, 8, 47, 8, 12, 48, 12, 50, 48, 12, 14, 50, 50, 46, 48,
            41, 43, 51, 43, 52, 51, 43, 46, 52, 52, 53, 51, 46, 54, 52, 54, 55, 52, 54, 20, 55, 55, 53, 52,
            46, 50, 54, 50, 21, 54, 50, 14, 21, 21, 20, 54, 20, 22, 55, 22, 56, 55, 22, 24, 56, 56, 53, 55,
            41, 51, 57, 51, 58, 57, 51, 53, 58, 58, 59, 57, 53, 60, 58, 60, 61, 58, 60, 30, 61, 61, 59, 58,
            53, 56, 60, 56, 31, 60, 56, 24, 31, 31, 30, 60, 30, 32, 61, 32, 62, 61, 32, 34, 62, 62, 59, 61,
            41, 57, 42, 57, 63, 42, 57, 59, 63, 63, 45, 42, 59, 64, 63, 64, 65, 63, 64, 38, 65, 65, 45, 63,
            59, 62, 64, 62, 39, 64, 62, 34, 39, 39, 38, 64, 38, 40, 65, 40, 49, 65, 40, 11, 49, 49, 45, 65,
    };
}
