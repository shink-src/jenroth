package org.jenroth.engine.graphics;

import static org.jenroth.library.logger.Logger.MM_INFO;

import org.jenroth.library.geometry.Planef;
import org.jenroth.library.geometry.Vec3f;

/**
 * Vertex clipping. Output arrays get new vertex objects, existing ones are never modified.
 */
public final class ClippingFunctions {
    public static final class VertexBuffer {
        public final RenderVertexSoft[] pVertices = new RenderVertexSoft[64];
        public int uNumVertices = 0;
    }

    /**
     * @param result                        Whether the output has at least three vertices.
     * @param pOutNumVertices               Output vertex count.
     * @param VertsAdjusted                 Whether any edge was cut.
     */
    public record PlaneClipResult(boolean result, int pOutNumVertices, boolean VertsAdjusted) {}

    private ClippingFunctions() {}

    /**
     * @param pPortalBounding               Portal vertices.
     * @param uNumfrust                     Portal vertex count.
     * @param pfrustnorm                    Portal frustum planes.
     * @param pVertices2                    Vertices to clip, clipped in place.
     * @param pOutNumVertices               Vertex count of {@code pVertices2}.
     * @return                              New vertex count of {@code pVertices2}.
     */
    //----- (00498377) --------------------------------------------------------
    public static int ClipVertsToPortal(RenderVertexSoft[] pPortalBounding, int uNumfrust, Planef[] pfrustnorm,
            RenderVertexSoft[] pVertices2, int pOutNumVertices) {
        if (pPortalBounding[0].vWorldPosition.equals(new Vec3f())) {
            MM_INFO("no portal bounding");
            return pOutNumVertices;
        }

        RenderVertexSoft static_AE3FB4 = new RenderVertexSoft();
        VertexBuffer static_AE33A0 = new VertexBuffer();

        int v19 = -1; // Index into pVertices2.
        int v21 = 0;
        if (uNumfrust <= 0)
            return 0;

        for (int j = 0; j < uNumfrust; j++) {
            RenderVertexSoft corner = pPortalBounding[j];
            // The second corner is indexed relative to the current one, so this can read past the portal.
            RenderVertexSoft v9 = vertexOrZero(pPortalBounding, j + (j + 1) % uNumfrust);
            if (!corner.vWorldPosition.equals(v9.vWorldPosition)) {
                ++v21;
                static_AE33A0.uNumVertices = 0;
                Vec3f static_AE3FA4 = pfrustnorm[j].normal();
                if (pOutNumVertices <= 0)
                    return 0;

                for (int i = 0; i < pOutNumVertices; i++) {
                    if (j != 0) {
                        if (DoDecalVertsNeedClipping(pVertices2[i], pVertices2[i], corner, static_AE3FA4)
                                && AdjustVertToClipEdge(pVertices2[i], pVertices2[i], corner, static_AE3FA4,
                                        static_AE3FB4))
                            AddVertex(static_AE33A0, static_AE3FB4);
                    } else {
                        v19 = i;
                    }
                    if (AreVectorsCollinear(pVertices2[i], corner, static_AE3FA4))
                        AddVertex(static_AE33A0, pVertices2[i]);
                }

                if (static_AE33A0.uNumVertices == 0)
                    return 0;
                if (DoDecalVertsNeedClipping(pVertices2[j], pVertices2[v19], corner, static_AE3FA4)
                        && AdjustVertToClipEdge(pVertices2[j], pVertices2[v19], corner, static_AE3FA4,
                                static_AE3FB4))
                    AddVertex(static_AE33A0, static_AE3FB4);

                for (int i = 0; i < static_AE33A0.uNumVertices; ++i)
                    pVertices2[i] = withPositionAndUv(pVertices2[i], static_AE33A0.pVertices[i]);

                pOutNumVertices = static_AE33A0.uNumVertices;
            }
        }
        if (v21 < 3)
            pOutNumVertices = 0;
        return pOutNumVertices;
    }

    /**
     * @param pInVertices                   Polygon to clip.
     * @param pInNumVertices                Vertex count.
     * @param pOutVertices                  Clipped polygon, the part where {@code dot(pos, CamFrustumNormal)} is not
     *                                      less than {@code CamDotDistance}.
     * @param CamFrustumNormal              Plane normal.
     * @param CamDotDistance                Plane distance.
     */
    public static PlaneClipResult ClipVertsToFrustumPlane(RenderVertexSoft[] pInVertices, int pInNumVertices,
            RenderVertexSoft[] pOutVertices, Vec3f CamFrustumNormal, float CamDotDistance) {
        if (pInNumVertices <= 0)
            return new PlaneClipResult(false, 0, false);

        boolean VertsAdjusted = false;
        int pOutNumVertices = 0;
        double pLinelength1 = CamFrustumNormal.dot(pInVertices[0].vWorldPosition);
        boolean Vert1Inside = pLinelength1 >= CamDotDistance;

        for (int VertCounter = 1; VertCounter <= pInNumVertices; VertCounter++) {
            RenderVertexSoft pLineStart = pInVertices[VertCounter - 1];
            if (Vert1Inside) {
                pOutVertices[pOutNumVertices] = pLineStart.copy();
                ++pOutNumVertices;
            }

            RenderVertexSoft pLineEnd = pInVertices[VertCounter % pInNumVertices];
            double pLinelength2 = CamFrustumNormal.dot(pLineEnd.vWorldPosition);
            boolean Vert2Inside = pLinelength2 >= CamDotDistance;

            if (Vert1Inside != Vert2Inside) {
                double t = (CamDotDistance - pLinelength1) / (pLinelength2 - pLinelength1);
                RenderVertexSoft out = copyOrNew(pOutVertices[pOutNumVertices]);
                lerp(pLineStart, pLineEnd, t, out);
                pOutVertices[pOutNumVertices] = out;
                ++pOutNumVertices;
                VertsAdjusted = true;
            }

            Vert1Inside = Vert2Inside;
            pLinelength1 = pLinelength2;
        }

        return new PlaneClipResult(pOutNumVertices >= 3, pOutNumVertices, VertsAdjusted);
    }

    //----- (00498737) --------------------------------------------------------
    public static void AddVertex(VertexBuffer pVertexBuffer, RenderVertexSoft pVertex) {
        int i = pVertexBuffer.uNumVertices;
        pVertexBuffer.pVertices[i] = withPositionAndUv(pVertexBuffer.pVertices[i], pVertex);
        ++pVertexBuffer.uNumVertices;
    }

    /**
     * @param a1                            Decal vertex 1.
     * @param a2                            Decal vertex 2.
     * @param a3                            Face vertex to clip to.
     * @param a4                            Vector along the face plane, perpendicular to the face edge.
     * @param a5                            Receives the clipped vertex. Left unchanged if the edge is parallel to
     *                                      the clipping plane.
     * @return                              Whether {@code a5} should be used.
     */
    //----- (00498774) --------------------------------------------------------
    public static boolean AdjustVertToClipEdge(RenderVertexSoft a1, RenderVertexSoft a2, RenderVertexSoft a3, Vec3f a4,
            RenderVertexSoft a5) {
        Vec3f static_AE3378 = a1.vWorldPosition.minus(a3.vWorldPosition);
        Vec3f static_AE3388 = a2.vWorldPosition.minus(a1.vWorldPosition);
        float a1a = static_AE3388.x() * a4.x() + static_AE3388.z() * a4.z() + static_AE3388.y() * a4.y();
        double v8 = static_AE3378.x() * a4.x() + static_AE3378.z() * a4.z() + static_AE3378.y() * a4.y();
        if (a1a != 0.0) {
            double v10 = Math.clamp(-(v8 / a1a), 0.0, 1.0);
            lerp(a1, a2, v10, a5);
            return true;
        }
        return v8 < 0.0;
    }

    /**
     * @return                              Whether vector {@code a2 -> a1} is in the same half-space as {@code a3}.
     */
    //----- (0049895A) --------------------------------------------------------
    public static boolean AreVectorsCollinear(RenderVertexSoft a1, RenderVertexSoft a2, Vec3f a3) {
        Vec3f static_F942A0 = a1.vWorldPosition.minus(a2.vWorldPosition);

        float flt_F942B4 = static_F942A0.z() * a3.z() + static_F942A0.y() * a3.y() + static_F942A0.x() * a3.x();
        return flt_F942B4 >= 0;
    }

    /**
     * @param a1                            First decal vertex.
     * @param a2                            Second decal vertex.
     * @param a3                            Face vertex.
     * @param a4                            Vector along the face.
     * @return                              Whether one decal vertex is inside the face edge and the other is outside.
     */
    //----- (004989E1) --------------------------------------------------------
    public static boolean DoDecalVertsNeedClipping(RenderVertexSoft a1, RenderVertexSoft a2, RenderVertexSoft a3,
            Vec3f a4) {
        return AreVectorsCollinear(a1, a3, a4) != AreVectorsCollinear(a2, a3, a4);
    }

    /**
     * Clips a decal to a face.
     *
     * @param a1                            Face vertices.
     * @param uNumVertices                  Face vertex count.
     * @param pNormalX                      Face normal x.
     * @param pNormalY                      Face normal y.
     * @param pNormalZ                      Face normal z.
     * @param pOutVertices                  Decal vertices, clipped in place.
     * @param pOutNumVertices               Decal vertex count.
     * @return                              New decal vertex count.
     */
    //----- (004980B9) --------------------------------------------------------
    public static int ClipVertsToFace(RenderVertexSoft[] a1, int uNumVertices, float pNormalX, float pNormalY,
            float pNormalZ, RenderVertexSoft[] pOutVertices, int pOutNumVertices) {
        RenderVertexSoft stru_AE4BFC = new RenderVertexSoft();
        VertexBuffer static_sub_4980B9_stru_AE3FE8 = new VertexBuffer();

        int v25 = 0;
        if (uNumVertices <= 0)
            return 0;

        for (int i = 0; i < uNumVertices; ++i) {
            RenderVertexSoft v12 = a1[(i + 1) % uNumVertices];
            if (!a1[i].vWorldPosition.equals(v12.vWorldPosition)) {
                double v13 = v12.vWorldPosition.x() - a1[i].vWorldPosition.x();
                double v14 = v12.vWorldPosition.y() - a1[i].vWorldPosition.y();
                double v15 = v12.vWorldPosition.z() - a1[i].vWorldPosition.z();
                ++v25;

                static_sub_4980B9_stru_AE3FE8.uNumVertices = 0;
                // cross product of face normals and vec ab gives vec running along face plane
                Vec3f static_sub_4980B9_stru_AE4BEC = new Vec3f(
                        (float) (pNormalY * v15 - v14 * pNormalZ),
                        (float) (v13 * pNormalZ - v15 * pNormalX),
                        (float) (v14 * pNormalX - v13 * pNormalY));
                if (pOutNumVertices == 0)
                    return 0;

                for (int j = 0; j < pOutNumVertices; ++j) {
                    if (j != 0 && DoDecalVertsNeedClipping(pOutVertices[j - 1], pOutVertices[j], a1[i],
                            static_sub_4980B9_stru_AE4BEC)
                            && AdjustVertToClipEdge(pOutVertices[j - 1], pOutVertices[j], a1[i],
                                    static_sub_4980B9_stru_AE4BEC, stru_AE4BFC))
                        AddVertex(static_sub_4980B9_stru_AE3FE8, stru_AE4BFC);

                    if (AreVectorsCollinear(pOutVertices[j], a1[i], static_sub_4980B9_stru_AE4BEC))
                        AddVertex(static_sub_4980B9_stru_AE3FE8, pOutVertices[j]);
                }

                if (static_sub_4980B9_stru_AE3FE8.uNumVertices == 0)
                    return 0;
                if (DoDecalVertsNeedClipping(pOutVertices[pOutNumVertices - 1], pOutVertices[0], a1[i],
                        static_sub_4980B9_stru_AE4BEC)
                        && AdjustVertToClipEdge(pOutVertices[pOutNumVertices - 1], pOutVertices[0], a1[i],
                                static_sub_4980B9_stru_AE4BEC, stru_AE4BFC))
                    AddVertex(static_sub_4980B9_stru_AE3FE8, stru_AE4BFC);

                for (int j = 0; j < static_sub_4980B9_stru_AE3FE8.uNumVertices; ++j)
                    pOutVertices[j] =
                            withPositionAndUv(pOutVertices[j], static_sub_4980B9_stru_AE3FE8.pVertices[j]);
                pOutNumVertices = static_sub_4980B9_stru_AE3FE8.uNumVertices;
            }
        }

        if (v25 < 3)
            pOutNumVertices = 0;

        return pOutNumVertices;
    }

    private static void lerp(RenderVertexSoft from, RenderVertexSoft to, double t, RenderVertexSoft out) {
        out.vWorldPosition = new Vec3f(
                (float) (from.vWorldPosition.x() + (to.vWorldPosition.x() - from.vWorldPosition.x()) * t),
                (float) (from.vWorldPosition.y() + (to.vWorldPosition.y() - from.vWorldPosition.y()) * t),
                (float) (from.vWorldPosition.z() + (to.vWorldPosition.z() - from.vWorldPosition.z()) * t));
        out.u = (float) (from.u + (to.u - from.u) * t);
        out.v = (float) (from.v + (to.v - from.v) * t);
    }

    private static RenderVertexSoft copyOrNew(RenderVertexSoft vertex) {
        return vertex == null ? new RenderVertexSoft() : vertex.copy();
    }

    private static RenderVertexSoft withPositionAndUv(RenderVertexSoft dst, RenderVertexSoft src) {
        RenderVertexSoft result = copyOrNew(dst);
        result.vWorldPosition = src.vWorldPosition;
        result.u = src.u;
        result.v = src.v;
        return result;
    }

    private static RenderVertexSoft vertexOrZero(RenderVertexSoft[] vertices, int index) {
        if (index >= vertices.length || vertices[index] == null)
            return new RenderVertexSoft();
        return vertices[index];
    }
}
