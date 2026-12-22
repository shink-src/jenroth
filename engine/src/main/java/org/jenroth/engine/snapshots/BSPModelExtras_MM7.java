package org.jenroth.engine.snapshots;

import java.util.ArrayList;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.geometry.Vec3i;

/**
 * Variable-sized data of one BSP model in a `.odm` file, sized by its `BSPModelData_MM7`.
 */
public final class BSPModelExtras_MM7 {
    public ArrayList<Vec3i> vertices = new ArrayList<>();
    public ArrayList<ODMFace_MM7> faces = new ArrayList<>();
    public int[] facesOrdering = new int[0]; // Seems to be filled either with zeros or garbage, not used in OE.
    public ArrayList<BSPNode_MM7> bspNodes = new ArrayList<>();
    public ArrayList<byte[]> faceTextures = new ArrayList<>(); // char[10] each.

    public static BSPModelExtras_MM7 read(BinaryReader reader, BSPModelData_MM7 model) {
        BSPModelExtras_MM7 result = new BSPModelExtras_MM7();
        result.vertices = reader.array(model.numVertices, BinaryReader::vec3i);
        result.faces = reader.array(model.numFaces, ODMFace_MM7::read);
        result.facesOrdering = reader.u16Array(model.numFaces);
        result.bspNodes = reader.array(model.numNodes, BSPNode_MM7::read);
        result.faceTextures = reader.array(model.numFaces, r -> r.bytes(10));
        return result;
    }
}
