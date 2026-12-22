package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.geometry.Vec3i;
import org.jenroth.library.geometry.Vec3s;

public final class SpriteObject_MM7 implements BinaryWritable {
    public static final int SIZE = 0x70;

    public int spriteId;
    public int objectDescId;
    public Vec3i position = new Vec3i();
    public Vec3s velocity = new Vec3s();
    public int yawAngle;
    // Index into SoundInfo_MM7::soundData of the cast sound, 1-4 for quick spells,
    // 9-12 for wand and blaster shots, 0 for everything else. When the projectile
    // hits, vanilla plays the impact sound from that slot plus 4. OE plays sounds
    // by id, so we write 0 and never read it.
    public int preloadedSoundSlotUnused;
    public int uAttributes;
    public short uSectorID;
    public int uTimeSinceCreated;
    public short tempLifetime;
    public short field_22_glow_radius_multiplier;
    public Item_MM7 containing_item = new Item_MM7();
    public int uSpellID;
    public int spell_level;
    public int spell_skill;
    public int field_54;
    public int spell_caster_pid;
    public int spell_target_pid;
    public byte field_60_distance_related_prolly_lod;
    public byte spellCasterAbility;
    public int _pad;
    public Vec3i initialPosition = new Vec3i();

    public static SpriteObject_MM7 read(BinaryReader reader) {
        SpriteObject_MM7 result = new SpriteObject_MM7();
        result.spriteId = reader.u16();
        result.objectDescId = reader.u16();
        result.position = reader.vec3i();
        result.velocity = reader.vec3s();
        result.yawAngle = reader.u16();
        result.preloadedSoundSlotUnused = reader.u16();
        result.uAttributes = reader.u16();
        result.uSectorID = reader.i16();
        result.uTimeSinceCreated = reader.u16();
        result.tempLifetime = reader.i16();
        result.field_22_glow_radius_multiplier = reader.i16();
        result.containing_item = Item_MM7.read(reader);
        result.uSpellID = reader.i32();
        result.spell_level = reader.i32();
        result.spell_skill = reader.i32();
        result.field_54 = reader.i32();
        result.spell_caster_pid = reader.i32();
        result.spell_target_pid = reader.i32();
        result.field_60_distance_related_prolly_lod = reader.i8();
        result.spellCasterAbility = reader.i8();
        result._pad = reader.u16();
        result.initialPosition = reader.vec3i();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.u16(spriteId);
        writer.u16(objectDescId);
        writer.vec3i(position);
        writer.vec3s(velocity);
        writer.u16(yawAngle);
        writer.u16(preloadedSoundSlotUnused);
        writer.u16(uAttributes);
        writer.i16(uSectorID);
        writer.u16(uTimeSinceCreated);
        writer.i16(tempLifetime);
        writer.i16(field_22_glow_radius_multiplier);
        containing_item.write(writer);
        writer.i32(uSpellID);
        writer.i32(spell_level);
        writer.i32(spell_skill);
        writer.i32(field_54);
        writer.i32(spell_caster_pid);
        writer.i32(spell_target_pid);
        writer.i8(field_60_distance_related_prolly_lod);
        writer.i8(spellCasterAbility);
        writer.u16(_pad);
        writer.vec3i(initialPosition);
    }
}
