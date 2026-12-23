package org.jenroth.engine.graphics;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.LevelType.LEVEL_INDOOR;
import static org.jenroth.engine.LevelType.LEVEL_OUTDOOR;
import static org.jenroth.engine.ObjectType.OBJECT_Actor;
import static org.jenroth.engine.ObjectType.OBJECT_Decoration;
import static org.jenroth.engine.ObjectType.OBJECT_Door;
import static org.jenroth.engine.ObjectType.OBJECT_Face;
import static org.jenroth.engine.ObjectType.OBJECT_None;
import static org.jenroth.engine.ObjectType.OBJECT_Sprite;
import static org.jenroth.engine.graphics.BspRenderer.pBspRenderer;
import static org.jenroth.engine.graphics.Camera3D.FRUSTUM_PLANE_COUNT;
import static org.jenroth.engine.graphics.Camera3D.pCamera3D;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_CLICKABLE;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_EVENT_IS_HINT;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_OUTLINED;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.VisObjectType.VisObjectType_Any;
import static org.jenroth.engine.graphics.VisObjectType.VisObjectType_Face;
import static org.jenroth.engine.graphics.VisObjectType.VisObjectType_Sprite;
import static org.jenroth.engine.graphics.VisSelectFlag.ExcludeType;
import static org.jenroth.engine.graphics.VisSelectFlag.ExclusionIfNoEvent;
import static org.jenroth.engine.graphics.VisSelectFlag.TargetUndead;
import static org.jenroth.engine.graphics.VisSelectFlag.VisSelectFlags_1;
import static org.jenroth.engine.graphics.VisSelectionList.PointerCreationType.All;
import static org.jenroth.engine.graphics.VisSelectionList.PointerCreationType.Unique;
import static org.jenroth.engine.graphics.renderer.Renderer.pBillboardRenderList;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.objects.MonsterEnumFunctions.supertypeForMonsterId;
import static org.jenroth.engine.objects.MonsterHostility.HOSTILITY_FRIENDLY;
import static org.jenroth.engine.objects.MonsterSupertype.MONSTER_SUPERTYPE_UNDEAD;
import static org.jenroth.engine.objects.SpriteObject.pSpriteObjects;
import static org.jenroth.library.logger.Logger.mmWarning;
import static org.jenroth.utility.math.FloatUtils.fuzzyIsNull;
import static org.jenroth.utility.math.TrigTableLookup.TrigLUT;
import static org.jenroth.utility.math.TrigTableLookup.uDoublePiMask;

import java.util.Arrays;

import org.jenroth.engine.ObjectType;
import org.jenroth.engine.Pid;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Planef;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.utility.Flags;

public class Vis {
    // 00F93E30, "exclude nothing" matches every billboard.
    public static final VisSelectionFilter vis_anything_filter =
            new VisSelectionFilter(VisObjectType_Sprite, OBJECT_None, 0, 0, Flags.of(ExcludeType));
    // 00F93E44
    public static final VisSelectionFilter vis_face_filter =
            new VisSelectionFilter(VisObjectType_Face, OBJECT_None, -1, 0, Flags.none());
    // 00F93E58
    public static final VisSelectionFilter vis_door_filter = new VisSelectionFilter(VisObjectType_Face,
            OBJECT_Door, FACE_CLICKABLE.value(), FACE_EVENT_IS_HINT.value(), Flags.none());
    // 00F93E6C
    public static final VisSelectionFilter vis_decoration_noevent_filter = new VisSelectionFilter(
            VisObjectType_Sprite, OBJECT_Decoration, -1, 0, Flags.of(ExclusionIfNoEvent));

    private record PickRay(Vec3f origin, Vec3f step) {}

    public record BModelVisibility(boolean visible, boolean reachable) {}

    private final VisSelectionList selectionList = new VisSelectionList();
    // Scratch space of DetermineFacetIntersection and DoesRayMissLevelGeom.
    private final VisSelectionList facetSelectionList = new VisSelectionList();
    private final VisSelectionList levelGeomSelectionList = new VisSelectionList();
    private final RenderVertexSoft[] facetVertices = new RenderVertexSoft[64];

    public Vis() {
        for (int i = 0; i < facetVertices.length; i++)
            facetVertices[i] = new RenderVertexSoft();
    }

    //----- (004C05CC) --------------------------------------------------------
    public VisPidAndDepth pickKeyboard(float pick_depth, VisSelectionFilter sprite_filter,
            VisSelectionFilter face_filter) {
        selectionList.uSize = 0;

        pickBillboardsKeyboard(pick_depth, selectionList, sprite_filter);
        if (uCurrentlyLoadedLevelType == LEVEL_INDOOR) {
            pickIndoorFacesKeyboard(pick_depth, selectionList, face_filter);
        } else if (uCurrentlyLoadedLevelType == LEVEL_OUTDOOR) {
            pickOutdoorFacesKeyboard(pick_depth, selectionList, face_filter);
        } else {
            assert false;
        }

        selectionList.createObjectPointers(Unique);
        selectionList.sortObjectPointers();

        if (selectionList.uSize == 0)
            return new VisPidAndDepth();
        return getObjectZbufVal(selectionList.object_pointers[0]);
    }

    //----- (004C0646) --------------------------------------------------------
    public VisPidAndDepth pickMouse(float fDepth, float fMouseX, float fMouseY, VisSelectionFilter sprite_filter,
            VisSelectionFilter face_filter) {
        selectionList.uSize = 0;

        PickRay ray = castPickRay(fMouseX, fMouseY, fDepth);

        pickBillboardsMouse(fDepth, fMouseX, fMouseY, selectionList, sprite_filter);

        if (uCurrentlyLoadedLevelType == LEVEL_INDOOR) {
            pickIndoorFacesMouse(fDepth, ray.origin(), ray.step(), selectionList, face_filter);
        } else if (uCurrentlyLoadedLevelType == LEVEL_OUTDOOR) {
            pickOutdoorFacesMouse(fDepth, ray.origin(), ray.step(), selectionList, face_filter, false);
        } else {
            // Picking in the main menu is default (buggy) game behaviour.
            mmWarning("Picking mouse in undefined level");
            return new VisPidAndDepth();
        }
        selectionList.createObjectPointers(All);
        selectionList.sortObjectPointers();

        if (selectionList.uSize == 0)
            return new VisPidAndDepth();
        return getObjectZbufVal(selectionList.object_pointers[0]);
    }

    //----- (004C091D) --------------------------------------------------------
    public boolean doesRayIntersectBillboard(float fDepth, int uD3DBillboardIdx) {
        RenderBillboardD3D billboard = render.pSortedBillboardRenderListD3D[uD3DBillboardIdx];

        // Too deep so never hit anyway.
        if (billboard.view_space_z > fDepth)
            return false;

        int billboardId = billboard.sParentBillboardID;
        if (billboardId == -1)
            return false;

        int view_space_z = pBillboardRenderList[billboardId].view_space_z;
        if (view_space_z > fDepth)
            return false;

        // Billboard will be visible somewhere on screen, clamp its corners to the screen viewport.
        float minX = pViewport.x();
        float maxX = pViewport.x() + pViewport.w() - 1;
        float minY = pViewport.y();
        float maxY = pViewport.y() + pViewport.h() - 1;
        float bbVisibleLeft = Math.clamp(billboard.pQuads[0].pos.x(), minX, maxX);
        float bbVisibleRight = Math.clamp(billboard.pQuads[3].pos.x(), minX, maxX);
        float bbVisibleTop = Math.clamp(billboard.pQuads[0].pos.y(), minY, maxY);
        float bbVisibleBottom = Math.clamp(billboard.pQuads[1].pos.y(), minY, maxY);

        // test visible polygon center first
        float test_x = (bbVisibleLeft + bbVisibleRight) * 0.5f;
        float test_y = (bbVisibleTop + bbVisibleBottom) * 0.5f;
        if (doesRayMissLevelGeom(test_x, test_y, fDepth, view_space_z))
            return true;

        // test visible four corners of quad
        if (doesRayMissLevelGeom(bbVisibleLeft, bbVisibleTop, fDepth, view_space_z)
                || doesRayMissLevelGeom(bbVisibleLeft, bbVisibleBottom, fDepth, view_space_z)
                || doesRayMissLevelGeom(bbVisibleRight, bbVisibleTop, fDepth, view_space_z)
                || doesRayMissLevelGeom(bbVisibleRight, bbVisibleBottom, fDepth, view_space_z))
            return true;

        // test visible center bottom
        return doesRayMissLevelGeom(test_x, bbVisibleBottom, fDepth, view_space_z);
    }

    //----- (004C1944) --------------------------------------------------------
    public Pid pickClosestActor(ObjectType object_type, int pick_depth, Flags<VisSelectFlag> select_flags,
            int not_at_ai_state, int at_ai_state) {
        VisSelectionFilter selectionFilter = new VisSelectionFilter();
        VisSelectionList list = new VisSelectionList();

        selectionFilter.vis_object_type = VisObjectType_Sprite;
        selectionFilter.object_type = object_type;
        selectionFilter.at_ai_state = at_ai_state;
        selectionFilter.no_at_ai_state = not_at_ai_state;
        selectionFilter.select_flags = select_flags;
        pickBillboardsKeyboard(pick_depth, list, selectionFilter);
        list.createObjectPointers(Unique);
        list.sortObjectPointers();

        if (list.uSize == 0)
            return new Pid();
        return list.object_pointers[0].object_pid;
    }

    //----- (004C06F8) --------------------------------------------------------
    private void pickBillboardsKeyboard(float pick_depth, VisSelectionList list, VisSelectionFilter filter) {
        for (int i = 0; i < render.uNumBillboardsToDrawD3D; ++i) {
            RenderBillboardD3D d3d_billboard = render.pSortedBillboardRenderListD3D[i];

            if (isBillboardPartOfSelection(i, filter)) {
                if (doesRayIntersectBillboard(pick_depth, i)) {
                    RenderBillboard billboard = pBillboardRenderList[d3d_billboard.sParentBillboardID];

                    list.addObject(VisObjectType_Sprite, billboard.view_space_z, billboard.object_pid);
                }
            }
        }
    }

    //----- (004C0D32) --------------------------------------------------------
    private void pickIndoorFacesKeyboard(float pick_depth, VisSelectionList list, VisSelectionFilter filter) {
        for (int i = 0; i < pBspRenderer.num_faces; ++i) {
            int pFaceID = pBspRenderer.faces[i].uFaceID;
            BLVFace pFace = pIndoor.faces.get(pFaceID);
            if (isFacePartOfSelection(pFace, filter)) {
                VisObjectInfo v8 = determineFacetIntersection(pFace, new Pid(OBJECT_Face, pFaceID), pick_depth);
                if (v8 != null)
                    list.addObject(v8.object_type, v8.depth, v8.object_pid);
            }
        }
    }

    private void pickOutdoorFacesKeyboard(float pick_depth, VisSelectionList list, VisSelectionFilter filter) {
        for (BSPModel model : pOutdoor.pBModels) {
            BModelVisibility visibility = isBModelVisible(model, (int) pick_depth);
            if (!visibility.visible() || !visibility.reachable())
                continue;
            for (int faceId : model.faces) {
                BLVFace face = pOutdoor.faces.get(faceId);
                if (isFacePartOfSelection(face, filter)) {
                    VisObjectInfo object_info =
                            determineFacetIntersection(face, Pid.face(face.faceId), pick_depth);
                    if (object_info != null)
                        list.addObject(object_info.object_type, object_info.depth, object_info.object_pid);
                }
            }
        }
    }

    //----- (004C1542) --------------------------------------------------------
    private void pickBillboardsMouse(float fPickDepth, float fX, float fY, VisSelectionList list,
            VisSelectionFilter filter) {
        for (int i = 0; i < render.uNumBillboardsToDrawD3D; ++i) {
            RenderBillboardD3D d3d_billboard = render.pSortedBillboardRenderListD3D[i];
            if (isBillboardPartOfSelection(i, filter) && isPointInsideD3DBillboard(d3d_billboard, fX, fY)) {
                if (doesRayIntersectBillboard(fPickDepth, i)) {
                    RenderBillboard billboard = pBillboardRenderList[d3d_billboard.sParentBillboardID];

                    Pid pid = billboard.object_pid;
                    if (pid.type() == OBJECT_Sprite && pSpriteObjects.get(pid.id()).uObjectDescID == 0)
                        continue; // Sprite object already removed.

                    list.addObject(VisObjectType_Sprite, billboard.view_space_z, billboard.object_pid);
                }
            }
        }
    }

    //----- (004C16B4) --------------------------------------------------------
    private void pickIndoorFacesMouse(float fDepth, Vec3f rayOrigin, Vec3f rayStep, VisSelectionList list,
            VisSelectionFilter filter) {
        RenderVertexSoft[] a1 = {new RenderVertexSoft()};

        // clear the debug attribute
        for (BLVFace face : pIndoor.faces)
            face.attributes = face.attributes.without(FACE_OUTLINED);

        for (int i = 0; i < pBspRenderer.num_faces; ++i) {
            int faceId = pBspRenderer.faces[i].uFaceID;
            BLVFace face = pIndoor.faces.get(faceId);

            if (isFacePartOfSelection(face, filter)) {
                if (intersectRayFace(rayOrigin, rayStep, a1[0], face, -1)) {
                    pCamera3D.viewTransform(a1, 1);
                    list.addObject(VisObjectType_Face, (int) a1[0].vWorldViewPosition.x(),
                            new Pid(OBJECT_Face, faceId));
                    if (engine.config.debug.ShowPickedFace.value())
                        face.attributes = face.attributes.with(FACE_OUTLINED);
                }
            }
        }
    }

    private void pickOutdoorFacesMouse(float fDepth, Vec3f rayOrigin, Vec3f rayStep, VisSelectionList list,
            VisSelectionFilter filter, boolean only_reachable) {
        if (pOutdoor == null)
            return;

        for (BSPModel model : pOutdoor.pBModels) {
            BModelVisibility visibility = isBModelVisible(model, (int) fDepth);
            if (!visibility.visible())
                continue;
            if (!visibility.reachable() && only_reachable)
                continue;

            for (int faceId : model.faces) {
                BLVFace face = pOutdoor.faces.get(faceId);
                face.attributes = face.attributes.without(FACE_OUTLINED);

                if (isFacePartOfSelection(face, filter)) {
                    RenderVertexSoft[] intersection = {new RenderVertexSoft()};
                    if (intersectRayFace(rayOrigin, rayStep, intersection[0], face, model.index)) {
                        pCamera3D.viewTransform(intersection, 1);
                        list.addObject(VisObjectType_Face, (int) intersection[0].vWorldViewPosition.x(),
                                Pid.face(face.faceId));

                        if (engine.config.debug.ShowPickedFace.value())
                            face.attributes = face.attributes.with(FACE_OUTLINED);
                    }
                }
            }
        }
    }

    //----- (004C0791) --------------------------------------------------------
    // Tests the object against the selection filter to determine whether it can be picked.
    private boolean isBillboardPartOfSelection(int billboardId, VisSelectionFilter filter) {
        if (filter.vis_object_type == VisObjectType_Any)
            return true;
        assert filter.vis_object_type == VisObjectType_Sprite;

        int parentBillboardId = render.pSortedBillboardRenderListD3D[billboardId].sParentBillboardID;

        if (parentBillboardId == -1)
            return false;

        int object_idx = pBillboardRenderList[parentBillboardId].object_pid.id();
        ObjectType object_type = pBillboardRenderList[parentBillboardId].object_pid.type();
        if (filter.select_flags.has(ExcludeType))
            return object_type != filter.object_type;
        if (filter.select_flags.has(ExclusionIfNoEvent)) {
            if (object_type != filter.object_type)
                return true;
            if (filter.object_type != OBJECT_Decoration) {
                mmWarning("Unsupported \"exclusion if no event\" type in CVis::isBillboardPartOfSelection");
                return true;
            }
            LevelDecoration decoration = pLevelDecorations.get(object_idx);
            if (decoration.uCog != 0 || decoration.uEventID != 0)
                return true;
            return decoration.isInteractive();
        }
        if (object_type == filter.object_type) {
            if (object_type != OBJECT_Actor) {
                mmWarning("Default case reached in VIS");
                return true;
            }

            Actor actor = pActors.get(object_idx);
            int aiState = 1 << actor.aiState.value(); // TODO(captainurist): Flags.

            if ((aiState & filter.no_at_ai_state) != 0)
                return false;
            if ((aiState & filter.at_ai_state) == 0)
                return false;

            boolean only_target_undead = filter.select_flags.has(TargetUndead);
            boolean target_not_undead = supertypeForMonsterId(actor.monsterInfo.id) != MONSTER_SUPERTYPE_UNDEAD;

            if (only_target_undead && target_not_undead)
                return false;

            if (!filter.select_flags.has(VisSelectFlags_1))
                return true;

            return actor.getActorsRelation(null) != HOSTILITY_FRIENDLY;
        }

        return false;
    }

    private boolean isFacePartOfSelection(BLVFace bvlFace, VisSelectionFilter filter) {
        assert bvlFace != null;

        if (filter.vis_object_type == VisObjectType_Any)
            return true;
        assert filter.vis_object_type == VisObjectType_Face;

        int face_attrib = bvlFace.attributes.value();
        boolean no_event = bvlFace.eventId == 0;

        if (filter.object_type != OBJECT_Door)
            return true;

        if (no_event || (face_attrib & filter.no_at_ai_state) != 0) // face_attrib = 0x2009408 incorrect
            return false;
        return (face_attrib & filter.at_ai_state) != 0;
    }

    //----- (004C1026) --------------------------------------------------------
    private VisObjectInfo determineFacetIntersection(BLVFace face, Pid pid, float pick_depth) {
        VisSelectionList SelectedPointersList = facetSelectionList;
        SelectedPointersList.uSize = 0;

        int num_vertices = face.vertexIds.length;
        if (uCurrentlyLoadedLevelType == LEVEL_INDOOR) {
            for (int i = 0; i < num_vertices; i++)
                facetVertices[i].vWorldPosition = pIndoor.vertices.get(face.vertexIds[i]);
        } else if (uCurrentlyLoadedLevelType == LEVEL_OUTDOOR) {
            for (int i = 0; i < num_vertices; ++i)
                facetVertices[i].vWorldPosition = pOutdoor.vertices.get(face.vertexIds[i]);
        } else {
            assert false;
        }

        pCamera3D.viewTransform(facetVertices, num_vertices);
        pCamera3D.project(facetVertices, num_vertices, true);

        sortVectorsX(facetVertices, 0, num_vertices - 1);
        if (facetVertices[0].vWorldViewPosition.x() > pick_depth)
            return null;

        Vec2f center = getPolygonScreenSpaceCenter(facetVertices, num_vertices);
        if (isPolygonOccludedByBillboard(facetVertices, num_vertices, center.x(), center.y()))
            return null;

        PickRay ray = castPickRay(center.x(), center.y(), pick_depth);

        if (uCurrentlyLoadedLevelType == LEVEL_OUTDOOR) {
            pickOutdoorFacesMouse(pick_depth, ray.origin(), ray.step(), SelectedPointersList, vis_face_filter, true);
        } else if (uCurrentlyLoadedLevelType == LEVEL_INDOOR) {
            pickIndoorFacesMouse(pick_depth, ray.origin(), ray.step(), SelectedPointersList, vis_face_filter);
        } else {
            assert false;
        }

        SelectedPointersList.createObjectPointers();
        SelectedPointersList.sortObjectPointers();
        if (SelectedPointersList.uSize == 0)
            return null;

        if (SelectedPointersList.selectionPointers(VisObjectType_Face, pid) == null)
            return null;

        return SelectedPointersList.object_pointers[0];
    }

    //----- (004C12C3) --------------------------------------------------------
    private boolean isPolygonOccludedByBillboard(RenderVertexSoft[] vertices, int num_vertices, float x, float y) {
        int v13 = -1;

        for (int i = 0; i < render.uNumBillboardsToDrawD3D; ++i) {
            RenderBillboardD3D billboard = render.pSortedBillboardRenderListD3D[i];
            if (isPointInsideD3DBillboard(billboard, x, y)) {
                if (v13 == -1) {
                    v13 = i;
                } else if (pBillboardRenderList[billboard.sParentBillboardID].view_space_z
                        < pBillboardRenderList[render.pSortedBillboardRenderListD3D[v13].sParentBillboardID]
                                .view_space_z) {
                    v13 = i;
                }
            }
        }

        if (v13 == -1)
            return false;

        float min_x = Float.MAX_VALUE;
        float min_y = Float.MAX_VALUE;
        float max_x = -Float.MAX_VALUE;
        float max_y = -Float.MAX_VALUE;
        for (int i = 0; i < num_vertices; ++i) {
            RenderVertexSoft v = vertices[i];

            if (v.vWorldViewProj.x() < min_x)
                min_x = v.vWorldViewProj.x();
            if (v.vWorldViewProj.x() > max_x)
                max_x = v.vWorldViewProj.x();

            if (v.vWorldViewProj.y() < min_y)
                min_y = v.vWorldViewProj.y();
            if (v.vWorldViewProj.y() > max_y)
                max_y = v.vWorldViewProj.y();
        }

        RenderBillboardD3D occluder = render.pSortedBillboardRenderListD3D[v13];
        return !(min_x < occluder.pQuads[0].pos.x()
                || occluder.pQuads[0].pos.y() > min_y
                || occluder.pQuads[3].pos.x() < max_x
                || occluder.pQuads[1].pos.y() < max_y);
    }

    /**
     * @param test_x                        Screen x position of ray.
     * @param test_y                        Screen y position of ray.
     * @param fDepth                        Maximum screen depth of ray.
     * @param fTestDepth                    Screen depth to test geometery against.
     * @return                              Whether no level geometery is hit at this location before fTestDepth.
     */
    private boolean doesRayMissLevelGeom(float test_x, float test_y, float fDepth, float fTestDepth) {
        VisSelectionList list = levelGeomSelectionList;
        list.uSize = 0;

        PickRay ray = castPickRay(test_x, test_y, fDepth);
        if (uCurrentlyLoadedLevelType == LEVEL_INDOOR) {
            pickIndoorFacesMouse(fDepth, ray.origin(), ray.step(), list, vis_face_filter);
        } else {
            pickOutdoorFacesMouse(fDepth, ray.origin(), ray.step(), list, vis_face_filter, false);
        }
        list.createObjectPointers();
        list.sortObjectPointers();

        if (list.uSize == 0)
            return true;
        return list.object_pointers[0].depth > fTestDepth;
    }

    //----- (004C1495) --------------------------------------------------------
    private Vec2f getPolygonScreenSpaceCenter(RenderVertexSoft[] vertices, int num_vertices) {
        RenderVertexSoft[] array_F8DDF8 = new RenderVertexSoft[64];
        assert num_vertices <= array_F8DDF8.length;
        System.arraycopy(vertices, 0, array_F8DDF8, 0, num_vertices);

        sortByScreenSpaceX(array_F8DDF8, 0, num_vertices - 1);
        float out_center_x = (float) ((array_F8DDF8[num_vertices - 1].vWorldViewProj.x()
                - array_F8DDF8[0].vWorldViewProj.x()) * 0.5
                + array_F8DDF8[0].vWorldViewProj.x());

        sortByScreenSpaceY(array_F8DDF8, 0, num_vertices - 1);
        float out_center_y = (float) ((array_F8DDF8[num_vertices - 1].vWorldViewProj.y()
                - array_F8DDF8[0].vWorldViewProj.y()) * 0.5
                + array_F8DDF8[0].vWorldViewProj.y());

        return new Vec2f(out_center_x, out_center_y);
    }

    //----- (004C1607) --------------------------------------------------------
    private boolean isPointInsideD3DBillboard(RenderBillboardD3D billboard, float x, float y) {
        /*Not the original implementation.
        This function is redone to use GrayFace's mouse pick implementation to take
        only the visible
        parts of billboards into account - I don't really have too much of an idea
        how it actually works*/

        if (billboard.sParentBillboardID == -1)
            return false;

        float drX = billboard.pQuads[0].pos.x();
        float drW = billboard.pQuads[3].pos.x() - drX;
        float drY = billboard.pQuads[0].pos.y();
        float drH = billboard.pQuads[1].pos.y() - drY;

        // simple bounds check
        if (x > drX && x > billboard.pQuads[3].pos.x())
            return false;
        if (x < drX && x < billboard.pQuads[3].pos.x())
            return false;
        if (y > drY && y > billboard.pQuads[1].pos.y())
            return false;
        if (y < drY && y < billboard.pQuads[1].pos.y())
            return false;

        // for small items dont bother with the per pixel checks
        if (Math.abs(drH) < 5 || Math.abs(drW) < 5)
            return true;

        RgbaImage rgba = billboard.texture.rgba();

        int sx = (int) (rgba.width() * (x - drX) / drW);
        int sy = (int) (rgba.height() * (y - drY) / drH);

        if (sx < 0 || sx >= rgba.width())
            return false;
        if (sy < 0 || sy >= rgba.height())
            return false;

        return !rgba.get(sx, sy).equals(new Color());
    }

    // depth sort
    //----- (004C1ABA) --------------------------------------------------------
    private void sortVectorsX(RenderVertexSoft[] pArray, int start, int end) {
        Arrays.sort(pArray, start, end + 1, (l, r) -> compareLess(l.vWorldViewPosition.x(), r.vWorldViewPosition.x()));
    }

    //----- (004C1BAA) --------------------------------------------------------
    private VisPidAndDepth getObjectZbufVal(VisObjectInfo info) {
        switch (info.object_type) {
            case VisObjectType_Sprite, VisObjectType_Face -> {
                return new VisPidAndDepth(info.object_pid, info.depth);
            }

            default -> {
                mmWarning("Undefined type requested for: CVis::get_object_zbuf_val()");
                return new VisPidAndDepth();
            }
        }
    }

    //----- (004C1C0C) --------------------------------------------------------
    private boolean intersectRayFace(Vec3f origin, Vec3f step, RenderVertexSoft Intersection, BLVFace pFace,
            int pBModelID) {
        if (pFace.isPortal() || pFace.invisible())
            return false;

        // c1 = -d-(n*p0)
        float c1 = -pFace.facePlane.signedDistanceTo(origin);
        if (c1 > 0)
            return false;

        // c2 = n*u
        float c2 = pFace.facePlane.normal().dot(step);
        if (fuzzyIsNull(c2))
            return false; // Ray is parallel to face plane.

        // t = -d-(n*p0)/n*u
        float t = c1 / c2; // How far is crossing the line in percent for 0 to 1
        if (t < 0 || t > 1)
            return false;

        // p(t) = p0 + tu;
        Intersection.vWorldPosition = origin.plus(step.times(t));

        return checkIntersectFace(pFace, Intersection.vWorldPosition, pBModelID);
    }

    //----- (004C1D2B) --------------------------------------------------------
    private boolean checkIntersectFace(BLVFace pFace, Vec3f IntersectPoint, int sModelID) {
        if (!pFace.boundingBox.contains(IntersectPoint))
            return false;

        // sModelID == -1 means we're indoor, and -1 == MODEL_INDOOR, so this call just works.
        return pFace.contains(IntersectPoint, sModelID);
    }

    private static int unprojectX(int x) {
        return TrigLUT.atan2((int) pCamera3D.ViewPlaneDistPixels, pViewport.center().x() - x);
    }

    private static int unprojectY(int y) {
        return TrigLUT.atan2((int) pCamera3D.ViewPlaneDistPixels, pViewport.center().y() - y);
    }

    //----- (004C248E) --------------------------------------------------------
    private PickRay castPickRay(float fMouseX, float fMouseY, float fPickDepth) {
        int yawAngle = (pCamera3D._viewYaw + unprojectX((int) fMouseX)) & uDoublePiMask;
        int pitchAngle = (-pCamera3D._viewPitch + unprojectY((int) fMouseY)) & uDoublePiMask;
        return new PickRay(pCamera3D.vCameraPos, Vec3f.fromPolar(fPickDepth, yawAngle, pitchAngle));
    }

    //----- (004C288E) --------------------------------------------------------
    private void sortByScreenSpaceX(RenderVertexSoft[] pArray, int start, int end) {
        Arrays.sort(pArray, start, end + 1, (l, r) -> compareLess(l.vWorldViewProj.x(), r.vWorldViewProj.x()));
    }

    //----- (004C297E) --------------------------------------------------------
    private void sortByScreenSpaceY(RenderVertexSoft[] pArray, int start, int end) {
        Arrays.sort(pArray, start, end + 1, (l, r) -> compareLess(l.vWorldViewProj.y(), r.vWorldViewProj.y()));
    }

    // Orders like operator<, so -0.0f and 0.0f are equal.
    private static int compareLess(float l, float r) {
        return l < r ? -1 : r < l ? 1 : 0;
    }

    /**
     * @param model                         Pointer to model to check against.
     * @param reachable_depth               A depth distance for checking interaction against.
     * @return                              Whether the bounding radius of the model is visible within the camera
     *                                      frustum planes, and whether the model is within the reachable depth.
     */
    public static BModelVisibility isBModelVisible(BSPModel model, int reachable_depth) {
        float rayx = model.boundingCenter.x() - pCamera3D.vCameraPos.x();
        float rayy = model.boundingCenter.y() - pCamera3D.vCameraPos.y();
        float dist = new Vec2f(rayx, rayy).length();
        boolean reachable = dist < model.boundingRadius + reachable_depth;

        // to avoid small objects not showing up give a more generous radius
        float radius = model.boundingRadius;
        if (radius < 512.0f)
            radius = 512.0f;

        return new BModelVisibility(isSphereInFrustum(model.boundingCenter, radius), reachable);
    }

    /**
     * @param center                        Vec3f of centre point of sphere.
     * @param radius                        Float of sphere radius.
     * @return                              Whether the bounding radius of the sphere is visible within the camera
     *                                      frustum planes.
     */
    public static boolean isSphereInFrustum(Vec3f center, float radius) {
        return isSphereInFrustum(center, radius, null);
    }

    /**
     * @param center                        Vec3f of centre point of sphere.
     * @param radius                        Float of sphere radius.
     * @param frustum                       Set of planes to check against, {@code null} for the camera frustum.
     * @return                              Whether the bounding radius of the sphere is visible within the frustum
     *                                      planes.
     */
    public static boolean isSphereInFrustum(Vec3f center, float radius, Planef[] frustum) {
        // center must be within all four of the camera frustum planes to be visible
        for (int i = 0; i < FRUSTUM_PLANE_COUNT; i++) {
            Vec3f planenormal;
            float planedist;
            if (frustum != null) {
                planenormal = frustum[i].normal();
                planedist = -frustum[i].dist();
            } else { // use camera frustum
                planenormal = pCamera3D.FrustumPlanes[i].normal();
                planedist = pCamera3D.FrustumPlanes[i].w();
            }

            if ((center.dot(planenormal) - planedist) < -radius)
                return false;
        }

        return true;
    }

    /**
     * @param center                        Vec3f of centre point of cylinder.
     * @param radius                        Float of cylinder radius.
     * @return                              Whether the cylinder is visible within the L/R camera frustum planes.
     */
    public static boolean isCylinderInFrustum(Vec3f center, float radius) {
        // center must be within left / right frustum planes to be visible
        for (int i = 0; i < 2; i++) {
            Vec3f planenormal = pCamera3D.FrustumPlanes[i].normal();
            float planedist = pCamera3D.FrustumPlanes[i].w();
            if ((center.dot(planenormal) - planedist) < -radius)
                return false;
        }
        return true;
    }
}
