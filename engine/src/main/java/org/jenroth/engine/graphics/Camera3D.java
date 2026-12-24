package org.jenroth.engine.graphics;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.renderer.Renderer.render;

import org.jenroth.engine.LevelType;
import org.jenroth.engine.MapId;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Planef;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec3f;

public class Camera3D {
    public static final int FRUSTUM_PLANE_COUNT = 4; // Left, right, top and bottom. Near and far are handled separately.

    public static Camera3D pCamera3D = new Camera3D();

    /**
     * 3x3 matrix stored as columns.
     */
    public record Matrix3(Vec3f x, Vec3f y, Vec3f z) {
        public Matrix3() {
            this(new Vec3f(), new Vec3f(), new Vec3f());
        }

        /** Row vector times matrix. */
        public Vec3f leftMultiply(Vec3f v) {
            return new Vec3f(v.dot(x), v.dot(y), v.dot(z));
        }

        /** Matrix times column vector. */
        public Vec3f multiply(Vec3f v) {
            return new Vec3f(x.x() * v.x() + y.x() * v.y() + z.x() * v.z(),
                    x.y() * v.x() + y.y() * v.y() + z.y() * v.z(),
                    x.z() * v.x() + y.z() * v.y() + z.z() * v.z());
        }

        public Matrix3 multiply(Matrix3 r) {
            return new Matrix3(multiply(r.x), multiply(r.y), multiply(r.z));
        }
    }

    /**
     * @param normal                        Plane normal.
     * @param w                             Dot product of the normal and the camera position.
     */
    public record FrustumPlane(Vec3f normal, float w) {
        public FrustumPlane() {
            this(new Vec3f(), 0);
        }
    }

    /**
     * @param inside                        Whether the face passed the culling.
     * @param uNumVertices                  New vertex count.
     */
    public record CullResult(boolean inside, int uNumVertices) {}

    /**
     * @param result                        Whether the vertices were adjusted, or all of them were clipped away.
     * @param uNumVertices                  New vertex count.
     */
    public record ClipResult(boolean result, int uNumVertices) {}

    public Matrix3 ViewMatrix = new Matrix3();
    public FrustumPlane[] FrustumPlanes = {
        new FrustumPlane(), new FrustumPlane(), new FrustumPlane(), new FrustumPlane()
    };

    public float fov_y_deg = 0; // Field of view in vertical direction in degrees for GL.

    // Centre of the game viewport.
    public float screenCenterX = 0;
    public float screenCenterY = 0;

    public float ViewPlaneDistPixels = 0; // Effective focal distance of the camera in screen space pixels.

    // Camera field of view angles in degrees and radians.
    public int odm_fov_deg = 75;
    public float odm_fov_rad = (float) (odm_fov_deg * Math.PI / 180.0f);
    public int blv_fov_deg = 60;
    public float blv_fov_rad = (float) (blv_fov_deg * Math.PI / 180.0f);

    public float aspect = 0; // Game viewport aspect ratio.

    public int _viewYaw = 0;
    public int _viewPitch = 0; // TODO(captainurist): up is negative? wtf???
    public float _yawRotationSine = 0;
    public float _yawRotationCosine = 0;
    public float _pitchRotationSine = 0;
    public float _pitchRotationCosine = 0;

    public Vec3f vCameraPos = new Vec3f();

    //----- (0043643E) --------------------------------------------------------
    public float getMouseInfoDepth() {
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
            return engine.config.gameplay.MouseInfoDepthOutdoor.value();
        } else {
            return engine.config.gameplay.MouseInfoDepthIndoor.value();
        }
    }

    public float getNearClip() {
        return engine.config.graphics.ClipNearDistance.value();
    }

    public float getFarClip() {
        // The cave is one large area so we need to increase the clip distance so that the back of the cave is visible
        // TODO(pskelton): do we want to be overriding the config value here?
        if (engine._currentLoadedMapId == MapId.MAP_WROMTHRAXS_CAVE)
            return 25000.0f;
        return engine.config.graphics.ClipFarDistance.value();
    }

    /**
     * @param pos                           Position in world space.
     * @return                              Position in view space, or {@code null} if it is outside the near and far
     *                                      clip planes.
     */
    public Vec3f viewClip(Vec3f pos) {
        Vec3f outPos = viewTransform(pos);

        return outPos.x() >= getNearClip() && outPos.x() <= getFarClip() ? outPos : null;
    }

    //----- (00436523) --------------------------------------------------------
    public void viewTransform(RenderVertexSoft[] vertex, int uNumVertices) {
        for (int i = 0; i < uNumVertices; ++i)
            vertex[i].vWorldViewPosition = viewTransform(vertex[i].vWorldPosition);
    }

    public Vec3f viewTransform(Vec3f pos) {
        Vec3f camtovert = pos.minus(pCamera3D.vCameraPos);

        // TODO(pskelton): swap components to match expectation - eg x is depth make it z
        return ViewMatrix.leftMultiply(camtovert);
    }

    //----- (00438258) --------------------------------------------------------
    public boolean isFaceFacedToCamera(BLVFace pFace) {
        Planef plane = pFace.facePlane;
        return plane.dist() +
                pCamera3D.vCameraPos.z() * plane.normal().z() +
                pCamera3D.vCameraPos.y() * plane.normal().y() +
                pCamera3D.vCameraPos.x() * plane.normal().x() >
                0.0f;
    }

    //----- (00437AB5) --------------------------------------------------------
    public void doDrawDebugLineSw(RenderVertexSoft pLineBegin, Color sStartDiffuse32, RenderVertexSoft pLineEnd,
            Color sEndDiffuse32, float z_stuff) {
        RenderVertexSoft[] a1 = {new RenderVertexSoft(), new RenderVertexSoft()};

        a1[0].vWorldPosition = pLineBegin.vWorldPosition;
        a1[1].vWorldPosition = pLineEnd.vWorldPosition;
        if (isFaceInCameraFrustum(a1, 2)) {
            viewTransform(a1, 2);
            project(a1, 2, false);

            render.beginLines2D();
            render.rasterLine2D(a1[0].vWorldViewProj.toInt(), a1[1].vWorldViewProj.toInt(), sStartDiffuse32,
                    sEndDiffuse32);
            render.endLines2D();
        }
    }

    //----- (004379EE) --------------------------------------------------------
    public void debugOutlineSw(RenderVertexSoft[] a2, int uNumVertices, Color uDiffuse32, float a5) {
        if (uNumVertices == 0)
            return;
        for (int i = 0; i < uNumVertices - 1; i++)
            doDrawDebugLineSw(a2[i], uDiffuse32, a2[i + 1], uDiffuse32, a5);
        doDrawDebugLineSw(a2[uNumVertices - 1], uDiffuse32, a2[0], uDiffuse32, a5);
    }

    public static final double VANILLA_VIEWPORT_ASPECT = 461.0 / 345.0;

    public static float computeViewPlaneDist(int vpW, int vpH, float fovRad, boolean horPlus) {
        double halfFovTan = Math.tan(fovRad / 2.0);
        if (horPlus) {
            double halfTanY = halfFovTan / VANILLA_VIEWPORT_ASPECT;
            return (float) ((double) vpH * 0.5 / halfTanY);
        }
        return (float) ((double) vpW * 0.5 / halfFovTan);
    }

    //----- (004376E7) --------------------------------------------------------
    public void createViewMatrixAndProjectionScale() {
        // set up view transform matrix (NB orig game has y rotation direction reversed)
        float cos_y1 = _pitchRotationCosine, sin_y1 = _pitchRotationSine;
        float cos_z1 = _yawRotationCosine, sin_z1 = _yawRotationSine;

        // right handed co-ord system
        // world +ve x east, +ve y north, +ve z up
        // view +ve x in, +ve y left, +ve z up

        Matrix3 newpitch = new Matrix3(new Vec3f(cos_y1, 0, -sin_y1), new Vec3f(0, 1, 0),
                new Vec3f(sin_y1, 0, cos_y1));
        Matrix3 newyaw = new Matrix3(new Vec3f(cos_z1, sin_z1, 0), new Vec3f(-sin_z1, cos_z1, 0),
                new Vec3f(0, 0, 1));

        ViewMatrix = newyaw.multiply(newpitch);

        // TODO(pskelton): fov calcs only need recalculating on level change or if we add config option
        // fov projection calcs
        float fovRad = uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR ? blv_fov_rad : odm_fov_rad;
        boolean horPlus = render != null && render.isWidescreenActive() && render.activeUiOffsetX() == 0;
        ViewPlaneDistPixels = computeViewPlaneDist(pViewport.w(), pViewport.h(), fovRad, horPlus);

        // calculate vertical FOV in degrees for GL rendering
        fov_y_deg = (float) ((180.0 / Math.PI) * 2.0
                * Math.atan((pViewport.h() / 2.0) / pCamera3D.ViewPlaneDistPixels));

        screenCenterX = pViewport.center().x();
        screenCenterY = pViewport.center().y() - pViewport.y();

        aspect = pViewport.w() / (float) pViewport.h();
    }

    //----- (004374E8) --------------------------------------------------------
    public void buildViewFrustum() {
        float HalfAngleX;
        if (pCamera3D.ViewPlaneDistPixels > 0.0f) {
            HalfAngleX = (float) ((Math.PI / 2.0)
                    - Math.atan((pViewport.w() / 2.0) / pCamera3D.ViewPlaneDistPixels));
        } else {
            HalfAngleX = (float) ((Math.PI / 2.0)
                    - ((uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR ? blv_fov_rad : odm_fov_rad) / 2.0));
        }
        float HalfAngleY = (float) ((Math.PI / 2.0)
                - Math.atan((pViewport.h() / 2.0) / pCamera3D.ViewPlaneDistPixels));

        // rotate (1,0,0) around z
        float cosX = (float) Math.cos(HalfAngleX);
        float sinX = (float) Math.sin(HalfAngleX);
        FrustumPlanes[0] = makeFrustumPlane(new Vec3f(cosX, -sinX, 0));
        FrustumPlanes[1] = makeFrustumPlane(new Vec3f(cosX, sinX, 0));

        // rotate (1,0,0) around y
        float cosY = (float) Math.cos(HalfAngleY);
        float sinY = (float) Math.sin(HalfAngleY);
        FrustumPlanes[2] = makeFrustumPlane(new Vec3f(cosY, 0, -sinY));
        FrustumPlanes[3] = makeFrustumPlane(new Vec3f(cosY, 0, sinY));
    }

    private FrustumPlane makeFrustumPlane(Vec3f planeVec) {
        Vec3f normal = ViewMatrix.multiply(planeVec);
        return new FrustumPlane(normal, normal.dot(vCameraPos));
    }

    /**
     * @param pInVertices                   Face vertices in world space.
     * @param uNumVertices                  Vertex count.
     * @return                              Whether the face is approximately inside the camera frustum. Each plane is
     *                                      tested independently, so a face outside a frustum corner can still pass.
     */
    //----- (00437285) --------------------------------------------------------
    public boolean isFaceInCameraFrustum(RenderVertexSoft[] pInVertices, int uNumVertices) {
        if (uNumVertices <= 0)
            return false;

        boolean inside = false;
        for (int p = 0; p < 4; p++) {
            inside = false;
            for (int v = 0; v < uNumVertices; v++) {
                float pLinelength1 = pInVertices[v].vWorldPosition.dot(FrustumPlanes[p].normal);

                inside = pLinelength1 >= FrustumPlanes[p].w;
                // break early when one passing vert is found for this plane
                if (inside)
                    break;
            }
            // reject poly if not a single point is inside this plane
            if (!inside)
                break;
        }

        return inside;
    }

    // used for culling to supplied portal frustums
    // very sloppy check when using early break - different points could be passing plane checks
    // NB only reliable where size of face is small in relation to size frustum
    public CullResult cullFaceToFrustum(RenderVertexSoft[] a1, int uNumVertices, RenderVertexSoft[] pVertices,
            Planef[] frustum, int NumFrustumPlanes) {
        if (NumFrustumPlanes <= 0)
            return new CullResult(false, uNumVertices);
        if (uNumVertices <= 0)
            return new CullResult(false, uNumVertices);
        if (frustum == null)
            return new CullResult(true, uNumVertices);

        boolean inside = false;
        for (int p = 0; p < NumFrustumPlanes; p++) {
            inside = false;
            for (int v = 0; v < uNumVertices; v++) {
                float pLinelength1 = a1[v].vWorldPosition.dot(frustum[p].normal());

                inside = (pLinelength1 + 5.0) >= -frustum[p].dist(); // added 5 for a bit of epsilon
                // break early when one passing vert is found for this plane
                if (inside)
                    break; // true for early break -  false for all points must be in
            }
            // reject poly if not a single point is inside this plane
            if (!inside)
                break;
        }

        if (!inside)
            return new CullResult(false, 0);

        // copy in vcerts
        for (int i = 0; i < uNumVertices; i++)
            pVertices[i] = a1[i].copy();
        return new CullResult(true, uNumVertices);
    }

    public ClipResult clipFaceToFrustum(RenderVertexSoft[] pInVertices, int uNumVertices,
            RenderVertexSoft[] pVertices, Planef[] CameraFrustrum) {
        boolean VertsAdjusted = false;
        RenderVertexSoft[] sr_vertices_50D9D8 = new RenderVertexSoft[64];
        final int MinVertsAllowed = 3;

        for (int i = 0; i < FRUSTUM_PLANE_COUNT; ++i) { // cycle through left,right, top, bottom planes
            RenderVertexSoft[] v14;
            RenderVertexSoft[] v15;
            if (i % 2 != 0) {
                v14 = pInVertices;
                v15 = sr_vertices_50D9D8;
            } else {
                v15 = pInVertices;
                v14 = sr_vertices_50D9D8;
            }

            if (i == FRUSTUM_PLANE_COUNT - 1)
                v14 = pVertices;

            ClippingFunctions.PlaneClipResult clipped = ClippingFunctions.clipVertsToFrustumPlane(v15, uNumVertices,
                    v14, CameraFrustrum[i].normal(), -CameraFrustrum[i].dist());
            uNumVertices = clipped.pOutNumVertices();
            VertsAdjusted |= clipped.VertsAdjusted();

            if (uNumVertices < MinVertsAllowed)
                return new ClipResult(true, 0);
        }
        return new ClipResult(VertsAdjusted, uNumVertices);
    }

    public Vec2f project(Vec3f pos) {
        float viewscalefactor = ViewPlaneDistPixels / pos.x();
        return new Vec2f(pViewport.center().x() - viewscalefactor * pos.y(),
                pViewport.center().y() - viewscalefactor * pos.z());
    }

    public Vec2f fitToViewport(Vec2f projPos) {
        float minX = pViewport.x();
        float maxX = pViewport.x() + pViewport.w() - 1;
        float minY = pViewport.y();
        float maxY = pViewport.y() + pViewport.h() - 1;

        return new Vec2f(Math.clamp(projPos.x(), minX, maxX), Math.clamp(projPos.y(), minY, maxY));
    }

    public void project(RenderVertexSoft[] pVertices, int uNumVertices) {
        project(pVertices, uNumVertices, false);
    }

    //----- (00436BB7) --------------------------------------------------------
    public void project(RenderVertexSoft[] pVertices, int uNumVertices, boolean fit_into_viewport) {
        for (int i = 0; i < uNumVertices; ++i) {
            RenderVertexSoft v = pVertices[i];

            v.vWorldViewProj = project(v.vWorldViewPosition);
            if (fit_into_viewport)
                v.vWorldViewProj = fitToViewport(v.vWorldViewProj);
        }
    }

    public void calculateRotations(int cameraYaw, int cameraPitch) {
        // NB original game inverts rotation direction of y axis
        _viewPitch = -cameraPitch; // pitch
        _viewYaw = cameraYaw; // yaw

        _yawRotationSine = (float) Math.sin((2 * Math.PI) * _viewYaw / 2048.0);
        _yawRotationCosine = (float) Math.cos((2 * Math.PI) * _viewYaw / 2048.0);

        _pitchRotationSine = (float) Math.sin((2 * Math.PI) * _viewPitch / 2048.0);
        _pitchRotationCosine = (float) Math.cos((2 * Math.PI) * _viewPitch / 2048.0);
    }

    /**
     * @return                              Zero if no vertex is beyond the near clip plane, {@code uNumVertices}
     *                                      otherwise.
     */
    public int cullByNearClip(RenderVertexSoft[] pverts, int uNumVertices) {
        float near = getNearClip();

        for (int i = 0; i < uNumVertices; ++i)
            if (pverts[i].vWorldViewPosition.x() > near)
                return uNumVertices;

        return 0;
    }

    /**
     * @return                              Zero if no vertex is before the far clip plane, {@code uNumVertices}
     *                                      otherwise.
     */
    public int cullByFarClip(RenderVertexSoft[] pverts, int uNumVertices) {
        float far = getFarClip();

        for (int i = 0; i < uNumVertices; ++i)
            if (pverts[i].vWorldViewPosition.x() < far)
                return uNumVertices;

        return 0;
    }
}
