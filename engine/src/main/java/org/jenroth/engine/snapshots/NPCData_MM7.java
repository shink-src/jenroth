package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class NPCData_MM7 implements BinaryWritable {
    public static final int SIZE = 0x4C;

    public Pointer_MM7 name = new Pointer_MM7();
    public int portraitId;
    public int flags;
    public int fame;
    public int rep;
    public int house;
    public int profession;
    public int greetingIndex;
    public int canJoin;
    public int field_24;
    public int evt_A;
    public int evt_B;
    public int evt_C;
    public int evt_D;
    public int evt_E;
    public int evt_F;
    public int sex;
    public int hasUsedAbility;
    public int newsTopic;

    public static NPCData_MM7 read(BinaryReader reader) {
        NPCData_MM7 result = new NPCData_MM7();
        result.name = Pointer_MM7.read(reader);
        result.portraitId = reader.i32();
        result.flags = reader.i32();
        result.fame = reader.i32();
        result.rep = reader.i32();
        result.house = reader.i32();
        result.profession = reader.i32();
        result.greetingIndex = reader.i32();
        result.canJoin = reader.i32();
        result.field_24 = reader.i32();
        result.evt_A = reader.i32();
        result.evt_B = reader.i32();
        result.evt_C = reader.i32();
        result.evt_D = reader.i32();
        result.evt_E = reader.i32();
        result.evt_F = reader.i32();
        result.sex = reader.i32();
        result.hasUsedAbility = reader.i32();
        result.newsTopic = reader.i32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        name.write(writer);
        writer.i32(portraitId);
        writer.i32(flags);
        writer.i32(fame);
        writer.i32(rep);
        writer.i32(house);
        writer.i32(profession);
        writer.i32(greetingIndex);
        writer.i32(canJoin);
        writer.i32(field_24);
        writer.i32(evt_A);
        writer.i32(evt_B);
        writer.i32(evt_C);
        writer.i32(evt_D);
        writer.i32(evt_E);
        writer.i32(evt_F);
        writer.i32(sex);
        writer.i32(hasUsedAbility);
        writer.i32(newsTopic);
    }
}
