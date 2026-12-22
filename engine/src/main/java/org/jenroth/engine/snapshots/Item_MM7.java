package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class Item_MM7 implements BinaryWritable {
    public static final int SIZE = 0x24;

    public int itemId;
    // Potion power for potions, attribute index + 1 for standard enchantments.
    public int standardEnchantmentOrPotionPower;
    public int standardEnchantmentStrength;
    public int specialEnchantmentOrGoldAmount; // Gold amount for gold, otherwise special enchantment.
    public int numCharges;
    public int flags;
    public int equippedSlot;
    public int maxCharges;
    // Only for full lich jars. 1-based index of the character whose essence it stored in it.
    public int lichJarCharacterIndex;
    public int _pad;
    public long enchantmentExpirationTime;

    public static Item_MM7 read(BinaryReader reader) {
        Item_MM7 result = new Item_MM7();
        result.itemId = reader.i32();
        result.standardEnchantmentOrPotionPower = reader.i32();
        result.standardEnchantmentStrength = reader.i32();
        result.specialEnchantmentOrGoldAmount = reader.i32();
        result.numCharges = reader.i32();
        result.flags = reader.i32();
        result.equippedSlot = reader.u8();
        result.maxCharges = reader.u8();
        result.lichJarCharacterIndex = reader.u8();
        result._pad = reader.u8();
        result.enchantmentExpirationTime = reader.i64();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i32(itemId);
        writer.i32(standardEnchantmentOrPotionPower);
        writer.i32(standardEnchantmentStrength);
        writer.i32(specialEnchantmentOrGoldAmount);
        writer.i32(numCharges);
        writer.i32(flags);
        writer.u8(equippedSlot);
        writer.u8(maxCharges);
        writer.u8(lichJarCharacterIndex);
        writer.u8(_pad);
        writer.i64(enchantmentExpirationTime);
    }
}
