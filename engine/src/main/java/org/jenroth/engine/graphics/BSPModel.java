package org.jenroth.engine.graphics;

import org.jenroth.library.geometry.BBoxi;
import org.jenroth.library.geometry.Vec3f;

import java.util.ArrayList;
import java.util.List;

public class BSPModel {
    public int index = 0;
    public Vec3f position = new Vec3f();
    public BBoxi boundingBox = new BBoxi();
    public Vec3f boundingCenter = new Vec3f();
    public float boundingRadius = 0;

    public int[] faces = new int[0]; // Indices into OutdoorLocation::faces.
    public List<BSPNode> nodes = new ArrayList<>();
}
