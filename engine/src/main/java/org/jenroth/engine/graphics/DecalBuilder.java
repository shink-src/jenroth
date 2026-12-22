package org.jenroth.engine.graphics;

import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.graphics.Camera3D.pCamera3D;
import static org.jenroth.engine.graphics.DecalFlag.DecalFlagsFade;
import static org.jenroth.engine.graphics.DecalFlag.DecalFlagsNone;
import static org.jenroth.engine.graphics.Lighting.GetLightLevelAtPoint;
import static org.jenroth.engine.graphics.LocationFlag.LocationBuildings;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.library.logger.Logger.MM_WARNING;

import org.jenroth.engine.Stru314;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Planef;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;

// contains all of above
public class DecalBuilder {
    private static BloodsplatContainer _bloodsplatContainer;

    public final Decal[] Decals = new Decal[1024]; // actual decal geom store
    public int DecalsCount = 0; // number of decals

    // for building decal geom
    public int uNumSplatsThisFace = 0; // numeber of bloodsplats that overlap this face
    public final int[] WhichSplatsOnThisFace = new int[1024]; // Indices into
                                                              // BloodsplatContainer::pBloodsplats_to_apply.

    // sizes for building decal geometry
    public float field_30C010 = 0;
    public float field_30C014 = 0;
    public float field_30C018 = 0;
    public float field_30C01C = 0;
    public float field_30C020 = 0;
    public float field_30C024 = 0;
    public float field_30C028 = 0;
    public float field_30C02C = 0;
    public float flt_30C030 = 0;
    public float field_30C034 = 0;
    public BloodsplatContainer bloodsplat_container = null;

    public DecalBuilder() {
        for (int i = 0; i < Decals.length; i++)
            Decals[i] = new Decal();
        if (_bloodsplatContainer == null)
            _bloodsplatContainer = new BloodsplatContainer();
        this.bloodsplat_container = _bloodsplatContainer;
        this.DecalsCount = 0;
    }

    //----- (0049B490) --------------------------------------------------------
    public void AddBloodsplat(Vec3f pos, Color color, float radius) {
        bloodsplat_container.AddBloodsplat(pos, radius, color);
    }

    //----- (0049B525) --------------------------------------------------------
    public void Reset(boolean bPreserveBloodsplats) {
        if (!bPreserveBloodsplats)
            bloodsplat_container.uNumBloodsplats = 0;
        DecalsCount = 0;
    }

    //----- (0049B540) --------------------------------------------------------
    public byte BuildAndApplyDecals(int light_level, Flags<LocationFlag> locationFlags, Planef FacePlane,
            int NumFaceVerts, RenderVertexSoft[] FaceVerts, byte ClipFlags, int uSectorID) {
        if (NumFaceVerts == 0)
            return 0;

        Stru314 static_FacePlane = new Stru314();
        static_FacePlane.Normal = FacePlane.normal();
        static_FacePlane.dist = FacePlane.dist();
        static_FacePlane.computeBasis();

        for (int i = 0; i < this.uNumSplatsThisFace; ++i) {
            int thissplat = this.WhichSplatsOnThisFace[i];
            Bloodsplat buildsplat = bloodsplat_container.pBloodsplats_to_apply[thissplat];
            int point_light_level = GetLightLevelAtPoint(light_level, uSectorID,
                    buildsplat.pos.x(), buildsplat.pos.y(), buildsplat.pos.z());

            float dist = FacePlane.normal().dot(buildsplat.pos) + FacePlane.dist();

            if (!this.Build_Decal_Geometry(point_light_level, locationFlags, buildsplat, buildsplat.radius,
                    buildsplat.color, dist, static_FacePlane, NumFaceVerts, FaceVerts, ClipFlags))
                MM_WARNING("Error: Failed to build decal geometry");
        }
        return 1;
    }

    //----- (0049B790) --------------------------------------------------------
    public boolean Build_Decal_Geometry(int LightLevel, Flags<LocationFlag> locationFlags, Bloodsplat blood,
            float DecalRadius, Color uColorMultiplier, float DecalDotDist, Stru314 FacetNormals, int numfaceverts,
            RenderVertexSoft[] faceverts, byte uClipFlags) {
        if (DecalRadius == 0.0f)
            return true;
        Decal decal = this.Decals[this.DecalsCount];
        decal.fadetime = blood.fade_timer;
        decal.decal_flags = blood.blood_flags;

        // buildings decals dont fade ??
        if (locationFlags.has(LocationBuildings))
            decal.decal_flags = Flags.of(DecalFlagsNone);

        this.field_30C028 = DecalRadius - DecalDotDist;
        this.field_30C02C = (float) Math.sqrt((DecalRadius + DecalRadius - this.field_30C028) * this.field_30C028);

        this.flt_30C030 = (float) (1.0 - (DecalRadius - this.field_30C02C) / DecalRadius);
        Vec3f normal = FacetNormals.Normal;
        decal.DecalXPos = (short) (long) (blood.pos.x() - DecalDotDist * normal.x());
        decal.DecalYPos = (short) (long) (blood.pos.y() - DecalDotDist * normal.y());
        decal.DecalZPos = (short) (long) (blood.pos.z() - DecalDotDist * normal.z());

        // for decal size
        this.field_30C034 = DecalRadius * this.flt_30C030;
        this.field_30C010 = this.field_30C034 * FacetNormals.field_10.x();
        this.field_30C014 = this.field_30C034 * FacetNormals.field_10.y();
        this.field_30C018 = this.field_30C034 * FacetNormals.field_10.z();

        this.field_30C01C = this.field_30C034 * FacetNormals.field_1C.x();
        this.field_30C020 = this.field_30C034 * FacetNormals.field_1C.y();
        this.field_30C024 = this.field_30C034 * FacetNormals.field_1C.z();

        // vertex position sizing
        setDecalCorner(decal.pVertices[0], decal, -1, 1, 0.0f, 0.0f);
        setDecalCorner(decal.pVertices[1], decal, -1, -1, 0.0f, 1.0f);
        setDecalCorner(decal.pVertices[2], decal, 1, -1, 1.0f, 1.0f);
        setDecalCorner(decal.pVertices[3], decal, 1, 1, 1.0f, 0.0f);

        // adjust to plane dist
        for (int i = 0; i < 4; ++i) {
            Vec3f pos = decal.pVertices[i].vWorldPosition;
            double dotdist = normal.x() * (double) pos.x() + normal.y() * (double) pos.y()
                    + normal.z() * (double) pos.z() + FacetNormals.dist;
            decal.pVertices[i].vWorldPosition = new Vec3f((float) (pos.x() - dotdist * normal.x()),
                    (float) (pos.y() - dotdist * normal.y()), (float) (pos.z() - dotdist * normal.z()));
        }

        decal.uColorMultiplier = uColorMultiplier;
        decal.DimmingLevel = LightLevel;

        // clip decals to face
        decal.uNumVertices = ClippingFunctions.ClipVertsToFace(faceverts, numfaceverts, normal.x(), normal.y(),
                normal.z(), decal.pVertices, 4);

        // no verts then discard
        if (decal.uNumVertices == 0)
            return true;

        // otherwise keep this decal
        this.DecalsCount++;
        if (this.DecalsCount == 1024)
            this.DecalsCount = 0;
        return true;
    }

    private void setDecalCorner(RenderVertexSoft vertex, Decal decal, int uSign, int vSign, float u, float v) {
        vertex.vWorldPosition = new Vec3f(
                (float) ((double) decal.DecalXPos + uSign * this.field_30C01C + vSign * this.field_30C010),
                (float) ((double) decal.DecalYPos + uSign * this.field_30C020 + vSign * this.field_30C014),
                (float) ((double) decal.DecalZPos + uSign * this.field_30C024 + vSign * this.field_30C018));
        vertex.u = u;
        vertex.v = v;
    }

    //----- (0049BBBD) --------------------------------------------------------
    public boolean ApplyBloodsplatDecalsToFace(BLVFace pFace) {
        // reset splat count
        uNumSplatsThisFace = 0;

        if (pFace.Indoor_sky() || pFace.isFluid())
            return true;
        for (int i = 0; i < bloodsplat_container.uNumBloodsplats; ++i) {
            Bloodsplat pBloodsplat = bloodsplat_container.pBloodsplats_to_apply[i];
            if (pFace.boundingBox.intersectsCube(pBloodsplat.pos, pBloodsplat.radius)) {
                double dotdist = pFace.facePlane.normal().dot(pBloodsplat.pos) + pFace.facePlane.dist();
                if (dotdist <= pBloodsplat.radius)
                    WhichSplatsOnThisFace[uNumSplatsThisFace++] = i;
            }
        }

        return true;
    }

    /**
     * Result of {@link #ApplyBloodSplatToTerrain}.
     *
     * @param result                    True if {@code bloodsplat_container.uNumBloodsplats > 0}, false otherwise.
     * @param tridotdist                Plane dot distance of supplied vertices, zero if {@code result} is false.
     */
    public record TerrainSplatResult(boolean result, float tridotdist) {}

    /**
     * Attemps to apply a certain bloodsplat onto the supplied terrain triangle.
     *
     * @param fading                    Whether blood splat should be fading.
     * @param terrnorm                  Normal vector of supplied triangle.
     * @param triverts                  Vertices of terrain triangle to apply splat onto.
     * @param whichsplat                Index of which bloodsplat in
     *                                  {@code bloodsplat_container.pBloodsplats_to_apply} to use.
     * @return                          Whether there were any bloodsplats, and the triangle's plane distance.
     */
    //----- (0049BE8A) --------------------------------------------------------
    // apply outdoor blodsplats - check to see if bloodsplat hits terrain triangle
    public TerrainSplatResult ApplyBloodSplatToTerrain(boolean fading, Vec3f terrnorm, RenderVertexSoft[] triverts,
            int whichsplat) {
        // tracks how many decals are applied to this tri
        this.uNumSplatsThisFace = 0;

        if (bloodsplat_container.uNumBloodsplats == 0)
            return new TerrainSplatResult(false, 0);

        // check plane distance
        float tridotdist = -triverts[0].vWorldPosition.dot(terrnorm);
        Bloodsplat splat = bloodsplat_container.pBloodsplats_to_apply[whichsplat];
        float planedist = terrnorm.dot(splat.pos) + tridotdist;

        if (planedist <= splat.radius) {
            // blood splat hits this terrain tri

            // check if water or something else (maybe should be border tile or swampy?)
            if (fading) {
                // apply fade flags
                if (!splat.blood_flags.has(DecalFlagsFade)) {
                    splat.blood_flags = splat.blood_flags.with(DecalFlagsFade);
                    splat.fade_timer = gameTimer.time();
                }
            }

            splat.fade_timer = gameTimer.time();

            // store this decal to apply
            this.WhichSplatsOnThisFace[this.uNumSplatsThisFace] = whichsplat;
            ++this.uNumSplatsThisFace;
        }

        return new TerrainSplatResult(true, tridotdist);
    }

    //----- (0049C2CD) --------------------------------------------------------
    public void DrawDecals(float z_bias) {
        for (int i = 0; i < DecalsCount; ++i)
            render.DrawDecal(Decals[i], z_bias);
    }

    //----- (0049C304) --------------------------------------------------------
    public void DrawBloodsplats() {
        if (DecalsCount == 0)
            return;

        render.BeginDecals();
        DrawDecals(0.00039999999f);
        render.EndDecals();
    }

    //----- (0049C550) --------------------------------------------------------
    public void DrawDecalDebugOutlines() {
        for (int i = 0; i < DecalsCount; i++)
            pCamera3D.debug_outline_sw(Decals[i].pVertices, Decals[i].uNumVertices, colorTable.Tawny, 0.0f);
    }
}
