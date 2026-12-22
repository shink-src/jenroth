package org.jenroth.engine.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.objects.InventoryZone.*;
import static org.jenroth.engine.objects.ItemId.*;
import static org.jenroth.engine.objects.ItemSlot.*;

import org.junit.jupiter.api.Test;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

class InventoryTest {
    // Item sizes come from the item table, so they are hardcoded here.
    private static final class TestItem extends Item {
        TestItem(ItemId itemId) {
            super(itemId);
        }

        @Override
        public Sizei inventorySize() {
            return switch (itemId) {
                case ITEM_BRASS_RING, ITEM_ANGELS_RING -> new Sizei(1, 1);
                case ITEM_DAGGER -> new Sizei(1, 3);
                case ITEM_CRUDE_LONGSWORD -> new Sizei(1, 5);
                case ITEM_FULL_HELM -> new Sizei(2, 2);
                default -> super.inventorySize();
            };
        }
    }

    @Test
    void initialization() {
        Inventory inventory = new Inventory(new Sizei(5, 5), 50);
        assertEquals(new Sizei(5, 5), inventory.gridSize());
        assertEquals(0, inventory.size());
        assertEquals(50, inventory.capacity());
    }

    @Test
    void storage() {
        Inventory inventory = new Inventory(new Sizei(5, 5), Inventory.MAX_ITEMS);

        Item sword = new TestItem(ITEM_CRUDE_LONGSWORD);
        assertTrue(inventory.canAdd(new Vec2i(0, 0), sword));

        InventoryEntry storedSword = inventory.add(new Vec2i(0, 0), sword);
        assertTrue(storedSword.isValid());
        assertEquals(ITEM_CRUDE_LONGSWORD, storedSword.get().itemId);
        assertEquals(INVENTORY_ZONE_GRID, storedSword.zone());
        assertEquals(ITEM_SLOT_INVALID, storedSword.slot());
        assertEquals(new Recti(new Vec2i(0, 0), sword.inventorySize()), storedSword.geometry());
        assertEquals(1, inventory.size());
    }

    @Test
    void storageCells() {
        Inventory inventory = new Inventory(new Sizei(9, 9), Inventory.MAX_ITEMS);

        inventory.add(new Vec2i(2, 2), new TestItem(ITEM_FULL_HELM));

        for (int x = 0; x < 9; x++) {
            for (int y = 0; y < 9; y++) {
                Vec2i pos = new Vec2i(x, y);
                assertEquals(!new Recti(new Vec2i(2, 2), new Sizei(2, 2)).contains(pos),
                        inventory.canAdd(pos, new Sizei(1, 1)));
            }
        }
    }

    @Test
    void crazyBigItem() {
        Inventory inventory = new Inventory(new Sizei(2, 2), Inventory.MAX_ITEMS);

        inventory.add(new Vec2i(0, 0), new TestItem(ITEM_FULL_HELM)); // Fills the whole inventory.

        for (int x = 0; x < 2; x++)
            for (int y = 0; y < 2; y++)
                assertFalse(inventory.canAdd(new Vec2i(x, y), new Sizei(1, 1)));
    }

    @Test
    void storageFull() {
        Inventory inventory = new Inventory(new Sizei(1, 1), 1);

        InventoryEntry storedRing = inventory.add(new Vec2i(0, 0), new TestItem(ITEM_BRASS_RING));
        assertEquals(ITEM_BRASS_RING, storedRing.get().itemId);

        assertFalse(inventory.canAdd(new Vec2i(0, 0), new Sizei(1, 1)));
        assertTrue(inventory.findSpace(new Sizei(1, 1)).isEmpty());
        assertEquals(inventory.capacity(), inventory.size());
        assertFalse(inventory.canEquip(ITEM_SLOT_RING1));
        assertFalse(inventory.canStash());
    }

    @Test
    void equipment() {
        Inventory inventory = new Inventory(new Sizei(5, 5), Inventory.MAX_ITEMS);

        assertTrue(inventory.canEquip(ITEM_SLOT_RING1));
        InventoryEntry equippedRing = inventory.equip(ITEM_SLOT_RING1, new TestItem(ITEM_BRASS_RING));
        assertTrue(equippedRing.isValid());
        assertEquals(ITEM_BRASS_RING, equippedRing.get().itemId);
        assertEquals(INVENTORY_ZONE_EQUIPMENT, equippedRing.zone());
        assertEquals(ITEM_SLOT_RING1, equippedRing.slot());
        assertTrue(equippedRing.geometry().isEmpty());
        assertEquals(1, inventory.size());
    }

    @Test
    void stashing() {
        Inventory inventory = new Inventory(new Sizei(5, 5), Inventory.MAX_ITEMS);

        assertTrue(inventory.canStash());
        InventoryEntry buriedRing = inventory.stash(new TestItem(ITEM_BRASS_RING));
        assertTrue(buriedRing.isValid());
        assertEquals(ITEM_BRASS_RING, buriedRing.get().itemId);
        assertEquals(INVENTORY_ZONE_STASH, buriedRing.zone());
        assertEquals(ITEM_SLOT_INVALID, buriedRing.slot());
        assertTrue(buriedRing.geometry().isEmpty());
        assertEquals(1, inventory.size());
    }

    @Test
    void takeItem() {
        Inventory inventory = new Inventory(new Sizei(5, 5), Inventory.MAX_ITEMS);

        InventoryEntry equippedSword = inventory.equip(ITEM_SLOT_MAIN_HAND, new TestItem(ITEM_CRUDE_LONGSWORD));
        Item returnedSword = inventory.take(equippedSword);
        assertEquals(ITEM_CRUDE_LONGSWORD, returnedSword.itemId);
        assertEquals(0, inventory.size());
        assertFalse(inventory.entry(ITEM_SLOT_MAIN_HAND).isValid());
    }

    @Test
    void addOrder() {
        // MM7 adds items to inventory by columns.
        Inventory inventory = new Inventory(new Sizei(5, 5), Inventory.MAX_ITEMS);

        InventoryEntry ring0 = inventory.add(new TestItem(ITEM_BRASS_RING));
        InventoryEntry ring1 = inventory.add(new TestItem(ITEM_ANGELS_RING));
        InventoryEntry dagger = inventory.add(new TestItem(ITEM_DAGGER));
        InventoryEntry sword = inventory.add(new TestItem(ITEM_CRUDE_LONGSWORD));

        assertEquals(new Recti(0, 0, 1, 1), ring0.geometry());
        assertEquals(new Recti(0, 1, 1, 1), ring1.geometry());
        assertEquals(new Recti(0, 2, 1, 3), dagger.geometry());
        assertEquals(new Recti(1, 0, 1, 5), sword.geometry());
    }

    @Test
    void entryInvalidation() {
        Inventory inventory = new Inventory();
        InventoryEntry entry = inventory.add(new Vec2i(0, 0), new TestItem(ITEM_BRASS_RING));

        Item item = inventory.take(entry);
        assertEquals(ITEM_BRASS_RING, item.itemId);

        assertFalse(entry.isValid());
        assertEquals(new Recti(), entry.geometry());
        assertEquals(ITEM_SLOT_INVALID, entry.slot());
        assertEquals(INVENTORY_ZONE_INVALID, entry.zone());
    }

    @Test
    void copyIsIndependent() {
        CharacterInventory inventory = new CharacterInventory();
        Item ring = new TestItem(ITEM_BRASS_RING);
        inventory.add(new Vec2i(0, 0), ring);
        ring.potionPower = 1; // The inventory stores a copy.

        CharacterInventory copy = inventory.copy();
        copy.entry(new Vec2i(0, 0)).get().potionPower = 2;

        assertEquals(0, inventory.entry(new Vec2i(0, 0)).get().potionPower);
    }
}
