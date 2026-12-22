package org.jenroth.engine.graphics;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Mm7_data.flt_4D84E8;
import static org.jenroth.engine.graphics.Camera3D.pCamera3D;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_XY_PLANE;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_XZ_PLANE;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_YZ_PLANE;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.library.logger.Logger.MM_INFO;

import org.jenroth.engine.MapEnums;
import org.jenroth.library.geometry.Planef;
import org.jenroth.library.geometry.Vec3f;

/**
 * Builds the view frustum through an indoor portal face.
 */
public final class PortalFunctions {
    private PortalFunctions() {}

    private static int _49CE9E_sub0_x(RenderVertexSoft[] pVertices, int uNumVertices, float test_val) {
        float max_val = Float.MAX_VALUE;
        int idx = -1;

        for (int i = 0; i < uNumVertices; ++i) {
            float temp_val = Math.abs(pVertices[i].vWorldPosition.x() - test_val);
            if (temp_val < max_val) {
                max_val = temp_val;
                idx = i;
            }
        }
        return idx;
    }

    private static int _49CE9E_sub0_y(RenderVertexSoft[] pVertices, int uNumVertices, float test_val) {
        float max_val = Float.MAX_VALUE;
        int idx = -1;

        for (int i = 0; i < uNumVertices; ++i) {
            float temp_val = Math.abs(pVertices[i].vWorldPosition.y() - test_val);
            if (temp_val < max_val) {
                max_val = temp_val;
                idx = i;
            }
        }
        return idx;
    }

    private static int _49CE9E_sub0_z(RenderVertexSoft[] pVertices, int uNumVertices, float test_val) {
        float max_val = Float.MAX_VALUE;
        int idx = -1;

        for (int i = 0; i < uNumVertices; ++i) {
            float temp_val = Math.abs(pVertices[i].vWorldPosition.z() - test_val);
            if (temp_val < max_val) {
                max_val = temp_val;
                idx = i;
            }
        }
        return idx;
    }

    /**
     * @param pFace                         Portal face.
     * @param pVertices                     Clipped portal vertices.
     * @param uNumVertices                  Vertex count.
     * @param pOutLimits                    Receives the four vertices closest to the face limits.
     */
    //----- (0049CE9E) --------------------------------------------------------
    public static void _49CE9E(BLVFace pFace, RenderVertexSoft[] pVertices, int uNumVertices,
            RenderVertexSoft[] pOutLimits) {
        RenderVertexSoft[] pLimits = new RenderVertexSoft[4];
        CalcPolygonLimits(pFace, pLimits);

        float x0 = pLimits[0].vWorldPosition.x(), y0 = pLimits[0].vWorldPosition.y();
        float x2 = pLimits[2].vWorldPosition.x(), y2 = pLimits[2].vWorldPosition.y();
        float y1 = pLimits[1].vWorldPosition.y(), z1 = pLimits[1].vWorldPosition.z();
        float y3 = pLimits[3].vWorldPosition.y(), z3 = pLimits[3].vWorldPosition.z();
        if (pFace.attributes.has(FACE_XY_PLANE)) {
            pOutLimits[0] = pVertices[_49CE9E_sub0_x(pVertices, uNumVertices, x0)].copy();
            pOutLimits[2] = pVertices[_49CE9E_sub0_x(pVertices, uNumVertices, x2)].copy();
            pOutLimits[1] = pVertices[_49CE9E_sub0_y(pVertices, uNumVertices, y1)].copy();
            pOutLimits[3] = pVertices[_49CE9E_sub0_y(pVertices, uNumVertices, y3)].copy();
        } else if (pFace.attributes.has(FACE_XZ_PLANE)) {
            pOutLimits[0] = pVertices[_49CE9E_sub0_x(pVertices, uNumVertices, x0)].copy();
            pOutLimits[2] = pVertices[_49CE9E_sub0_x(pVertices, uNumVertices, x2)].copy();
            pOutLimits[1] = pVertices[_49CE9E_sub0_z(pVertices, uNumVertices, z1)].copy();
            pOutLimits[3] = pVertices[_49CE9E_sub0_z(pVertices, uNumVertices, z3)].copy();
        } else if (pFace.attributes.has(FACE_YZ_PLANE)) {
            pOutLimits[0] = pVertices[_49CE9E_sub0_y(pVertices, uNumVertices, y0)].copy();
            pOutLimits[2] = pVertices[_49CE9E_sub0_y(pVertices, uNumVertices, y2)].copy();
            pOutLimits[1] = pVertices[_49CE9E_sub0_z(pVertices, uNumVertices, z1)].copy();
            pOutLimits[3] = pVertices[_49CE9E_sub0_z(pVertices, uNumVertices, z3)].copy();
        }
    }

    /**
     * @param pFace                         Indoor face.
     * @param pOutVertices                  Receives the face vertices with the minimal and maximal coordinates on the
     *                                      face's primary plane, as min u, min v, max u and max v.
     */
    //----- (0049D379) --------------------------------------------------------
    public static void CalcPolygonLimits(BLVFace pFace, RenderVertexSoft[] pOutVertices) {
        FlatFace points = new FlatFace();
        pFace.Flatten(points, MapEnums.MODEL_INDOOR);

        float x_min = points.u[0];
        int x_min_idx = 0;

        float x_max = points.u[0];
        int x_max_idx = 0;

        float y_min = points.v[0];
        int y_min_idx = 0;

        float y_max = points.v[0];
        int y_max_idx = 0;

        for (int i = 0; i < pFace.vertexIds.length; ++i) {
            if (points.u[i] < x_min) {
                x_min = points.u[i];
                x_min_idx = i;
            }
            if (points.u[i] > x_max) {
                x_max = points.u[i];
                x_max_idx = i;
            }

            if (points.v[i] < y_min) {
                y_min = points.v[i];
                y_min_idx = i;
            }
            if (points.v[i] > y_max) {
                y_max = points.v[i];
                y_max_idx = i;
            }
        }

        pOutVertices[0] = vertexAt(pIndoor.vertices.get(pFace.vertexIds[x_min_idx]));
        pOutVertices[1] = vertexAt(pIndoor.vertices.get(pFace.vertexIds[y_min_idx]));
        pOutVertices[2] = vertexAt(pIndoor.vertices.get(pFace.vertexIds[x_max_idx]));
        pOutVertices[3] = vertexAt(pIndoor.vertices.get(pFace.vertexIds[y_max_idx]));
    }

    private static RenderVertexSoft vertexAt(Vec3f pos) {
        RenderVertexSoft result = new RenderVertexSoft();
        result.vWorldPosition = pos;
        return result;
    }

    //----- (0049C9E3) --------------------------------------------------------
    public static boolean CalcFaceBounding(BLVFace pFace, RenderVertexSoft[] pFaceLimits, int uNumVertices,
            RenderVertexSoft[] pOutBounding) {
        Vec3f a1;
        float var_28;
        float var_24;
        // TODO(captainurist): code looks very similar to stru314::computeBasis
        switch (pFace.polygonType) {
            case POLYGON_VerticalWall -> {
                // Polygon direction.
                a1 = new Vec3f(-pFace.facePlane.normal().y(), pFace.facePlane.normal().x(), 0).normalized();
                var_28 = 0;
                var_24 = 1;
            }
            case POLYGON_Floor, POLYGON_Ceiling -> {
                a1 = new Vec3f(1, 0, 0);
                var_28 = 1;
                var_24 = 0;
            }
            default -> {
                assert false;
                return false;
            }
        }

        float face_center_x = 0;
        float face_center_y = 0;
        float face_center_z = 0;
        float a3 = 0;
        float var_8 = 0;

        Vec3f limit0 = pFaceLimits[0].vWorldPosition;
        Vec3f limit1 = pFaceLimits[1].vWorldPosition;
        Vec3f limit2 = pFaceLimits[2].vWorldPosition;
        Vec3f limit3 = pFaceLimits[3].vWorldPosition;

        if (pFace.attributes.has(FACE_XY_PLANE)) {
            face_center_x = (limit0.x() + limit2.x()) / 2;
            face_center_y = (limit3.y() + limit1.y()) / 2;
            face_center_z = (limit0.z() + limit2.z()) / 2;

            a3 = face_center_x - limit0.x();
            var_8 = face_center_y - limit1.y();
        }
        if (pFace.attributes.has(FACE_XZ_PLANE)) {
            face_center_x = (limit0.x() + limit2.x()) / 2;
            face_center_y = (limit0.y() + limit2.y()) / 2;
            face_center_z = (limit1.z() + limit3.z()) / 2;

            a3 = face_center_x - limit0.x();
            var_8 = face_center_z - limit1.z();

            if (pFace.polygonType == PolygonType.POLYGON_VerticalWall)
                a3 /= a1.x();
        }
        if (pFace.attributes.has(FACE_YZ_PLANE)) {
            face_center_x = (limit0.x() + limit2.x()) / 2;
            face_center_y = (limit0.y() + limit2.y()) / 2;
            face_center_z = (limit1.z() + limit3.z()) / 2;

            a3 = face_center_y - limit0.y();
            var_8 = face_center_z - limit1.z();
            // [0.5]
            if (pFace.polygonType == PolygonType.POLYGON_VerticalWall && a1.x() != 1.0f)
                a3 /= a1.y();
        }

        pOutBounding[0].vWorldPosition = new Vec3f(
                face_center_x - a3 * a1.x() + var_8 * flt_4D84E8,
                face_center_y - a3 * a1.y() + var_8 * var_28,
                face_center_z - a3 * a1.z() + var_8 * var_24);
        pOutBounding[1].vWorldPosition = new Vec3f(
                face_center_x - a3 * a1.x() - var_8 * flt_4D84E8,
                face_center_y - a3 * a1.y() - var_8 * var_28,
                face_center_z - a3 * a1.z() - var_8 * var_24);
        pOutBounding[2].vWorldPosition = new Vec3f(
                face_center_x + a3 * a1.x() - var_8 * flt_4D84E8,
                face_center_y + a3 * a1.y() - var_8 * var_28,
                face_center_z + a3 * a1.z() - var_8 * var_24);
        pOutBounding[3].vWorldPosition = new Vec3f(
                face_center_x + a3 * a1.x() + var_8 * flt_4D84E8,
                face_center_y + a3 * a1.y() + var_8 * var_28,
                face_center_z + a3 * a1.z() + var_8 * var_24);

        a1 = pFace.facePlane.normal();

        Vec3f v25 = pOutBounding[0].vWorldPosition;
        float _dp = (v25.x() - pCamera3D.vCameraPos.x()) * a1.x()
                + (v25.y() - pCamera3D.vCameraPos.y()) * a1.y()
                + (v25.z() - pCamera3D.vCameraPos.z()) * a1.z();
        if (Math.abs(_dp) < 1e-6f) {
            MM_INFO("Epsilon check");
            RenderVertexSoft temp = pOutBounding[1];
            pOutBounding[1] = pOutBounding[3];
            pOutBounding[3] = temp;
        }

        // show portal outlines debug
        if (engine.config.debug.PortalOutlines.value()) {
            // portal bounding
            pCamera3D.debug_outline_sw(pOutBounding, uNumVertices, colorTable.NeonGreen, 0.00019999999f);

            // portal normal
            Vec3f face_center = new Vec3f(face_center_x, face_center_y, face_center_z);
            pCamera3D.do_draw_debug_line_sw(vertexAt(face_center), colorTable.White,
                    vertexAt(face_center.plus(a1.times(400.0f))), colorTable.Yellow, 0);
        }

        return true;
    }

    /**
     * @param pFace                         Portal face.
     * @param pVertices                     Portal vertices clipped to the current frustum.
     * @param pNumVertices                  Vertex count.
     * @param pOutFrustum                   Receives the four planes of the frustum through the portal.
     * @return                              Whether the frustum was built.
     */
    //----- (0049C5DA) --------------------------------------------------------
    public static boolean CalcPortalShapePoly(BLVFace pFace, RenderVertexSoft[] pVertices, int pNumVertices,
            Planef[] pOutFrustum) {
        // calc poly limits
        RenderVertexSoft[] pLimits = {new RenderVertexSoft(), new RenderVertexSoft(), new RenderVertexSoft(),
            new RenderVertexSoft()};
        _49CE9E(pFace, pVertices, pNumVertices, pLimits);

        RenderVertexSoft[] bounding = {new RenderVertexSoft(), new RenderVertexSoft(), new RenderVertexSoft(),
            new RenderVertexSoft()};

        if (!CalcFaceBounding(pFace, pLimits, 4, bounding))
            return false;

        pCamera3D.ViewTransform(bounding, 4);
        pCamera3D.Project(bounding, 4);

        // make sure frustum planes will be on correct side
        if (bounding[0].vWorldViewProj.x() > bounding[3].vWorldViewProj.x()) {
            RenderVertexSoft[] temp = bounding.clone();
            bounding[0] = temp[3];
            bounding[2] = temp[1];
            bounding[3] = temp[0];
            bounding[1] = temp[2];
        }

        // calculate the new frustum for this portal
        return CalcPortalFrustum(bounding, pOutFrustum);
    }

    //----- (0049C720) --------------------------------------------------------
    public static boolean CalcPortalFrustum(RenderVertexSoft[] pFaceBounding, Planef[] pPortalDataFrustum) {
        Vec3f pRayStart = pCamera3D.vCameraPos;

        return CalcPortalFrustumPlane(pFaceBounding[1], pFaceBounding[0], pRayStart, pPortalDataFrustum, 0)
                && CalcPortalFrustumPlane(pFaceBounding[3], pFaceBounding[2], pRayStart, pPortalDataFrustum, 1)
                && CalcPortalFrustumPlane(pFaceBounding[0], pFaceBounding[3], pRayStart, pPortalDataFrustum, 2)
                && CalcPortalFrustumPlane(pFaceBounding[2], pFaceBounding[1], pRayStart, pPortalDataFrustum, 3);
    }

    /**
     * @param pFaceBounding1                First corner.
     * @param pFaceBounding2                Second corner.
     * @param pRayStart                     Camera position.
     * @param pPortalDataFrustum            Frustum to write into.
     * @param planeIndex                    Index of the plane through the camera and both corners.
     * @return                              Whether the plane is not degenerate and was written.
     */
    //----- (0049C7C5) --------------------------------------------------------
    public static boolean CalcPortalFrustumPlane(RenderVertexSoft pFaceBounding1, RenderVertexSoft pFaceBounding2,
            Vec3f pRayStart, Planef[] pPortalDataFrustum, int planeIndex) {
        Vec3f ray_dir = pFaceBounding1.vWorldPosition.minus(pRayStart); // get ray for cmera to bounding1
        Vec3f pRay2 = ray_dir.cross(pFaceBounding2.vWorldPosition.minus(pFaceBounding1.vWorldPosition));

        float sqr_mag = pRay2.x() * pRay2.x() + pRay2.y() * pRay2.y() + pRay2.z() * pRay2.z();
        if (Math.abs(sqr_mag) > 1e-6f) {
            float inv_mag = 1.0f / (float) Math.sqrt(sqr_mag);
            pRay2 = pRay2.times(inv_mag).normalized();

            pPortalDataFrustum[planeIndex] = new Planef(pRay2, -pRayStart.dot(pRay2));
            return true;
        }
        return false;
    }
}
