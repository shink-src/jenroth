package org.jenroth.engine.objects;

import org.jenroth.library.geometry.Recti;

/**
 * Lightweight descriptor giving access to an item owned by an {@code Inventory}.
 *
 * {@code InventoryEntry} can be in an invalid state, {@link #get()} returns null in this case. Check for validity
 * with {@link #isValid()}.
 */
public final class InventoryEntry {
    private final Inventory inventory;
    private final int index;

    public InventoryEntry() {
        inventory = null;
        index = -1;
    }

    InventoryEntry(Inventory inventory, int index) {
        assert inventory != null;
        assert index >= 0 && index < inventory.capacity();
        this.inventory = inventory;
        this.index = index;
    }

    public boolean isValid() {
        return inventory != null && inventory.recordItem(index).itemId != ItemId.ITEM_NULL;
    }

    public Item get() {
        return isValid() ? inventory.recordItem(index) : null;
    }

    public InventoryZone zone() {
        return isValid() ? inventory.recordZone(index) : InventoryZone.INVENTORY_ZONE_INVALID;
    }

    public Recti geometry() {
        return isValid() ? inventory.recordGeometry(index) : new Recti();
    }

    public ItemSlot slot() {
        return isValid() ? inventory.recordSlot(index) : ItemSlot.ITEM_SLOT_INVALID;
    }

    public int index() {
        return index;
    }

    Inventory inventory() {
        return inventory;
    }
}
