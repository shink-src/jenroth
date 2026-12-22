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
import static org.jenroth.engine.graphics.Vis_SelectionList.PointerCreationType.All;
import static org.jenroth.engine.graphics.Vis_SelectionList.PointerCreationType.Unique;
import static org.jenroth.engine.graphics.renderer.Renderer.pBillboardRenderList;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.objects.MonsterEnumFunctions.supertypeForMonsterId;
import static org.jenroth.engine.objects.MonsterHostility.HOSTILITY_FRIENDLY;
import static org.jenroth.engine.objects.MonsterSupertype.MONSTER_SUPERTYPE_UNDEAD;
import static org.jenroth.engine.objects.SpriteObject.pSpriteObjects;
import static org.jenroth.library.logger.Logger.MM_WARNING;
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
    public static final Vis_SelectionFilter vis_anything_filter =
            new Vis_SelectionFilter(VisObjectType_Sprite, OBJECT_None, 0, 0, Flags.of(ExcludeType));
    // 00F93E44
    public static final Vis_SelectionFilter vis_face_filter =
            new Vis_SelectionFilter(VisObjectType_Face, OBJECT_None, -1, 0, Flags.none());
    // 00F93E58
    public static final Vis_SelectionFilter vis_door_filter = new Vis_SelectionFilter(VisObjectType_Face,
            OBJECT_Door, FACE_CLICKABLE.value(), FACE_EVENT_IS_HINT.value(), Flags.none());
    // 00F93E6C
    public static final Vis_SelectionFilter vis_decoration_noevent_filter = new Vis_SelectionFilter(
            VisObjectType_Sprite, OBJECT_Decoration, -1, 0, Flags.of(ExclusionIfNoEvent));

    private record PickRay(Vec3f origin, Vec3f step) {}

    public record BModelVisibility(boolean visible, boolean reachable) {}

    private final Vis_SelectionList _selectionList = new Vis_SelectionList();
    // Scratch space of DetermineFacetIntersection and DoesRayMissLevelGeom.
    private final Vis_SelectionList _facetSelectionList = new Vis_SelectionList();
    private final Vis_SelectionList _levelGeomSelectionList = new Vis_SelectionList();
    private final RenderVertexSoft[] _facetVertices = new RenderVertexSoft[64];

    public Vis() {
        for (int i = 0; i < _facetVertices.length; i++)
            _facetVertices[i] = new RenderVertexSoft();
    }

    //----- (004C05CC) --------------------------------------------------------
    public Vis_PIDAndDepth PickKeyboard(float pick_depth, Vis_SelectionFilter sprite_filter,
            Vis_SelectionFilter face_filter) {
        _selectionList.uSize = 0;

        PickBillboards_Keyboard(pick_depth, _selectionList, sprite_filter);
        if (uCurrentlyLoadedLevelType == LEVEL_INDOOR) {
            PickIndoorFaces_Keyboard(pick_depth, _selectionList, face_filter);
        } else if (uCurrentlyLoadedLevelType == LEVEL_OUTDOOR) {
            PickOutdoorFaces_Keyboard(pick_depth, _selectionList, face_filter);
        } else {
            assert false;
        }

        _selectionList.create_object_pointers(Unique);
        _selectionList.sort_object_pointers();

        if (_selectionList.uSize == 0)
            return new Vis_PIDAndDepth();
        return get_object_zbuf_val(_selectionList.object_pointers[0]);
    }

    //----- (004C0646) --------------------------------------------------------
    public Vis_PIDAndDepth PickMouse(float fDepth, float fMouseX, float fMouseY, Vis_SelectionFilter sprite_filter,
            Vis_SelectionFilter face_filter) {
        _selectionList.uSize = 0;

        PickRay ray = CastPickRay(fMouseX, fMouseY, fDepth);

        PickBillboards_Mouse(fDepth, fMouseX, fMouseY, _selectionList, sprite_filter);

        if (uCurrentlyLoadedLevelType == LEVEL_INDOOR) {
            PickIndoorFaces_Mouse(fDepth, ray.origin(), ray.step(), _selectionList, face_filter);
        } else if (uCurrentlyLoadedLevelType == LEVEL_OUTDOOR) {
            PickOutdoorFaces_Mouse(fDepth, ray.origin(), ray.step(), _selectionList, face_filter, false);
        } else {
            // Picking in the main menu is default (buggy) game behaviour.
            MM_WARNING("Picking mouse in undefined level");
            return new Vis_PIDAndDepth();
        }
        _selectionList.create_object_pointers(All);
        _selectionList.sort_object_pointers();

        if (_selectionList.uSize == 0)
            return new Vis_PIDAndDepth();
        return get_object_zbuf_val(_selectionList.object_pointers[0]);
    }

    //----- (004C091D) --------------------------------------------------------
    public boolean DoesRayIntersectBillboard(float fDepth, int uD3DBillboardIdx) {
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
        if (DoesRayMissLevelGeom(test_x, test_y, fDepth, view_space_z))
            return true;

        // test visible four corners of quad
        if (DoesRayMissLevelGeom(bbVisibleLeft, bbVisibleTop, fDepth, view_space_z)
                || DoesRayMissLevelGeom(bbVisibleLeft, bbVisibleBottom, fDepth, view_space_z)
                || DoesRayMissLevelGeom(bbVisibleRight, bbVisibleTop, fDepth, view_space_z)
                || DoesRayMissLevelGeom(bbVisibleRight, bbVisibleBottom, fDepth, view_space_z))
            return true;

        // test visible center bottom
        return DoesRayMissLevelGeom(test_x, bbVisibleBottom, fDepth, view_space_z);
    }

    //----- (004C1944) --------------------------------------------------------
    public Pid PickClosestActor(ObjectType object_type, int pick_depth, Flags<VisSelectFlag> select_flags,
            int not_at_ai_state, int at_ai_state) {
        Vis_SelectionFilter selectionFilter = new Vis_SelectionFilter();
        Vis_SelectionList list = new Vis_SelectionList();

        selectionFilter.vis_object_type = VisObjectType_Sprite;
        selectionFilter.object_type = object_type;
        selectionFilter.at_ai_state = at_ai_state;
        selectionFilter.no_at_ai_state = not_at_ai_state;
        selectionFilter.select_flags = select_flags;
        PickBillboards_Keyboard(pick_depth, list, selectionFilter);
        list.create_object_pointers(Unique);
        list.sort_object_pointers();

        if (list.uSize == 0)
            return new Pid();
        return list.object_pointers[0].object_pid;
    }

    //----- (004C06F8) --------------------------------------------------------
    private void PickBillboards_Keyboard(float pick_depth, Vis_SelectionList list, Vis_SelectionFilter filter) {
        for (int i = 0; i < render.uNumBillboardsToDrawD3D; ++i) {
            RenderBillboardD3D d3d_billboard = render.pSortedBillboardRenderListD3D[i];

            if (isBillboardPartOfSelection(i, filter)) {
                if (DoesRayIntersectBillboard(pick_depth, i)) {
                    RenderBillboard billboard = pBillboardRenderList[d3d_billboard.sParentBillboardID];

                    list.AddObject(VisObjectType_Sprite, billboard.view_space_z, billboard.object_pid);
                }
            }
        }
    }

    //----- (004C0D32) --------------------------------------------------------
    private void PickIndoorFaces_Keyboard(float pick_depth, Vis_SelectionList list, Vis_SelectionFilter filter) {
        for (int i = 0; i < pBspRenderer.num_faces; ++i) {
            int pFaceID = pBspRenderer.faces[i].uFaceID;
            BLVFace pFace = pIndoor.faces.get(pFaceID);
            if (isFacePartOfSelection(pFace, filter)) {
                Vis_ObjectInfo v8 = DetermineFacetIntersection(pFace, new Pid(OBJECT_Face, pFaceID), pick_depth);
                if (v8 != null)
                    list.AddObject(v8.object_type, v8.depth, v8.object_pid);
            }
        }
    }

    private void PickOutdoorFaces_Keyboard(float pick_depth, Vis_SelectionList list, Vis_SelectionFilter filter) {
        for (BSPModel model : pOutdoor.pBModels) {
            BModelVisibility visibility = IsBModelVisible(model, (int) pick_depth);
            if (!visibility.visible() || !visibility.reachable())
                continue;
            for (int faceId : model.faces) {
                BLVFace face = pOutdoor.faces.get(faceId);
                if (isFacePartOfSelection(face, filter)) {
                    Vis_ObjectInfo object_info =
                            DetermineFacetIntersection(face, Pid.face(face.faceId), pick_depth);
                    if (object_info != null)
                        list.AddObject(object_info.object_type, object_info.depth, object_info.object_pid);
                }
            }
        }
    }

    //----- (004C1542) --------------------------------------------------------
    private void PickBillboards_Mouse(float fPickDepth, float fX, float fY, Vis_SelectionList list,
            Vis_SelectionFilter filter) {
        for (int i = 0; i < render.uNumBillboardsToDrawD3D; ++i) {
            RenderBillboardD3D d3d_billboard = render.pSortedBillboardRenderListD3D[i];
            if (isBillboardPartOfSelection(i, filter) && IsPointInsideD3DBillboard(d3d_billboard, fX, fY)) {
                if (DoesRayIntersectBillboard(fPickDepth, i)) {
                    RenderBillboard billboard = pBillboardRenderList[d3d_billboard.sParentBillboardID];

                    Pid pid = billboard.object_pid;
                    if (pid.type() == OBJECT_Sprite && pSpriteObjects.get(pid.id()).uObjectDescID == 0)
                        continue; // Sprite object already removed.

                    list.AddObject(VisObjectType_Sprite, billboard.view_space_z, billboard.object_pid);
                }
            }
        }
    }

    //----- (004C16B4) --------------------------------------------------------
    private void PickIndoorFaces_Mouse(float fDepth, Vec3f rayOrigin, Vec3f rayStep, Vis_SelectionList list,
            Vis_SelectionFilter filter) {
        RenderVertexSoft[] a1 = {new RenderVertexSoft()};

        // clear the debug attribute
        for (BLVFace face : pIndoor.faces)
            face.attributes = face.attributes.without(FACE_OUTLINED);

        for (int i = 0; i < pBspRenderer.num_faces; ++i) {
            int faceId = pBspRenderer.faces[i].uFaceID;
            BLVFace face = pIndoor.faces.get(faceId);

            if (isFacePartOfSelection(face, filter)) {
                if (Intersect_Ray_Face(rayOrigin, rayStep, a1[0], face, -1)) {
                    pCamera3D.ViewTransform(a1, 1);
                    list.AddObject(VisObjectType_Face, (int) a1[0].vWorldViewPosition.x(),
                            new Pid(OBJECT_Face, faceId));
                    if (engine.config.debug.ShowPickedFace.value())
                        face.attributes = face.attributes.with(FACE_OUTLINED);
                }
            }
        }
    }

    private void PickOutdoorFaces_Mouse(float fDepth, Vec3f rayOrigin, Vec3f rayStep, Vis_SelectionList list,
            Vis_SelectionFilter filter, boolean only_reachable) {
        if (pOutdoor == null)
            return;

        for (BSPModel model : pOutdoor.pBModels) {
            BModelVisibility visibility = IsBModelVisible(model, (int) fDepth);
            if (!visibility.visible())
                continue;
            if (!visibility.reachable() && only_reachable)
                continue;

            for (int faceId : model.faces) {
                BLVFace face = pOutdoor.faces.get(faceId);
                face.attributes = face.attributes.without(FACE_OUTLINED);

                if (isFacePartOfSelection(face, filter)) {
                    RenderVertexSoft[] intersection = {new RenderVertexSoft()};
                    if (Intersect_Ray_Face(rayOrigin, rayStep, intersection[0], face, model.index)) {
                        pCamera3D.ViewTransform(intersection, 1);
                        list.AddObject(VisObjectType_Face, (int) intersection[0].vWorldViewPosition.x(),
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
    private boolean isBillboardPartOfSelection(int billboardId, Vis_SelectionFilter filter) {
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
                MM_WARNING("Unsupported \"exclusion if no event\" type in CVis::isBillboardPartOfSelection");
                return true;
            }
            LevelDecoration decoration = pLevelDecorations.get(object_idx);
            if (decoration.uCog != 0 || decoration.uEventID != 0)
                return true;
            return decoration.IsInteractive();
        }
        if (object_type == filter.object_type) {
            if (object_type != OBJECT_Actor) {
                MM_WARNING("Default case reached in VIS");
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

            return actor.GetActorsRelation(null) != HOSTILITY_FRIENDLY;
        }

        return false;
    }

    private boolean isFacePartOfSelection(BLVFace bvlFace, Vis_SelectionFilter filter) {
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
    private Vis_ObjectInfo DetermineFacetIntersection(BLVFace face, Pid pid, float pick_depth) {
        Vis_SelectionList SelectedPointersList = _facetSelectionList;
        SelectedPointersList.uSize = 0;

        int num_vertices = face.vertexIds.length;
        if (uCurrentlyLoadedLevelType == LEVEL_INDOOR) {
            for (int i = 0; i < num_vertices; i++)
                _facetVertices[i].vWorldPosition = pIndoor.vertices.get(face.vertexIds[i]);
        } else if (uCurrentlyLoadedLevelType == LEVEL_OUTDOOR) {
            for (int i = 0; i < num_vertices; ++i)
                _facetVertices[i].vWorldPosition = pOutdoor.vertices.get(face.vertexIds[i]);
        } else {
            assert false;
        }

        pCamera3D.ViewTransform(_facetVertices, num_vertices);
        pCamera3D.Project(_facetVertices, num_vertices, true);

        SortVectors_x(_facetVertices, 0, num_vertices - 1);
        if (_facetVertices[0].vWorldViewPosition.x() > pick_depth)
            return null;

        Vec2f center = GetPolygonScreenSpaceCenter(_facetVertices, num_vertices);
        if (IsPolygonOccludedByBillboard(_facetVertices, num_vertices, center.x(), center.y()))
            return null;

        PickRay ray = CastPickRay(center.x(), center.y(), pick_depth);

        if (uCurrentlyLoadedLevelType == LEVEL_OUTDOOR) {
            PickOutdoorFaces_Mouse(pick_depth, ray.origin(), ray.step(), SelectedPointersList, vis_face_filter, true);
        } else if (uCurrentlyLoadedLevelType == LEVEL_INDOOR) {
            PickIndoorFaces_Mouse(pick_depth, ray.origin(), ray.step(), SelectedPointersList, vis_face_filter);
        } else {
            assert false;
        }

        SelectedPointersList.create_object_pointers();
        SelectedPointersList.sort_object_pointers();
        if (SelectedPointersList.uSize == 0)
            return null;

        if (SelectedPointersList.SelectionPointers(VisObjectType_Face, pid) == null)
            return null;

        return SelectedPointersList.object_pointers[0];
    }

    //----- (004C12C3) --------------------------------------------------------
    private boolean IsPolygonOccludedByBillboard(RenderVertexSoft[] vertices, int num_vertices, float x, float y) {
        int v13 = -1;

        for (int i = 0; i < render.uNumBillboardsToDrawD3D; ++i) {
            RenderBillboardD3D billboard = render.pSortedBillboardRenderListD3D[i];
            if (IsPointInsideD3DBillboard(billboard, x, y)) {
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
    private boolean DoesRayMissLevelGeom(float test_x, float test_y, float fDepth, float fTestDepth) {
        Vis_SelectionList list = _levelGeomSelectionList;
        list.uSize = 0;

        PickRay ray = CastPickRay(test_x, test_y, fDepth);
        if (uCurrentlyLoadedLevelType == LEVEL_INDOOR) {
            PickIndoorFaces_Mouse(fDepth, ray.origin(), ray.step(), list, vis_face_filter);
        } else {
            PickOutdoorFaces_Mouse(fDepth, ray.origin(), ray.step(), list, vis_face_filter, false);
        }
        list.create_object_pointers();
        list.sort_object_pointers();

        if (list.uSize == 0)
            return true;
        return list.object_pointers[0].depth > fTestDepth;
    }

    //----- (004C1417) --------------------------------------------------------
    private Vec2f GetPolygonCenter(RenderVertexD3D3[] pVertices, int uNumVertices) {
        RenderVertexD3D3[] unk_F8EA00 = new RenderVertexD3D3[64];

        assert uNumVertices <= unk_F8EA00.length;
        System.arraycopy(pVertices, 0, unk_F8EA00, 0, uNumVertices);

        SortVerticesByX(unk_F8EA00, 0, uNumVertices - 1);
        float pCenterX = (float) ((unk_F8EA00[uNumVertices - 1].pos.x() - unk_F8EA00[0].pos.x()) * 0.5
                + unk_F8EA00[0].pos.x());

        SortVerticesByY(unk_F8EA00, 0, uNumVertices - 1);
        float pCenterY = (float) ((unk_F8EA00[uNumVertices - 1].pos.y() - unk_F8EA00[0].pos.y()) * 0.5
                + unk_F8EA00[0].pos.y());

        return new Vec2f(pCenterX, pCenterY);
    }

    //----- (004C1495) --------------------------------------------------------
    private Vec2f GetPolygonScreenSpaceCenter(RenderVertexSoft[] vertices, int num_vertices) {
        RenderVertexSoft[] array_F8DDF8 = new RenderVertexSoft[64];
        assert num_vertices <= array_F8DDF8.length;
        System.arraycopy(vertices, 0, array_F8DDF8, 0, num_vertices);

        SortByScreenSpaceX(array_F8DDF8, 0, num_vertices - 1);
        float out_center_x = (float) ((array_F8DDF8[num_vertices - 1].vWorldViewProj.x()
                - array_F8DDF8[0].vWorldViewProj.x()) * 0.5
                + array_F8DDF8[0].vWorldViewProj.x());

        SortByScreenSpaceY(array_F8DDF8, 0, num_vertices - 1);
        float out_center_y = (float) ((array_F8DDF8[num_vertices - 1].vWorldViewProj.y()
                - array_F8DDF8[0].vWorldViewProj.y()) * 0.5
                + array_F8DDF8[0].vWorldViewProj.y());

        return new Vec2f(out_center_x, out_center_y);
    }

    //----- (004C1607) --------------------------------------------------------
    private boolean IsPointInsideD3DBillboard(RenderBillboardD3D billboard, float x, float y) {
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
    private void SortVectors_x(RenderVertexSoft[] pArray, int start, int end) {
        Arrays.sort(pArray, start, end + 1, (l, r) -> compareLess(l.vWorldViewPosition.x(), r.vWorldViewPosition.x()));
    }

    //----- (004C1BAA) --------------------------------------------------------
    private Vis_PIDAndDepth get_object_zbuf_val(Vis_ObjectInfo info) {
        switch (info.object_type) {
            case VisObjectType_Sprite, VisObjectType_Face -> {
                return new Vis_PIDAndDepth(info.object_pid, info.depth);
            }

            default -> {
                MM_WARNING("Undefined type requested for: CVis::get_object_zbuf_val()");
                return new Vis_PIDAndDepth();
            }
        }
    }

    //----- (004C1C0C) --------------------------------------------------------
    private boolean Intersect_Ray_Face(Vec3f origin, Vec3f step, RenderVertexSoft Intersection, BLVFace pFace,
            int pBModelID) {
        if (pFace.isPortal() || pFace.Invisible())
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

        return CheckIntersectFace(pFace, Intersection.vWorldPosition, pBModelID);
    }

    //----- (004C1D2B) --------------------------------------------------------
    private boolean CheckIntersectFace(BLVFace pFace, Vec3f IntersectPoint, int sModelID) {
        if (!pFace.boundingBox.contains(IntersectPoint))
            return false;

        // sModelID == -1 means we're indoor, and -1 == MODEL_INDOOR, so this call just works.
        return pFace.Contains(IntersectPoint, sModelID);
    }

    private static int UnprojectX(int x) {
        return TrigLUT.atan2((int) pCamera3D.ViewPlaneDistPixels, pViewport.center().x() - x);
    }

    private static int UnprojectY(int y) {
        return TrigLUT.atan2((int) pCamera3D.ViewPlaneDistPixels, pViewport.center().y() - y);
    }

    //----- (004C248E) --------------------------------------------------------
    private PickRay CastPickRay(float fMouseX, float fMouseY, float fPickDepth) {
        int yawAngle = (pCamera3D._viewYaw + UnprojectX((int) fMouseX)) & uDoublePiMask;
        int pitchAngle = (-pCamera3D._viewPitch + UnprojectY((int) fMouseY)) & uDoublePiMask;
        return new PickRay(pCamera3D.vCameraPos, Vec3f.fromPolar(fPickDepth, yawAngle, pitchAngle));
    }

    //----- (004C26D0) --------------------------------------------------------
    private void SortVerticesByX(RenderVertexD3D3[] pArray, int uStart, int uEnd) {
        Arrays.sort(pArray, uStart, uEnd + 1, (l, r) -> compareLess(l.pos.x(), r.pos.x()));
    }

    //----- (004C27AD) --------------------------------------------------------
    private void SortVerticesByY(RenderVertexD3D3[] pArray, int uStart, int uEnd) {
        Arrays.sort(pArray, uStart, uEnd + 1, (l, r) -> compareLess(l.pos.y(), r.pos.y()));
    }

    //----- (004C288E) --------------------------------------------------------
    private void SortByScreenSpaceX(RenderVertexSoft[] pArray, int start, int end) {
        Arrays.sort(pArray, start, end + 1, (l, r) -> compareLess(l.vWorldViewProj.x(), r.vWorldViewProj.x()));
    }

    //----- (004C297E) --------------------------------------------------------
    private void SortByScreenSpaceY(RenderVertexSoft[] pArray, int start, int end) {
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
    public static BModelVisibility IsBModelVisible(BSPModel model, int reachable_depth) {
        float rayx = model.boundingCenter.x() - pCamera3D.vCameraPos.x();
        float rayy = model.boundingCenter.y() - pCamera3D.vCameraPos.y();
        float dist = new Vec2f(rayx, rayy).length();
        boolean reachable = dist < model.boundingRadius + reachable_depth;

        // to avoid small objects not showing up give a more generous radius
        float radius = model.boundingRadius;
        if (radius < 512.0f)
            radius = 512.0f;

        return new BModelVisibility(IsSphereInFrustum(model.boundingCenter, radius), reachable);
    }

    /**
     * @param center                        Vec3f of centre point of sphere.
     * @param radius                        Float of sphere radius.
     * @return                              Whether the bounding radius of the sphere is visible within the camera
     *                                      frustum planes.
     */
    public static boolean IsSphereInFrustum(Vec3f center, float radius) {
        return IsSphereInFrustum(center, radius, null);
    }

    /**
     * @param center                        Vec3f of centre point of sphere.
     * @param radius                        Float of sphere radius.
     * @param frustum                       Set of planes to check against, {@code null} for the camera frustum.
     * @return                              Whether the bounding radius of the sphere is visible within the frustum
     *                                      planes.
     */
    public static boolean IsSphereInFrustum(Vec3f center, float radius, Planef[] frustum) {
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
    public static boolean IsCylinderInFrustum(Vec3f center, float radius) {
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
