package org.jenroth.engine.snapshots;

import java.util.stream.Stream;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.geometry.Vec3s;

public final class Actor_MM7 implements BinaryWritable {
    public static final int SIZE = 0x344;

    // In MM7 this was an actor name as displayed in the status bar, but not in popups
    // (popups take actor names from the data tables). We don't use this field in OE and
    // just use the names from the data tables. This makes way more sense especially when
    // game data localization doesn't match the saved game's localization.
    public byte[] name = new byte[32];
    public short npcId;
    public short field_22;
    public int attributes;
    public short hp;
    public byte[] _pad = new byte[2];
    public MonsterInfo_MM7 monsterInfo = new MonsterInfo_MM7();
    public short field_84; // Supposedly has smth to do with actor ranged attack? Always 0 in MM7.
    public short monsterId;
    public int radius;
    public int height;
    public int moveSpeed;
    public Vec3s pos = new Vec3s();
    public Vec3s velocity = new Vec3s();
    public int yawAngle;
    public int pitchAngle;
    public short sectorId;
    public int currentActionLength;
    public Vec3s initialPosition = new Vec3s();
    public Vec3s guardingPosition = new Vec3s();
    public int tetherDistance;
    public short aiState;
    public int currentActionAnimation;
    public int carriedItemId;
    public byte[] _pad2 = new byte[2];
    public int currentActionTime;
    public int[] spriteIds = new int[8];
    public int[] soundSampleIds = new int[4];
    // An artifact of the original memory layout, zero is ACTOR_BUFF_NONE.
    // It's not used for anything in vanilla and simply dropped in OE.
    public SpellBuff_MM7 actorBuffZeroUnused = new SpellBuff_MM7();
    public SpellBuff_MM7[] buffs = Stream.generate(SpellBuff_MM7::new).limit(21).toArray(SpellBuff_MM7[]::new);
    public Item_MM7[] items = Stream.generate(Item_MM7::new).limit(4).toArray(Item_MM7[]::new);
    public int group;
    public int hostilityGroup; // 0 = default (derive from monster type), 9999 = party ally, other = MonsterType value.
    public ActorJob_MM7[] scheduledJobs = Stream.generate(ActorJob_MM7::new).limit(8).toArray(ActorJob_MM7[]::new);
    public int summonerId;
    public int lastCharacterIdToHit;
    public int uniqueNameIndex;
    public byte[] field_338 = new byte[12];

    public static Actor_MM7 read(BinaryReader reader) {
        Actor_MM7 result = new Actor_MM7();
        result.name = reader.bytes(32);
        result.npcId = reader.i16();
        result.field_22 = reader.i16();
        result.attributes = reader.i32();
        result.hp = reader.i16();
        result._pad = reader.bytes(2);
        result.monsterInfo = MonsterInfo_MM7.read(reader);
        result.field_84 = reader.i16();
        result.monsterId = reader.i16();
        result.radius = reader.u16();
        result.height = reader.u16();
        result.moveSpeed = reader.u16();
        result.pos = reader.vec3s();
        result.velocity = reader.vec3s();
        result.yawAngle = reader.u16();
        result.pitchAngle = reader.u16();
        result.sectorId = reader.i16();
        result.currentActionLength = reader.u16();
        result.initialPosition = reader.vec3s();
        result.guardingPosition = reader.vec3s();
        result.tetherDistance = reader.u16();
        result.aiState = reader.i16();
        result.currentActionAnimation = reader.u16();
        result.carriedItemId = reader.u16();
        result._pad2 = reader.bytes(2);
        result.currentActionTime = reader.i32();
        result.spriteIds = reader.u16Array(8);
        result.soundSampleIds = reader.u16Array(4);
        result.actorBuffZeroUnused = SpellBuff_MM7.read(reader);
        reader.array(result.buffs, SpellBuff_MM7::read);
        reader.array(result.items, Item_MM7::read);
        result.group = reader.i32();
        result.hostilityGroup = reader.i32();
        reader.array(result.scheduledJobs, ActorJob_MM7::read);
        result.summonerId = reader.i32();
        result.lastCharacterIdToHit = reader.i32();
        result.uniqueNameIndex = reader.i32();
        result.field_338 = reader.bytes(12);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert name.length == 32;
        writer.bytes(name);
        writer.i16(npcId);
        writer.i16(field_22);
        writer.i32(attributes);
        writer.i16(hp);
        assert _pad.length == 2;
        writer.bytes(_pad);
        monsterInfo.write(writer);
        writer.i16(field_84);
        writer.i16(monsterId);
        writer.u16(radius);
        writer.u16(height);
        writer.u16(moveSpeed);
        writer.vec3s(pos);
        writer.vec3s(velocity);
        writer.u16(yawAngle);
        writer.u16(pitchAngle);
        writer.i16(sectorId);
        writer.u16(currentActionLength);
        writer.vec3s(initialPosition);
        writer.vec3s(guardingPosition);
        writer.u16(tetherDistance);
        writer.i16(aiState);
        writer.u16(currentActionAnimation);
        writer.u16(carriedItemId);
        assert _pad2.length == 2;
        writer.bytes(_pad2);
        writer.i32(currentActionTime);
        assert spriteIds.length == 8;
        writer.u16Array(spriteIds);
        assert soundSampleIds.length == 4;
        writer.u16Array(soundSampleIds);
        actorBuffZeroUnused.write(writer);
        assert buffs.length == 21;
        writer.elements(buffs);
        assert items.length == 4;
        writer.elements(items);
        writer.i32(group);
        writer.i32(hostilityGroup);
        assert scheduledJobs.length == 8;
        writer.elements(scheduledJobs);
        writer.i32(summonerId);
        writer.i32(lastCharacterIdToHit);
        writer.i32(uniqueNameIndex);
        assert field_338.length == 12;
        writer.bytes(field_338);
    }
}
