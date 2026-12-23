package org.jenroth.engine.snapshots;

import java.util.stream.Stream;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class ActiveOverlayListMm7 implements BinaryWritable {
    public static final int SIZE = 0x3F0;

    public ActiveOverlayMm7[] overlays = Stream.generate(ActiveOverlayMm7::new)
            .limit(50).toArray(ActiveOverlayMm7[]::new);
    public int field_3E8;
    public int redraw;

    public static ActiveOverlayListMm7 read(BinaryReader reader) {
        ActiveOverlayListMm7 result = new ActiveOverlayListMm7();
        reader.array(result.overlays, ActiveOverlayMm7::read);
        result.field_3E8 = reader.i32();
        result.redraw = reader.i32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert overlays.length == 50;
        writer.elements(overlays);
        writer.i32(field_3E8);
        writer.i32(redraw);
    }
}
