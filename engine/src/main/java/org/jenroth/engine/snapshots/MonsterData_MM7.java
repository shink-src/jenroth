package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class MonsterData_MM7 implements BinaryWritable {
    public static final int SIZE = 152;

    public int monsterHeight;
    public int monsterRadius;
    public int movementSpeed;
    public short toHitRadius;
    public int tintColor;
    public int[] soundSampleIds = new int[4];
    public byte[] internalMonsterName = new byte[32]; // Internal monster name, e.g. "Angel A".
    public byte[][] spriteNames = new byte[8][10]; // Sprite names, to be looked up in sprite frame table.
    public byte[][] spriteNamesUnused = new byte[2][10];

    public static MonsterData_MM7 read(BinaryReader reader) {
        MonsterData_MM7 result = new MonsterData_MM7();
        result.monsterHeight = reader.u16();
        result.monsterRadius = reader.u16();
        result.movementSpeed = reader.u16();
        result.toHitRadius = reader.i16();
        result.tintColor = reader.i32();
        result.soundSampleIds = reader.u16Array(4);
        result.internalMonsterName = reader.bytes(32);
        for (int i = 0; i < 8; i++)
            result.spriteNames[i] = reader.bytes(10);
        for (int i = 0; i < 2; i++)
            result.spriteNamesUnused[i] = reader.bytes(10);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.u16(monsterHeight);
        writer.u16(monsterRadius);
        writer.u16(movementSpeed);
        writer.i16(toHitRadius);
        writer.i32(tintColor);
        assert soundSampleIds.length == 4;
        writer.u16Array(soundSampleIds);
        assert internalMonsterName.length == 32;
        writer.bytes(internalMonsterName);
        assert spriteNames.length == 8;
        for (byte[] element : spriteNames) {
            assert element.length == 10;
            writer.bytes(element);
        }
        assert spriteNamesUnused.length == 2;
        for (byte[] element : spriteNamesUnused) {
            assert element.length == 10;
            writer.bytes(element);
        }
    }
}
