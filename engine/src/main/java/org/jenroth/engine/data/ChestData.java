package org.jenroth.engine.data;

import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

public final class ChestData {
    public String textureName = ""; // Chest texture (in icons.lod).
    public Sizei size = new Sizei(); // Size in inventory cells.
    public Vec2i inventoryOffset = new Vec2i(); // Offset of the inventory matrix inside the chest texture.
}
