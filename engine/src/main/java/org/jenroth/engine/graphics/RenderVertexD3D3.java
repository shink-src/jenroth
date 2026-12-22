package org.jenroth.engine.graphics;

import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec3f;

public class RenderVertexD3D3 {
    public Vec3f pos = new Vec3f();
    public float rhw = 0.0f;
    public Color diffuse = new Color();
    public Vec2f texcoord = new Vec2f();

    public RenderVertexD3D3 copy() {
        RenderVertexD3D3 result = new RenderVertexD3D3();
        result.pos = pos;
        result.rhw = rhw;
        result.diffuse = diffuse;
        result.texcoord = texcoord;
        return result;
    }
}
