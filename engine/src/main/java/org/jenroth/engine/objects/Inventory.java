package org.jenroth.engine.objects;

import java.util.Arrays;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

import static org.jenroth.engine.objects.InventoryZone.*;
import static org.jenroth.engine.objects.ItemSlot.*;

/**
 * Core container that stores items for both chests and characters.
 *
 * {@code Inventory} stores items inside an array, so all items have indices. These indices are exposed through
 * {@link InventoryEntry#index()} and {@link #entry(int)}. In practice there shouldn't be a lot of use cases where
 * direct access to item indices is needed.
 *
 * Items are stored by value. All methods that put an item into the inventory store a copy of it.
 *
 * @see ChestInventory
 * @see CharacterInventory
 */
public class Inventory {
    public static final int MAX_ITEMS = 140;

    private static final class InventoryRecord {
        Item item = new Item();
        InventoryZone zone = INVENTORY_ZONE_INVALID;
        Vec2i position = new Vec2i();
        ItemSlot slot = ITEM_SLOT_INVALID;
    }

    /** Inventory storage area size in cells. */
    private final Sizei gridSize;

    /** Number of items in this inventory. */
    private int size = 0;

    /** Max number of items that can be stuffed into this inventory. */
    private final int capacity;

    /** All items in inventory. {@code ITEM_NULL} means the slot is empty. */
    private final InventoryRecord[] records = new InventoryRecord[MAX_ITEMS];

    /** Backpack grid. 0 means empty cell. Positive number is an index into {@code _records} plus one. Negative number
     * is an index into the main slot in {@code _grid} minus one. */
    private final int[] grid = new int[MAX_ITEMS];

    /** Equipment array. Positive number is an index into {@code _records} plus one. Zero means empty. */
    private final IndexedArray<ItemSlot, Integer> equipment =
            IndexedArray.filled(Segment.of(ITEM_SLOT_FIRST_VALID, ITEM_SLOT_LAST_VALID), () -> 0);

    /**
     * @param gridSize                  Size of inventory's grid, WxH must be less or equal to {@code MAX_ITEMS}.
     * @param capacity                  Inventory capacity, must be less or equal to {@code MAX_ITEMS}.
     */
    public Inventory(Sizei gridSize, int capacity) {
        assert gridSize.w() > 0 && gridSize.h() > 0;
        assert gridSize.w() * gridSize.h() <= MAX_ITEMS;
        assert capacity > 0;
        assert capacity <= MAX_ITEMS;

        this.gridSize = gridSize;
        this.capacity = capacity;
        for (int i = 0; i < MAX_ITEMS; i++)
            records[i] = new InventoryRecord();
    }

    /**
     * Constructs a 1x1 inventory that can hold {@code MAX_ITEMS} items.
     */
    public Inventory() {
        this(new Sizei(1, 1), MAX_ITEMS);
    }

    public Inventory copy() {
        Inventory result = new Inventory(gridSize, capacity);
        copyContentsTo(result);
        return result;
    }

    protected final void copyContentsTo(Inventory other) {
        assert other.gridSize.equals(gridSize) && other.capacity == capacity;

        other.size = size;
        for (int i = 0; i < MAX_ITEMS; i++) {
            InventoryRecord record = other.records[i];
            record.item = records[i].item.copy();
            record.zone = records[i].zone;
            record.position = records[i].position;
            record.slot = records[i].slot;
        }
        System.arraycopy(grid, 0, other.grid, 0, MAX_ITEMS);
        for (ItemSlot slot : equipment.indices())
            other.equipment.set(slot, equipment.get(slot));
    }

    /**
     * @return                          How many items are currently held in this inventory object.
     */
    public int size() {
        return size;
    }

    /**
     * @return                          How many items can this inventory object hold.
     */
    public int capacity() {
        return capacity;
    }

    /**
     * @return                          Size of this inventory's grid, in cells.
     */
    public Sizei gridSize() {
        return gridSize;
    }

    /**
     * @return                          Rect for this inventory's grid, in cells. Mainly useful for checks like
     *                                  {@code inventory.gridRect().contains(pos)}.
     */
    public Recti gridRect() {
        return new Recti(new Vec2i(), gridSize);
    }

    /**
     * @return                          A lazy range of entries for items in this inventory. Returned entries are never
     *                                  invalid.
     */
    public Iterable<InventoryEntry> entries() {
        return indexRange(i -> records[i].item.itemId != ItemId.ITEM_NULL);
    }

    /**
     * @param itemId                    Item id to filter for.
     * @return                          A lazy range of entries for items in this inventory with the given
     *                                  {@code itemId}. Returned entries are never invalid.
     */
    public Iterable<InventoryEntry> entries(ItemId itemId) {
        return indexRange(i -> records[i].item.itemId == itemId);
    }

    /**
     * @return                          A lazy range of entries for all equipped items in this inventory. Returned
     *                                  entries are never invalid.
     */
    public Iterable<InventoryEntry> equipment() {
        return slotRange(slot -> equipment.get(slot) != 0);
    }

    /**
     * @return                          A lazy range of entries for all equipped items in this inventory that are
     *                                  functional (non-broken and not out of charges). Returned entries are never
     *                                  invalid.
     */
    public Iterable<InventoryEntry> functionalEquipment() {
        return slotRange(slot -> equipment.get(slot) != 0 && records[equipment.get(slot) - 1].item.isFunctional());
    }

    /**
     * @param position                  Grid position to look up an item.
     * @return                          Inventory entry at provided grid position, or an invalid entry if
     *                                  {@code position} is out of bounds or if the grid at {@code position} is empty.
     */
    public InventoryEntry entry(Vec2i position) {
        if (!gridRect().contains(position))
            return new InventoryEntry();

        int xy = position.y() * gridSize.w() + position.x();
        int index = grid[xy];
        if (index == 0)
            return new InventoryEntry();

        if (index < 0) {
            xy = -index - 1;
            assert xy >= 0 && xy < position.y() * gridSize.w() + position.x();
            index = grid[xy];
            assert index > 0;
        }

        index--;
        assert records[index].item.itemId != ItemId.ITEM_NULL;
        assert records[index].zone == INVENTORY_ZONE_GRID;
        return entryAt(index);
    }

    /**
     * @param slot                      Equipment slot to look up an item.
     * @return                          Inventory entry for an item equipped in {@code slot}, or an invalid entry if
     *                                  that slot is empty.
     */
    public InventoryEntry entry(ItemSlot slot) {
        int index = equipment.get(slot);
        if (index == 0)
            return new InventoryEntry();

        index--;
        assert records[index].item.itemId != ItemId.ITEM_NULL;
        assert records[index].zone == INVENTORY_ZONE_EQUIPMENT;
        return entryAt(index);
    }

    /**
     * @param slot                      Equipment slot to look up an item.
     * @return                          Inventory entry for an item equipped in {@code slot}, or an invalid entry if
     *                                  that slot is empty or if the item in the slot is non-functional (broken or out
     *                                  of charges).
     */
    public InventoryEntry functionalEntry(ItemSlot slot) {
        InventoryEntry result = entry(slot);
        return result.isValid() && result.get().isFunctional() ? result : new InventoryEntry();
    }

    /**
     * @param index                     Entry index to look up an item.
     * @return                          Inventory entry at {@code index}, or an invalid entry if {@code index} is out
     *                                  of bounds or if there is no item at {@code index}.
     */
    public InventoryEntry entry(int index) {
        if (index < 0 || index >= capacity || records[index].item.itemId == ItemId.ITEM_NULL)
            return new InventoryEntry();
        return entryAt(index);
    }

    public boolean canAdd(Vec2i position, Sizei size) {
        assert size.h() > 0 && size.w() > 0;

        if (!gridRect().contains(new Recti(position, size)))
            return false;

        if (this.size >= capacity)
            return false;

        return isGridFree(position, size);
    }

    public boolean canAdd(Vec2i position, Item item) {
        return canAdd(position, item.inventorySize());
    }

    public boolean canAdd(Sizei size) {
        return findSpace(size).isPresent();
    }

    public boolean canAdd(Item item) {
        return canAdd(item.inventorySize());
    }

    public InventoryEntry add(Vec2i position, Item item) {
        assert item.itemId != ItemId.ITEM_NULL;
        assert canAdd(position, item);

        int index = findFreeIndex();
        assert index != -1; // Can store item => we should have free indices.

        return addAt(position, item, index);
    }

    public InventoryEntry add(Item item) {
        Optional<Vec2i> position = findSpace(item);
        assert position.isPresent();
        return add(position.get(), item);
    }

    public InventoryEntry tryAdd(Vec2i position, Item item) {
        return canAdd(position, item) ? add(position, item) : new InventoryEntry();
    }

    public InventoryEntry tryAdd(Item item) {
        Optional<Vec2i> position = findSpace(item);
        return position.isPresent() ? add(position.get(), item) : new InventoryEntry();
    }

    public boolean canEquip(ItemSlot slot) {
        return size < capacity && equipment.get(slot) == 0;
    }

    public InventoryEntry equip(ItemSlot slot, Item item) {
        assert item.itemId != ItemId.ITEM_NULL;
        assert canEquip(slot);

        int index = findFreeIndex();
        assert index != -1; // Can equip item => we should have free indices.

        return equipAt(slot, item, index);
    }

    public InventoryEntry tryEquip(ItemSlot slot, Item item) {
        return canEquip(slot) ? equip(slot, item) : new InventoryEntry();
    }

    public boolean canStash() {
        return size < capacity;
    }

    public InventoryEntry stash(Item item) {
        assert item.itemId != ItemId.ITEM_NULL;
        assert canStash();

        int index = findFreeIndex();
        assert index != -1;

        return stashAt(item, index);
    }

    public InventoryEntry tryStash(Item item) {
        return canStash() ? stash(item) : new InventoryEntry();
    }

    /**
     * @param entry                     Valid entry of this inventory.
     * @return                          The item removed from the inventory.
     */
    public Item take(InventoryEntry entry) {
        assert entry.isValid();
        assert entry.inventory() == this;

        if (entry.zone() == INVENTORY_ZONE_GRID) {
            Recti geometry = entry.geometry();
            int xy = geometry.y() * gridSize.w() + geometry.x();
            assert xy >= 0 && xy < gridSize.w() * gridSize.h();

            for (int y = 0; y < geometry.h(); y++, xy += gridSize.w() - geometry.w())
                for (int x = 0; x < geometry.w(); x++, xy++)
                    grid[xy] = 0;
        } else if (entry.zone() == INVENTORY_ZONE_EQUIPMENT) {
            equipment.set(entry.slot(), 0);
        }

        Item item = records[entry.index()].item;
        Item result = item.copy();
        item.reset();
        records[entry.index()] = new InventoryRecord();
        size--;

        checkInvariants();
        return result;
    }

    public Optional<Vec2i> findSpace(Sizei size) {
        assert size.w() > 0 && size.h() > 0;

        if (this.size >= capacity)
            return Optional.empty();

        if (gridSize.w() < size.w() || gridSize.h() < size.h())
            return Optional.empty();

        for (int x = 0, xx = gridSize.w() - size.w() + 1; x < xx; x++)
            for (int y = 0, yy = gridSize.h() - size.h() + 1; y < yy; y++)
                if (isGridFree(new Vec2i(x, y), size))
                    return Optional.of(new Vec2i(x, y));

        return Optional.empty();
    }

    public Optional<Vec2i> findSpace(Item item) {
        return findSpace(item.inventorySize());
    }

    public InventoryEntry find(ItemId itemId) {
        for (int i = 0; i < capacity; i++)
            if (records[i].item.itemId == itemId)
                return entryAt(i);
        return new InventoryEntry();
    }

    public void clear() {
        size = 0;
        for (int i = 0; i < MAX_ITEMS; i++) {
            records[i].item.reset();
            records[i] = new InventoryRecord();
        }
        Arrays.fill(grid, 0);
        equipment.fill(0);
        checkInvariants();
    }

    //
    // Raw storage access, for save data serialization.
    //

    public Item recordItem(int index) {
        return records[index].item;
    }

    public ItemSlot recordSlot(int index) {
        return records[index].slot;
    }

    public int gridValue(int xy) {
        return grid[xy];
    }

    public int equipmentValue(ItemSlot slot) {
        return equipment.get(slot);
    }

    public InventoryEntry addAt(Vec2i position, Item item, int index) {
        int cornerXy = position.y() * gridSize.w() + position.x();
        Sizei itemSize = item.inventorySize();
        for (int y = 0, xy = cornerXy; y < itemSize.h(); y++, xy += gridSize.w() - itemSize.w())
            for (int x = 0; x < itemSize.w(); x++, xy++)
                grid[xy] = -cornerXy - 1;
        grid[cornerXy] = index + 1;

        InventoryRecord record = records[index];
        record.item = item.copy();
        record.zone = INVENTORY_ZONE_GRID;
        record.position = position;
        record.slot = ITEM_SLOT_INVALID;
        size++;

        checkInvariants();
        return entryAt(index);
    }

    public InventoryEntry equipAt(ItemSlot slot, Item item, int index) {
        equipment.set(slot, index + 1);

        InventoryRecord record = records[index];
        record.item = item.copy();
        record.zone = INVENTORY_ZONE_EQUIPMENT;
        record.position = new Vec2i();
        record.slot = slot;
        size++;

        checkInvariants();
        return entryAt(index);
    }

    public InventoryEntry stashAt(Item item, int index) {
        InventoryRecord record = records[index];
        record.item = item.copy();
        record.zone = INVENTORY_ZONE_STASH;
        record.position = new Vec2i();
        record.slot = ITEM_SLOT_INVALID;
        size++;

        checkInvariants();
        return entryAt(index);
    }

    InventoryZone recordZone(int index) {
        return records[index].zone;
    }

    Recti recordGeometry(int index) {
        InventoryRecord data = records[index];
        return data.zone == INVENTORY_ZONE_GRID ? new Recti(data.position, data.item.inventorySize()) : new Recti();
    }

    private int findFreeIndex() {
        for (int i = 0; i < capacity; i++)
            if (records[i].item.itemId == ItemId.ITEM_NULL)
                return i;
        return -1;
    }

    private boolean isGridFree(Vec2i position, Sizei size) {
        assert gridRect().contains(new Recti(position, size));
        for (int y = 0, xy = position.y() * gridSize.w() + position.x(); y < size.h(); y++, xy += gridSize.w() - size.w())
            for (int x = 0; x < size.w(); x++, xy++)
                if (grid[xy] != 0)
                    return false;
        return true;
    }

    private void checkInvariants() {
        // Check size.
        int actualSize = 0;
        for (int i = 0; i < MAX_ITEMS; i++)
            if (records[i].item.itemId != ItemId.ITEM_NULL)
                actualSize++;
        assert size == actualSize;

        // Check that we don't touch tail entries.
        for (int i = capacity; i < MAX_ITEMS; i++)
            assert records[i].item.itemId == ItemId.ITEM_NULL;

        // Check that grid looks valid.
        for (int xy = 0; xy < gridSize.w() * gridSize.h(); xy++) {
            if (grid[xy] == 0)
                continue;

            if (grid[xy] > 0) {
                int index = grid[xy] - 1;
                assert records[index].zone == INVENTORY_ZONE_GRID;
                assert records[index].position.equals(new Vec2i(xy % gridSize.w(), xy / gridSize.w()));
                assert records[index].item.itemId != ItemId.ITEM_NULL;
            }

            if (grid[xy] < 0) {
                int mainXy = -grid[xy] - 1;
                assert grid[mainXy] > 0;
            }
        }

        // Check that equipment looks valid.
        for (ItemSlot i : equipment.indices()) {
            if (equipment.get(i) == 0)
                continue;
            int index = equipment.get(i) - 1;
            assert records[index].zone == INVENTORY_ZONE_EQUIPMENT;
            assert records[index].item.itemId != ItemId.ITEM_NULL;
        }

        // Check that ITEM_NULL entries have INVENTORY_ZONE_INVALID. We check tail entries too.
        for (int i = 0; i < MAX_ITEMS; i++)
            if (records[i].item.itemId == ItemId.ITEM_NULL)
                assert records[i].zone == INVENTORY_ZONE_INVALID;
    }

    private InventoryEntry entryAt(int index) {
        return new InventoryEntry(this, index);
    }

    private Iterable<InventoryEntry> indexRange(IntPredicate filter) {
        return () -> new Iterator<>() {
            private int next = 0;

            @Override
            public boolean hasNext() {
                while (next < capacity && !filter.test(next))
                    next++;
                return next < capacity;
            }

            @Override
            public InventoryEntry next() {
                if (!hasNext())
                    throw new NoSuchElementException();
                return entryAt(next++);
            }
        };
    }

    private Iterable<InventoryEntry> slotRange(Predicate<ItemSlot> filter) {
        Segment<ItemSlot> slots = equipment.indices();
        return () -> new Iterator<>() {
            private int next = 0;

            @Override
            public boolean hasNext() {
                while (next < slots.size() && !filter.test(slots.get(next)))
                    next++;
                return next < slots.size();
            }

            @Override
            public InventoryEntry next() {
                if (!hasNext())
                    throw new NoSuchElementException();
                return entryAt(equipment.get(slots.get(next++)) - 1);
            }
        };
    }
}
