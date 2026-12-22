package org.jenroth.engine.graphics;

import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec3f;

public class RenderVertexSoft {
    public Vec3f vWorldPosition = new Vec3f();
    public Vec3f vWorldViewPosition = new Vec3f();
    public Vec2f vWorldViewProj = new Vec2f();
    public float _rhw = 0;
    public float u = 0;
    public float v = 0;
    public float flt_2C = 0;

    public RenderVertexSoft copy() {
        RenderVertexSoft result = new RenderVertexSoft();
        result.vWorldPosition = vWorldPosition;
        result.vWorldViewPosition = vWorldViewPosition;
        result.vWorldViewProj = vWorldViewProj;
        result._rhw = _rhw;
        result.u = u;
        result.v = v;
        result.flt_2C = flt_2C;
        return result;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RenderVertexSoft r
                && vWorldPosition.equals(r.vWorldPosition)
                && vWorldViewPosition.equals(r.vWorldViewPosition)
                && vWorldViewProj.equals(r.vWorldViewProj)
                && _rhw == r._rhw && u == r.u && v == r.v && flt_2C == r.flt_2C;
    }

    @Override
    public int hashCode() {
        int result = vWorldPosition.hashCode();
        result = 31 * result + vWorldViewPosition.hashCode();
        result = 31 * result + vWorldViewProj.hashCode();
        result = 31 * result + Float.hashCode(_rhw + 0.0f);
        result = 31 * result + Float.hashCode(u + 0.0f);
        result = 31 * result + Float.hashCode(v + 0.0f);
        return 31 * result + Float.hashCode(flt_2C + 0.0f);
    }
}
