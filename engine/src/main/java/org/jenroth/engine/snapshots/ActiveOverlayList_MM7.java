package org.jenroth.engine.snapshots;

import java.util.stream.Stream;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class ActiveOverlayList_MM7 implements BinaryWritable {
    public static final int SIZE = 0x3F0;

    public ActiveOverlay_MM7[] overlays = Stream.generate(ActiveOverlay_MM7::new)
            .limit(50).toArray(ActiveOverlay_MM7[]::new);
    public int field_3E8;
    public int redraw;

    public static ActiveOverlayList_MM7 read(BinaryReader reader) {
        ActiveOverlayList_MM7 result = new ActiveOverlayList_MM7();
        reader.array(result.overlays, ActiveOverlay_MM7::read);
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
