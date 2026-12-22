package org.jenroth.engine.graphics;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.graphics.BLVRenderParams.pBLVRenderParams;
import static org.jenroth.engine.graphics.Camera3D.FRUSTUM_PLANE_COUNT;
import static org.jenroth.engine.graphics.Camera3D.pCamera3D;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_SeenByParty;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.SectorFlag.SECTOR_HAS_BSP;
import static org.jenroth.library.logger.Logger.MM_WARNING;

import org.jenroth.library.geometry.Planef;

/**
 * Portal based visibility for indoor locations.
 */
public class BspRenderer {
    // TODO(yoctozepto): we should not see it here
    public static BspRenderer pBspRenderer = new BspRenderer();

    public static final class BspRenderer_ViewportNode {
        public int uSectorID = 0; // sector that this node shows
        public int uFaceID = 0; // face id of the portal through which we're seeing this node
        public int parentNodeId = 0;
        // Frustum planes of the portal.
        public final Planef[] ViewportNodeFrustum = {new Planef(), new Planef(), new Planef(), new Planef()};

        private void SetFrustumToCamera() {
            for (int i = 0; i < FRUSTUM_PLANE_COUNT; i++) {
                Camera3D.FrustumPlane plane = pCamera3D.FrustumPlanes[i];
                ViewportNodeFrustum[i] = new Planef(plane.normal(), -plane.w());
            }
        }
    }

    public static final class BspFace {
        public int uFaceID = 0;
        public int uNodeID = 0;
    }

    // TODO(yoctozepto): hide these
    public int num_faces = 0;
    public final BspFace[] faces = new BspFace[1500];

    public int num_nodes = 0;
    public final BspRenderer_ViewportNode[] nodes = new BspRenderer_ViewportNode[150];

    public int uNumVisibleNotEmptySectors = 0;
    public final int[] pVisibleSectorIDs_toDrawDecorsActorsEtcFrom = new int[150];

    // AddFace recurses through AddNode, these are shared between the recursion levels.
    private static final RenderVertexSoft[] AddFace_originalFaceVertices = new RenderVertexSoft[64];
    private static final RenderVertexSoft[] AddFace_clippedFaceVertices = new RenderVertexSoft[64];

    public BspRenderer() {
        for (int i = 0; i < faces.length; i++)
            faces[i] = new BspFace();
        for (int i = 0; i < nodes.length; i++)
            nodes[i] = new BspRenderer_ViewportNode();
    }

    public void Clear() {
        // reset lists
        num_faces = 0;
        num_nodes = 0;
        uNumVisibleNotEmptySectors = 0;
    }

    //----- (0043F953) --------------------------------------------------------
    public void Render() {
        Clear();

        if (pBLVRenderParams.uPartySectorID != 0) {
            // set to current sector - using eye sector here because feet can be in other sector on horizontal portal
            nodes[0].uSectorID = pBLVRenderParams.uPartyEyeSectorID;
            // this node is being observed directly, not through another face
            nodes[0].uFaceID = -1;
            nodes[0].parentNodeId = -1;
            nodes[0].SetFrustumToCamera();
            AddSector(nodes[0].uSectorID);

            AddNode();
        }
    }

    //----- (004B0EA8) --------------------------------------------------------
    private void AddFace(int node_id, int uFaceID) {
        assert uFaceID > -1 && uFaceID < pIndoor.faces.size() : "please report with a nearby save file";

        BLVFace pFace = pIndoor.faces.get(uFaceID);
        pFace.attributes = pFace.attributes.with(FACE_SeenByParty);

        // NOTE(yoctozepto): the below happens, e.g., on various stairs
        // TODO(yoctozepto): might be nice to check if the vertices actually form a plane and not a line.
        //                   This could be done when loading the location and filtering out such broken faces
        if (pFace.vertexIds.length < 3)
            return; // nothing to render

        BspRenderer_ViewportNode currentNode = nodes[node_id];

        // check if any triangle of the face can be seen

        // TODO(yoctozepto): are face vertices consecutive? are face vertices shared/overlapping?
        for (int k = 0; k < pFace.vertexIds.length; ++k) {
            RenderVertexSoft vertex = new RenderVertexSoft();
            vertex.vWorldPosition = pIndoor.vertices.get(pFace.vertexIds[k]);
            AddFace_originalFaceVertices[k] = vertex;
        }

        // TODO(yoctozepto): original vertices could have been just Vec3f
        // clip to current viewing node frustum
        int pNewNumVertices = pCamera3D.ClipFaceToFrustum(AddFace_originalFaceVertices, pFace.vertexIds.length,
                AddFace_clippedFaceVertices, currentNode.ViewportNodeFrustum).uNumVertices();

        if (pNewNumVertices == 0)
            return; // no triangle of face in view

        if (!pFace.isPortal()) {
            // NOTE(yoctozepto): the below happens, e.g., on various stairs
            if (pFace.Invisible())
                return; // nothing to render

            // TODO(yoctozepto): does the below happen?
            // TODO(yoctozepto, pskelton): we should probably try to handle these faces as they are otherwise marked as
            //                             visible (see also OpenGLRenderer)
            if (pFace.GetTexture() == null)
                return; // nothing to render

            if (!pCamera3D.is_face_faced_to_camera(pFace))
                return; // we don't see the face, no need to render

            assert num_faces < 1500 : "please report with a nearby save file";

            // add face and return
            BspFace newFace = faces[num_faces];
            newFace.uFaceID = uFaceID;
            newFace.uNodeID = node_id;
            num_faces++;
            return;
        }

        // portals are invisible faces marking the transition between sectors

        // NOTE(yoctozepto): this is a quick test for a sure loop,
        //                   more cases are covered with the sector uniqueness check further on
        //                   logically, this would not be necessary to skip as the next test would cover that.
        //                   However, since we allow much about anything in the party node, it could happen that we
        //                   allow a "mirror image" through the portal the party is standing in - this will then filter
        //                   it out
        // dont add the face we are looking through
        if (currentNode.uFaceID == uFaceID)
            return;

        boolean isPortalFlipped = currentNode.uSectorID != pFace.sectorId;

        // NOTE(yoctozepto): (2) ignore a portal if it would be processed backwards to the party
        //                   as this might result in infinite loops.
        //                   See issues #417, #1869, and the locations in the "Mercenary Guild" and "Tunnels to Eeofol".
        //                   (1) processing these portals is required in the same node as party because getting really
        //                   close to them might cause them to appear on the wrong side
        //                   (this is very similar to the exception below with the camera frustum).
        //                   Still, because of seemingly unreliable frusta, this is not covering every possible loop
        //                   so there is another loop check further on.
        //                   Another use of this relatively simple condition is beyond loop prevention - it can also
        //                   optimise away unnecessary nodes - this happens in the "Mercenary Guild" in the meeting
        //                   room where there is a ceiling portal and the room is split artificially into two sectors
        //                   (just why?!) - running without this causes the second half of the room to be "seen" both
        //                   normally and via the ceiling (because its normal is in Z and it has frustum reset to
        //                   camera frustum)
        if (/*(1)*/ node_id != 0 && /*(2)*/ isPortalFlipped == pCamera3D.is_face_faced_to_camera(pFace))
            return;

        assert num_nodes < 150 : "please report with a nearby save file";

        // start to construct the new node
        BspRenderer_ViewportNode newNode = nodes[num_nodes];

        boolean isFrustumBuilt = PortalFunctions.CalcPortalShapePoly(pFace, AddFace_clippedFaceVertices,
                pNewNumVertices, newNode.ViewportNodeFrustum);

        if (!isFrustumBuilt)
            return; // no way we can see through this portal

        // new node should have new sector, use the back one if the front one is current
        newNode.uSectorID = isPortalFlipped ? pFace.sectorId : pFace.backSectorId;
        newNode.uFaceID = uFaceID;
        newNode.parentNodeId = node_id;

        // NOTE(yoctozepto): the final check for loops.
        //                   It happens that, despite the logic of previous checks being fine on paper, loops still
        //                   happen. There could be some subtle bug around the frusta construction or application that
        //                   escapes the perception of our small team of developers
        int nodeIdToCheck = currentNode.parentNodeId;
        while (nodeIdToCheck != -1) {
            if (nodes[nodeIdToCheck].uSectorID == newNode.uSectorID) // would mean we see a sector through itself
                return;
            nodeIdToCheck = nodes[nodeIdToCheck].parentNodeId;
        }

        // assume it is a new sector and check it below
        boolean isNewSector = true;

        // check if it is a new sector
        // NOTE(yoctozepto): having the same sector id in two nodes causes faces to be added twice
        //                   but this is expected because of how the view is constructed.
        //                   It is possible to have the same sector observed from two different portals
        //                   which give different views.
        //                   This is also recursive so we can have another portal in that duplicate sector
        //                   being observed differently from each portal that led to this sector.
        //                   An example is the open corridor in "Temple of Light".
        //                   See PR #1850 and issue #1704 for the discussion and save file
        for (int i = 0; i < num_nodes; i++) {
            if (nodes[i].uSectorID == newNode.uSectorID) {
                isNewSector = false;
                break;
            }
        }

        final int boundingslack = 128;

        // NOTE(yoctozepto): (1) when the party is standing near (in a `boundingslack`) a portal of the same node
        //                   (`id == 0`), then we need to fix the frustum because it is likely to clip the view too
        //                   much and miss to render the faces behind it
        //                   (2) normal in z (1/-1) does not work too well - similar issue happens, e.g., in "Temple of
        //                   Light" when looking at the indoor sky ceiling behind a portal in the big room before the
        //                   hidden stairs
        if (/* (1) */ (node_id == 0 && pFace.boundingBox.intersectsCube(pCamera3D.vCameraPos, boundingslack))
                || /* (2) */ (pFace.facePlane.normal().z() == 1.0 || pFace.facePlane.normal().z() == -1.0)) {
            newNode.SetFrustumToCamera();
        }

        // keep track of new sectors only
        if (isNewSector) {
            // NOTE(yoctozepto): the below happens, e.g., when looking back after entering the room behind hidden stairs
            //                   in "Temple of Light". There are lots of portals in sight from there
            // drop all sectors beyond config limit
            if (uNumVisibleNotEmptySectors >= engine.config.graphics.MaxVisibleSectors.value()) {
                MM_WARNING("Hit visible sector limit but needed to add new one!");
            } else {
                AddSector(newNode.uSectorID);
            }
        }

        AddNode(); // can recurse back to this function
    }

    //----- (00440639) --------------------------------------------------------
    private void AddNode() {
        int node_id = num_nodes;
        num_nodes++;

        BLVSector pSector = pIndoor.sectors.get(nodes[node_id].uSectorID);

        for (int i = 0; i < pSector.nonBspFaceIds.limit(); i++)
            AddFace(node_id, pSector.nonBspFaceIds.get(i)); // can recurse back to this function

        if (pSector.flags.has(SECTOR_HAS_BSP))
            AddBSPFaces(node_id, pSector.firstBspNode); // can recurse back to this function through AddFace
    }

    //----- (004406BC) --------------------------------------------------------
    private void AddBSPFaces(int node_id, int initialBSPNodeId) {
        int bspNodeId = initialBSPNodeId; // for tail recursion optimisation, see below

        BspRenderer_ViewportNode node = nodes[node_id];

        // NOTE(yoctozepto): tail recursion optimisation.
        //                   Normally, this BSP node exploration is recursive on two branches but the second recursion
        //                   can be optimised because it's in the tail call position - in here, it has been optimised
        //                   explicitly through the following loop
        do {
            BLVSector pSector = pIndoor.sectors.get(node.uSectorID);
            BSPNode bspNode = pIndoor.nodes.get(bspNodeId);
            BLVFace pFace = pIndoor.faces.get(pSector.faceIds.get(bspNode.uBSPFaceIDOffset));

            boolean isFaceFront = pCamera3D.is_face_faced_to_camera(pFace);
            // NOTE(yoctozepto): if the face is a portal going from a different sector, then its normal is inverted,
            //                   so invert the computed value
            if (pFace.isPortal() && pFace.sectorId != node.uSectorID)
                isFaceFront = !isFaceFront;

            int otherBSPNodeId = isFaceFront ? bspNode.uBack : bspNode.uFront;

            if (otherBSPNodeId != -1)
                AddBSPFaces(node_id, otherBSPNodeId);

            for (int i = 0; i < bspNode.uNumBSPFaces; i++) // can recurse back to this function through AddNode
                AddFace(node_id, pSector.faceIds.get(bspNode.uBSPFaceIDOffset + i));

            // tail recursion optimised call
            bspNodeId = isFaceFront ? bspNode.uFront : bspNode.uBack;
        } while (bspNodeId != -1);
    }

    private void AddSector(int sectorId) {
        pVisibleSectorIDs_toDrawDecorsActorsEtcFrom[uNumVisibleNotEmptySectors] = sectorId;
        uNumVisibleNotEmptySectors++;
    }
}
