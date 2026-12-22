package org.jenroth.engine.graphics;

import org.jenroth.engine.Pid;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;

public class RenderBillboard {
    public Vec2f screenspace_projection_factor = new Vec2f();
    public GraphicsImage sprite = null;
    public short uPaletteId = 0;
    public int uIndoorSectorID = 0;
    public Flags<BillboardFlag> flags = Flags.none();
    public Vec3f worldPos = new Vec3f();
    public Vec2f screenPos = new Vec2f();
    public int view_space_z = 0;
    public float view_space_L2 = 0.0f;
    public Pid object_pid = new Pid();
    public int dimming_level = 0; // uint16_t
    public Color sTintColor = new Color();

    public RenderBillboard copy() {
        RenderBillboard result = new RenderBillboard();
        result.screenspace_projection_factor = screenspace_projection_factor;
        result.sprite = sprite;
        result.uPaletteId = uPaletteId;
        result.uIndoorSectorID = uIndoorSectorID;
        result.flags = flags;
        result.worldPos = worldPos;
        result.screenPos = screenPos;
        result.view_space_z = view_space_z;
        result.view_space_L2 = view_space_L2;
        result.object_pid = object_pid;
        result.dimming_level = dimming_level;
        result.sTintColor = sTintColor;
        return result;
    }
}
