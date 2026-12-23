package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

/**
 * Logical location of an {@code Item} inside an {@code Inventory}.
 */
public enum InventoryZone implements IntEnum {
    /** This is for invalid inventory entries. */
    INVENTORY_ZONE_INVALID(0),

    /** Item is effectively hidden. Applies only to chest inventory. MM7 had chests that were filled to the brim with
     * stuff, so that there was simply not enough chest space to place all the items, and some items ended up hidden.
     * See {@code chest_try_place_items} config option. */
    INVENTORY_ZONE_STASH(1),

    /** Item is stored in the inventory grid. */
    INVENTORY_ZONE_GRID(2),

    /** Item is worn by a character. Applies only to character inventory. */
    INVENTORY_ZONE_EQUIPMENT(3);

    private final int value;

    InventoryZone(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static InventoryZone of(int value) {
        return IntEnum.of(InventoryZone.class, value);
    }
}
