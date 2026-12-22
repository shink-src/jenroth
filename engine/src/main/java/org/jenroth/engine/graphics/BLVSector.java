package org.jenroth.engine.graphics;

import org.jenroth.library.geometry.BBoxf;
import org.jenroth.utility.Flags;

import java.nio.IntBuffer;

/**
 * Note that all the id buffers of a sector are slices of {@code IndoorLocation::sectorData} or
 * {@code IndoorLocation::sectorLightData}, with the ids at indices {@code [0, limit())}.
 */
public class BLVSector {
    public Flags<SectorFlag> flags = Flags.none();
    public IntBuffer floorIds = IntBuffer.allocate(0); // Indices into IndoorLocation::faces for floor faces.
    public IntBuffer wallIds = IntBuffer.allocate(0); // Indices into IndoorLocation::faces for wall faces.
    public IntBuffer ceilingIds = IntBuffer.allocate(0); // Indices into IndoorLocation::faces for ceiling faces.
    public IntBuffer portalIds = IntBuffer.allocate(0); // Indices into IndoorLocation::faces for portal faces.
    // Subspan of faceIds for faces not in BSP tree, stored first in faceIds.
    public IntBuffer nonBspFaceIds = IntBuffer.allocate(0);
    public IntBuffer faceIds = IntBuffer.allocate(0); // Indices into IndoorLocation::faces for BSP traversal.
    public IntBuffer decorationIds = IntBuffer.allocate(0); // Indices into pLevelDecorations.
    public IntBuffer lightIds = IntBuffer.allocate(0); // Indices into IndoorLocation::lights.
    public short minAmbientLightLevel; // Minimum ambient light level, might actually be max ambient dim.
    public short firstBspNode; // Index into IndoorLocation::nodes, or -1 if none.
    public BBoxf boundingBox = new BBoxf(); // Axis-aligned bounding box of this sector.
}
