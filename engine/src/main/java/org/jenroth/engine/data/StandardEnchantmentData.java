package org.jenroth.engine.data;

import static org.jenroth.engine.objects.ItemType.ITEM_TYPE_FIRST_NORMAL_ENCHANTABLE;
import static org.jenroth.engine.objects.ItemType.ITEM_TYPE_LAST_NORMAL_ENCHANTABLE;

import org.jenroth.engine.objects.ItemType;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public final class StandardEnchantmentData {
    public String attributeName = ""; // Name of the attribute this applies to, e.g. "Might" or "Armsmaster skill".
    public String itemSuffix = ""; // Suffix for the enchanted item, e.g. "of Might" or "of Arms".
    public final IndexedArray<ItemType, Integer> chanceByItemType = IndexedArray.filled(
            Segment.of(ITEM_TYPE_FIRST_NORMAL_ENCHANTABLE, ITEM_TYPE_LAST_NORMAL_ENCHANTABLE), () -> 0);
}
