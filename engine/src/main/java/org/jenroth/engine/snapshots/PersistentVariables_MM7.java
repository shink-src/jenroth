package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class PersistentVariables_MM7 implements BinaryWritable {
    public static final int SIZE = 0xC8;

    public int[] mapVars = new int[75];
    public int[] decorVars = new int[125];

    public static PersistentVariables_MM7 read(BinaryReader reader) {
        PersistentVariables_MM7 result = new PersistentVariables_MM7();
        result.mapVars = reader.u8Array(75);
        result.decorVars = reader.u8Array(125);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert mapVars.length == 75;
        writer.u8Array(mapVars);
        assert decorVars.length == 125;
        writer.u8Array(decorVars);
    }
}
