package org.jenroth.engine.data;

import static org.jenroth.engine.objects.ItemType.ITEM_TYPE_FIRST_SPECIAL_ENCHANTABLE;
import static org.jenroth.engine.objects.ItemType.ITEM_TYPE_LAST_SPECIAL_ENCHANTABLE;

import org.jenroth.engine.objects.ItemType;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public final class SpecialEnchantmentData {
    public String description = ""; // Enchantment description, e.g. "Explosive impact!".
    // Suffix or prefix for the enchanted item, e.g. "of Carnage". Whether it's a prefix or a suffix is hardcoded in item
    // name generation function.
    public String itemSuffixOrPrefix = "";
    public final IndexedArray<ItemType, Byte> chanceByItemType = IndexedArray.filled(
            Segment.of(ITEM_TYPE_FIRST_SPECIAL_ENCHANTABLE, ITEM_TYPE_LAST_SPECIAL_ENCHANTABLE), () -> (byte) 0);
    public int valueAdd = 0; // Value in gold added to enchanted item's base value.
    public int valueMul = 1; // Multiplier for enchanted item's base value.
    public int enchantmentLevel = 0; // In [0, 3].
}
