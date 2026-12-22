package org.jenroth.engine.graphics;

import org.jenroth.core.time.Duration;
import org.jenroth.library.color.Color;

public class TrailParticle {
    public byte field_0 = 0;
    public byte field_1 = 0;
    public byte field_2 = 0;
    public byte field_3 = 0;
    public byte field_4 = 0;
    public byte field_5 = 0;
    public short x = 0;
    public short y = 0;
    public short z = 0;
    public Duration time_left = new Duration();
    public Duration time_to_live = new Duration();
    public byte field_10 = 0;
    public byte field_11 = 0;
    public byte field_12 = 0;
    public byte field_13 = 0;
    public Color color = new Color();
    public byte field_16 = 0;
    public byte field_17 = 0;

    public TrailParticle copy() {
        TrailParticle result = new TrailParticle();
        result.field_0 = field_0;
        result.field_1 = field_1;
        result.field_2 = field_2;
        result.field_3 = field_3;
        result.field_4 = field_4;
        result.field_5 = field_5;
        result.x = x;
        result.y = y;
        result.z = z;
        result.time_left = time_left;
        result.time_to_live = time_to_live;
        result.field_10 = field_10;
        result.field_11 = field_11;
        result.field_12 = field_12;
        result.field_13 = field_13;
        result.color = color;
        result.field_16 = field_16;
        result.field_17 = field_17;
        return result;
    }
}
