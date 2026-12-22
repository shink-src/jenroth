package org.jenroth.engine.graphics;

import org.jenroth.engine.MapEnums;
import org.jenroth.engine.evt.Processor;
import org.jenroth.library.geometry.BBoxf;
import org.jenroth.library.geometry.PlaneZCalcf;
import org.jenroth.library.geometry.Planef;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;
import org.jenroth.utility.math.FloatUtils;

import java.util.List;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.tables.TextureFrameTable.pTextureFrameTable;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_ANIMATED;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_CLICKABLE;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_ETHEREAL;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_FlipNormalU;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_FlipNormalV;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_INDOOR_SKY;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_IsFluid;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_IsInvisible;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_IsPortal;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_PRESSURE_PLATE;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_XY_PLANE;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_XZ_PLANE;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_YZ_PLANE;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;

public class BLVFace {
    /**
     * Texture U and V axes of a face.
     */
    public record TextureUV(Vec3f u, Vec3f v) {}

    public Planef facePlane = new Planef();
    public PlaneZCalcf zCalc = new PlaneZCalcf();
    public Flags<FaceAttribute> attributes = Flags.none();

    /**
     * Indices into the vertex array for this face's vertices. Indoor faces index {@code IndoorLocation::vertices},
     * outdoor faces index {@code OutdoorLocation::vertices}.
     */
    public int[] vertexIds = new int[0];

    /** U (horizontal) texture coordinates for each vertex, in texture pixels. */
    public short[] textureUs = new short[0];

    /** V (vertical) texture coordinates for each vertex, in texture pixels. */
    public short[] textureVs = new short[0];

    public GraphicsImage texture; // Face texture, or empty if this face is animated.
    public int animationId = 0; // Index into pTextureFrameTable for animated faces.
    public int texunit = -1;
    public int texlayer = -1;

    public int sectorId = 0;
    public int backSectorId = 0;
    public BBoxf boundingBox = new BBoxf();
    public PolygonType polygonType = PolygonType.POLYGON_Invalid;

    public int faceId; // Index into IndoorLocation::faces or OutdoorLocation::faces.
    public int additionalBitmapId; // TODO(captainurist): why is this one unused?
    public short textureDeltaU;
    public short textureDeltaV;
    public short cogNumber;
    public int eventId;

    /**
     * @return                              Texture U and V axes for this face.
     */
    //----- (00498A41) --------------------------------------------------------
    public TextureUV textureUV() {
        // TODO(captainurist): code looks very similar to stru314::computeBasis
        Vec3f u = new Vec3f();
        Vec3f v = new Vec3f();
        Vec3f normal = facePlane.normal();

        if (polygonType == PolygonType.POLYGON_VerticalWall) {
            u = new Vec3f(-normal.y(), normal.x(), 0);
            v = new Vec3f(0, 0, -1);
        } else if (polygonType == PolygonType.POLYGON_Floor || polygonType == PolygonType.POLYGON_Ceiling) {
            u = new Vec3f(1, 0, 0);
            v = new Vec3f(0, -1, 0);
        } else if (polygonType == PolygonType.POLYGON_InBetweenFloorAndWall ||
                polygonType == PolygonType.POLYGON_InBetweenCeilingAndWall) {
            if (Math.abs(normal.z()) < 0.70863342285f) { // Was 46441 fixpoint
                u = new Vec3f(-normal.y(), normal.x(), 0).normalized();
                v = new Vec3f(0, 0, -1);
            } else {
                u = new Vec3f(1, 0, 0);
                v = new Vec3f(0, -1, 0);
            }
        }

        if (attributes.has(FACE_FlipNormalU))
            u = u.negated();
        if (attributes.has(FACE_FlipNormalV))
            v = v.negated();
        return new TextureUV(u, v);
    }

    public void SetTexture(String filename) {
        if (IsAnimated()) {
            animationId = pTextureFrameTable.animationId(filename);
            if (animationId != -1)
                return;

            // Failed to find animated texture so disable
            ToggleIsAnimated();
        }

        texture = assets.getBitmap(filename);
        texlayer = -1;
        texunit = -1;
    }

    //----- (004AE5BA) --------------------------------------------------------
    public GraphicsImage GetTexture() {
        if (IsAnimated())
            return pTextureFrameTable.animationFrame(animationId, animTimer.time());
        return texture;
    }

    public boolean Invisible() {
        return attributes.has(FACE_IsInvisible);
    }

    public boolean Visible() {
        return !Invisible();
    }

    public boolean isPortal() {
        return attributes.has(FACE_IsPortal);
    }

    public boolean isFluid() {
        return attributes.has(FACE_IsFluid);
    }

    public boolean Indoor_sky() {
        return attributes.has(FACE_INDOOR_SKY);
    }

    public boolean Clickable() {
        return attributes.has(FACE_CLICKABLE);
    }

    public boolean Pressure_Plate() {
        return attributes.has(FACE_PRESSURE_PLATE);
    }

    public boolean Ethereal() {
        return attributes.has(FACE_ETHEREAL);
    }

    public boolean IsAnimated() {
        return attributes.has(FACE_ANIMATED);
    }

    public void ToggleIsAnimated() {
        attributes = attributes.with(FACE_ANIMATED, !attributes.has(FACE_ANIMATED));
    }

    public void Flatten(FlatFace points, int model_idx) {
        Flatten(points, model_idx, Flags.none());
    }

    /**
     * @param points                        Coordinate storage. The storage is populated by the coordinates of this
     *                                      face's vertices projected onto this face's primary plane.
     * @param model_idx                     Model that this face belongs to, or {@code MODEL_INDOOR} for faces in
     *                                      indoor locations.
     * @param override_plane                Plane override.
     * @see BLVFace#Contains
     */
    public void Flatten(FlatFace points, int model_idx, Flags<FaceAttribute> override_plane) {
        assert isPlaneOverride(override_plane);

        Flags<FaceAttribute> plane = override_plane;
        if (plane.isEmpty())
            plane = attributes.and(Flags.of(FACE_XY_PLANE, FACE_YZ_PLANE, FACE_XZ_PLANE));

        List<Vec3f> vertices = model_idx == MapEnums.MODEL_INDOOR ? pIndoor.vertices : pOutdoor.vertices;
        for (int i = 0; i < vertexIds.length; i++) {
            Vec3f vertex = vertices.get(vertexIds[i]);
            if (plane.has(FACE_XY_PLANE)) {
                points.u[i] = vertex.x();
                points.v[i] = vertex.y();
            } else if (plane.has(FACE_XZ_PLANE)) {
                points.u[i] = vertex.x();
                points.v[i] = vertex.z();
            } else {
                points.u[i] = vertex.y();
                points.v[i] = vertex.z();
            }
        }
    }

    public boolean Contains(Vec3f pos, int model_idx) {
        return Contains(pos, model_idx, 0, Flags.none());
    }

    public boolean Contains(Vec3f pos, int model_idx, int slack) {
        return Contains(pos, model_idx, slack, Flags.none());
    }

    /**
     * @param pos                           Point to check.
     * @param model_idx                     Model that this face belongs to, or {@code MODEL_INDOOR} for faces in
     *                                      indoor locations.
     * @param slack                         If a point is at most {@code slack} units away from the edge, it'll still
     *                                      be considered to be lying on the edge.
     * @param override_plane                Plane override. By default the check is performed in the face's primary
     *                                      plane that is set in attributes, but this behavior can be overridden by
     *                                      e.g. passing {@code FACE_XY_PLANE}.
     * @return                              Whether the point lies inside this polygon, if projected on the face's
     *                                      primary plane.
     */
    public boolean Contains(Vec3f pos, int model_idx, int slack, Flags<FaceAttribute> override_plane) {
        assert isPlaneOverride(override_plane);

        if (vertexIds.length < 3)
            return false; // This does happen.

        Flags<FaceAttribute> plane = override_plane;
        if (plane.isEmpty())
            plane = attributes.and(Flags.of(FACE_XY_PLANE, FACE_YZ_PLANE, FACE_XZ_PLANE));

        FlatFace points = new FlatFace();
        Flatten(points, model_idx, plane);

        float u;
        float v;
        if (plane.has(FACE_XY_PLANE)) {
            u = pos.x();
            v = pos.y();
        } else if (plane.has(FACE_YZ_PLANE)) {
            u = pos.y();
            v = pos.z();
        } else {
            u = pos.x();
            v = pos.z();
        }

        // The polygons we're dealing with are convex, so instead of the usual ray casting algorithm we can simply
        // check that the point in question lies on the same side relative to all of the polygon's edges.
        int sign = 0;
        for (int i = 0, j = vertexIds.length - 1; i < vertexIds.length; j = i++) {
            float a_u = points.u[j] - points.u[i];
            float a_v = points.v[j] - points.v[i];
            float b_u = u - points.u[i];
            float b_v = v - points.v[i];
            float cross_product = a_u * b_v - a_v * b_u; // That's |a| * |b| * sin(a,b)
            if (FloatUtils.fuzzyIsNull(cross_product))
                continue;

            if (slack > 0) {
                // distance(point, line) = (a x b) / |a|,
                // so the condition below just checks that distance is less than slack.
                float a_len_sqr = a_u * a_u + a_v * a_v;
                if (cross_product * cross_product < a_len_sqr * slack * slack)
                    continue;
            }

            int cross_sign = cross_product > 0 ? 1 : -1;

            if (sign == 0) {
                sign = cross_sign;
            } else if (sign != cross_sign) {
                return false;
            }
        }

        // sign == 0 means we got an invalid polygon, so we return false in this case
        // (invalid polygons don't contain points).
        return sign != 0;
    }

    public boolean hasHintOnlyEvent() {
        return Processor.isHintOnlyEvent(eventId);
    }

    private static boolean isPlaneOverride(Flags<FaceAttribute> plane) {
        return plane.isEmpty() || plane.equals(Flags.of(FACE_XY_PLANE)) || plane.equals(Flags.of(FACE_YZ_PLANE)) ||
                plane.equals(Flags.of(FACE_XZ_PLANE));
    }
}
