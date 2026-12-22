package org.jenroth.engine.objects;

import org.jenroth.library.geometry.Recti;

/**
 * Lightweight descriptor giving access to an item owned by an {@code Inventory}.
 *
 * {@code InventoryEntry} can be in an invalid state, {@link #get()} returns null in this case. Check for validity
 * with {@link #isValid()}.
 */
public final class InventoryEntry {
    private final Inventory _inventory;
    private final int _index;

    public InventoryEntry() {
        _inventory = null;
        _index = -1;
    }

    InventoryEntry(Inventory inventory, int index) {
        assert inventory != null;
        assert index >= 0 && index < inventory.capacity();
        _inventory = inventory;
        _index = index;
    }

    public boolean isValid() {
        return _inventory != null && _inventory.recordItem(_index).itemId != ItemId.ITEM_NULL;
    }

    public Item get() {
        return isValid() ? _inventory.recordItem(_index) : null;
    }

    public InventoryZone zone() {
        return isValid() ? _inventory.recordZone(_index) : InventoryZone.INVENTORY_ZONE_INVALID;
    }

    public Recti geometry() {
        return isValid() ? _inventory.recordGeometry(_index) : new Recti();
    }

    public ItemSlot slot() {
        return isValid() ? _inventory.recordSlot(_index) : ItemSlot.ITEM_SLOT_INVALID;
    }

    public int index() {
        return _index;
    }

    Inventory inventory() {
        return _inventory;
    }
}
