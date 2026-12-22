package org.jenroth.engine.tables;

import static org.jenroth.utility.string.Transformations.unquote;

import org.jenroth.engine.objects.ItemId;
import org.jenroth.library.serialization.CommonSerialization;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.memory.Blob;

public final class MessageScrollTable {
    public static final IndexedArray<ItemId, String> pMessageScrolls = IndexedArray.filled(
            Segment.of(ItemId.ITEM_FIRST_MESSAGE_SCROLL, ItemId.ITEM_LAST_MESSAGE_SCROLL), () -> "");

    /**
     * @offset 0x4764C2
     */
    public static void initializeMessageScrolls(Blob scrolls) {
        // scroll.txt table structure: item index | message text (localized) | scroll title (localized, not used) |
        //                             (empty).
        for (String line : TableText.dataLines(scrolls, 1)) {
            String[] tokens = TableText.cells(line, 2);
            if (tokens[0].isEmpty())
                continue; // Skip tab-only trailing lines.

            ItemId i = ItemId.of(CommonSerialization.INT.deserialize(tokens[0]));
            pMessageScrolls.set(i, unquote(tokens[1]));
        }
    }

    private MessageScrollTable() {
    }
}
