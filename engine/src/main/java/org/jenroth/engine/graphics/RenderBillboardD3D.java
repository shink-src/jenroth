package org.jenroth.engine.graphics;

import org.jenroth.utility.IntEnum;

public class RenderBillboardD3D {
    public enum OpacityType implements IntEnum {
        Transparent(0),
        Opaque_1(1),
        Opaque_2(2),
        Opaque_3(3),
        NoBlend(0xFFFFFFFF);

        private final int value;
        OpacityType(int value) { this.value = value; }
        @Override public int value() { return value; }

        public static OpacityType of(int value) { return IntEnum.of(OpacityType.class, value); }
    }

    public GraphicsImage texture = null;
    public int uNumVertices = 4;
    public final RenderVertexD3D3[] pQuads = new RenderVertexD3D3[4];
    public OpacityType opacity = OpacityType.Transparent;

    public int view_space_z = 0;
    public int sParentBillboardID = -1;
    public int paletteId = 0;
    public float view_space_L2 = 0.0f;

    public RenderBillboardD3D() {
        for (int i = 0; i < pQuads.length; i++)
            pQuads[i] = new RenderVertexD3D3();
    }

    public RenderBillboardD3D copy() {
        RenderBillboardD3D result = new RenderBillboardD3D();
        result.texture = texture;
        result.uNumVertices = uNumVertices;
        for (int i = 0; i < pQuads.length; i++)
            result.pQuads[i] = pQuads[i].copy();
        result.opacity = opacity;
        result.view_space_z = view_space_z;
        result.sParentBillboardID = sParentBillboardID;
        result.paletteId = paletteId;
        result.view_space_L2 = view_space_L2;
        return result;
    }
}
