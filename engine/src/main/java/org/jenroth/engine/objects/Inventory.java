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
    private final Sizei _gridSize;

    /** Number of items in this inventory. */
    private int _size = 0;

    /** Max number of items that can be stuffed into this inventory. */
    private final int _capacity;

    /** All items in inventory. {@code ITEM_NULL} means the slot is empty. */
    private final InventoryRecord[] _records = new InventoryRecord[MAX_ITEMS];

    /** Backpack grid. 0 means empty cell. Positive number is an index into {@code _records} plus one. Negative number
     * is an index into the main slot in {@code _grid} minus one. */
    private final int[] _grid = new int[MAX_ITEMS];

    /** Equipment array. Positive number is an index into {@code _records} plus one. Zero means empty. */
    private final IndexedArray<ItemSlot, Integer> _equipment =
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

        _gridSize = gridSize;
        _capacity = capacity;
        for (int i = 0; i < MAX_ITEMS; i++)
            _records[i] = new InventoryRecord();
    }

    /**
     * Constructs a 1x1 inventory that can hold {@code MAX_ITEMS} items.
     */
    public Inventory() {
        this(new Sizei(1, 1), MAX_ITEMS);
    }

    public Inventory copy() {
        Inventory result = new Inventory(_gridSize, _capacity);
        copyContentsTo(result);
        return result;
    }

    protected final void copyContentsTo(Inventory other) {
        assert other._gridSize.equals(_gridSize) && other._capacity == _capacity;

        other._size = _size;
        for (int i = 0; i < MAX_ITEMS; i++) {
            InventoryRecord record = other._records[i];
            record.item = _records[i].item.copy();
            record.zone = _records[i].zone;
            record.position = _records[i].position;
            record.slot = _records[i].slot;
        }
        System.arraycopy(_grid, 0, other._grid, 0, MAX_ITEMS);
        for (ItemSlot slot : _equipment.indices())
            other._equipment.set(slot, _equipment.get(slot));
    }

    /**
     * @return                          How many items are currently held in this inventory object.
     */
    public int size() {
        return _size;
    }

    /**
     * @return                          How many items can this inventory object hold.
     */
    public int capacity() {
        return _capacity;
    }

    /**
     * @return                          Size of this inventory's grid, in cells.
     */
    public Sizei gridSize() {
        return _gridSize;
    }

    /**
     * @return                          Rect for this inventory's grid, in cells. Mainly useful for checks like
     *                                  {@code inventory.gridRect().contains(pos)}.
     */
    public Recti gridRect() {
        return new Recti(new Vec2i(), _gridSize);
    }

    /**
     * @return                          A lazy range of entries for items in this inventory. Returned entries are never
     *                                  invalid.
     */
    public Iterable<InventoryEntry> entries() {
        return indexRange(i -> _records[i].item.itemId != ItemId.ITEM_NULL);
    }

    /**
     * @param itemId                    Item id to filter for.
     * @return                          A lazy range of entries for items in this inventory with the given
     *                                  {@code itemId}. Returned entries are never invalid.
     */
    public Iterable<InventoryEntry> entries(ItemId itemId) {
        return indexRange(i -> _records[i].item.itemId == itemId);
    }

    /**
     * @return                          A lazy range of entries for all equipped items in this inventory. Returned
     *                                  entries are never invalid.
     */
    public Iterable<InventoryEntry> equipment() {
        return slotRange(slot -> _equipment.get(slot) != 0);
    }

    /**
     * @return                          A lazy range of entries for all equipped items in this inventory that are
     *                                  functional (non-broken and not out of charges). Returned entries are never
     *                                  invalid.
     */
    public Iterable<InventoryEntry> functionalEquipment() {
        return slotRange(slot -> _equipment.get(slot) != 0 && _records[_equipment.get(slot) - 1].item.isFunctional());
    }

    /**
     * @param position                  Grid position to look up an item.
     * @return                          Inventory entry at provided grid position, or an invalid entry if
     *                                  {@code position} is out of bounds or if the grid at {@code position} is empty.
     */
    public InventoryEntry entry(Vec2i position) {
        if (!gridRect().contains(position))
            return new InventoryEntry();

        int xy = position.y() * _gridSize.w() + position.x();
        int index = _grid[xy];
        if (index == 0)
            return new InventoryEntry();

        if (index < 0) {
            xy = -index - 1;
            assert xy >= 0 && xy < position.y() * _gridSize.w() + position.x();
            index = _grid[xy];
            assert index > 0;
        }

        index--;
        assert _records[index].item.itemId != ItemId.ITEM_NULL;
        assert _records[index].zone == INVENTORY_ZONE_GRID;
        return entryAt(index);
    }

    /**
     * @param slot                      Equipment slot to look up an item.
     * @return                          Inventory entry for an item equipped in {@code slot}, or an invalid entry if
     *                                  that slot is empty.
     */
    public InventoryEntry entry(ItemSlot slot) {
        int index = _equipment.get(slot);
        if (index == 0)
            return new InventoryEntry();

        index--;
        assert _records[index].item.itemId != ItemId.ITEM_NULL;
        assert _records[index].zone == INVENTORY_ZONE_EQUIPMENT;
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
        if (index < 0 || index >= _capacity || _records[index].item.itemId == ItemId.ITEM_NULL)
            return new InventoryEntry();
        return entryAt(index);
    }

    public boolean canAdd(Vec2i position, Sizei size) {
        assert size.h() > 0 && size.w() > 0;

        if (!gridRect().contains(new Recti(position, size)))
            return false;

        if (_size >= _capacity)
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
        return _size < _capacity && _equipment.get(slot) == 0;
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
        return _size < _capacity;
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
            int xy = geometry.y() * _gridSize.w() + geometry.x();
            assert xy >= 0 && xy < _gridSize.w() * _gridSize.h();

            for (int y = 0; y < geometry.h(); y++, xy += _gridSize.w() - geometry.w())
                for (int x = 0; x < geometry.w(); x++, xy++)
                    _grid[xy] = 0;
        } else if (entry.zone() == INVENTORY_ZONE_EQUIPMENT) {
            _equipment.set(entry.slot(), 0);
        }

        Item item = _records[entry.index()].item;
        Item result = item.copy();
        item.Reset();
        _records[entry.index()] = new InventoryRecord();
        _size--;

        checkInvariants();
        return result;
    }

    public Optional<Vec2i> findSpace(Sizei size) {
        assert size.w() > 0 && size.h() > 0;

        if (_size >= _capacity)
            return Optional.empty();

        if (_gridSize.w() < size.w() || _gridSize.h() < size.h())
            return Optional.empty();

        for (int x = 0, xx = _gridSize.w() - size.w() + 1; x < xx; x++)
            for (int y = 0, yy = _gridSize.h() - size.h() + 1; y < yy; y++)
                if (isGridFree(new Vec2i(x, y), size))
                    return Optional.of(new Vec2i(x, y));

        return Optional.empty();
    }

    public Optional<Vec2i> findSpace(Item item) {
        return findSpace(item.inventorySize());
    }

    public InventoryEntry find(ItemId itemId) {
        for (int i = 0; i < _capacity; i++)
            if (_records[i].item.itemId == itemId)
                return entryAt(i);
        return new InventoryEntry();
    }

    public void clear() {
        _size = 0;
        for (int i = 0; i < MAX_ITEMS; i++) {
            _records[i].item.Reset();
            _records[i] = new InventoryRecord();
        }
        Arrays.fill(_grid, 0);
        _equipment.fill(0);
        checkInvariants();
    }

    //
    // Raw storage access, for save data serialization.
    //

    public Item recordItem(int index) {
        return _records[index].item;
    }

    public ItemSlot recordSlot(int index) {
        return _records[index].slot;
    }

    public int gridValue(int xy) {
        return _grid[xy];
    }

    public int equipmentValue(ItemSlot slot) {
        return _equipment.get(slot);
    }

    public InventoryEntry addAt(Vec2i position, Item item, int index) {
        int cornerXy = position.y() * _gridSize.w() + position.x();
        Sizei itemSize = item.inventorySize();
        for (int y = 0, xy = cornerXy; y < itemSize.h(); y++, xy += _gridSize.w() - itemSize.w())
            for (int x = 0; x < itemSize.w(); x++, xy++)
                _grid[xy] = -cornerXy - 1;
        _grid[cornerXy] = index + 1;

        InventoryRecord record = _records[index];
        record.item = item.copy();
        record.zone = INVENTORY_ZONE_GRID;
        record.position = position;
        record.slot = ITEM_SLOT_INVALID;
        _size++;

        checkInvariants();
        return entryAt(index);
    }

    public InventoryEntry equipAt(ItemSlot slot, Item item, int index) {
        _equipment.set(slot, index + 1);

        InventoryRecord record = _records[index];
        record.item = item.copy();
        record.zone = INVENTORY_ZONE_EQUIPMENT;
        record.position = new Vec2i();
        record.slot = slot;
        _size++;

        checkInvariants();
        return entryAt(index);
    }

    public InventoryEntry stashAt(Item item, int index) {
        InventoryRecord record = _records[index];
        record.item = item.copy();
        record.zone = INVENTORY_ZONE_STASH;
        record.position = new Vec2i();
        record.slot = ITEM_SLOT_INVALID;
        _size++;

        checkInvariants();
        return entryAt(index);
    }

    InventoryZone recordZone(int index) {
        return _records[index].zone;
    }

    Recti recordGeometry(int index) {
        InventoryRecord data = _records[index];
        return data.zone == INVENTORY_ZONE_GRID ? new Recti(data.position, data.item.inventorySize()) : new Recti();
    }

    private int findFreeIndex() {
        for (int i = 0; i < _capacity; i++)
            if (_records[i].item.itemId == ItemId.ITEM_NULL)
                return i;
        return -1;
    }

    private boolean isGridFree(Vec2i position, Sizei size) {
        assert gridRect().contains(new Recti(position, size));
        for (int y = 0, xy = position.y() * _gridSize.w() + position.x(); y < size.h(); y++, xy += _gridSize.w() - size.w())
            for (int x = 0; x < size.w(); x++, xy++)
                if (_grid[xy] != 0)
                    return false;
        return true;
    }

    private void checkInvariants() {
        // Check size.
        int actualSize = 0;
        for (int i = 0; i < MAX_ITEMS; i++)
            if (_records[i].item.itemId != ItemId.ITEM_NULL)
                actualSize++;
        assert _size == actualSize;

        // Check that we don't touch tail entries.
        for (int i = _capacity; i < MAX_ITEMS; i++)
            assert _records[i].item.itemId == ItemId.ITEM_NULL;

        // Check that grid looks valid.
        for (int xy = 0; xy < _gridSize.w() * _gridSize.h(); xy++) {
            if (_grid[xy] == 0)
                continue;

            if (_grid[xy] > 0) {
                int index = _grid[xy] - 1;
                assert _records[index].zone == INVENTORY_ZONE_GRID;
                assert _records[index].position.equals(new Vec2i(xy % _gridSize.w(), xy / _gridSize.w()));
                assert _records[index].item.itemId != ItemId.ITEM_NULL;
            }

            if (_grid[xy] < 0) {
                int mainXy = -_grid[xy] - 1;
                assert _grid[mainXy] > 0;
            }
        }

        // Check that equipment looks valid.
        for (ItemSlot i : _equipment.indices()) {
            if (_equipment.get(i) == 0)
                continue;
            int index = _equipment.get(i) - 1;
            assert _records[index].zone == INVENTORY_ZONE_EQUIPMENT;
            assert _records[index].item.itemId != ItemId.ITEM_NULL;
        }

        // Check that ITEM_NULL entries have INVENTORY_ZONE_INVALID. We check tail entries too.
        for (int i = 0; i < MAX_ITEMS; i++)
            if (_records[i].item.itemId == ItemId.ITEM_NULL)
                assert _records[i].zone == INVENTORY_ZONE_INVALID;
    }

    private InventoryEntry entryAt(int index) {
        return new InventoryEntry(this, index);
    }

    private Iterable<InventoryEntry> indexRange(IntPredicate filter) {
        return () -> new Iterator<>() {
            private int _next = 0;

            @Override
            public boolean hasNext() {
                while (_next < _capacity && !filter.test(_next))
                    _next++;
                return _next < _capacity;
            }

            @Override
            public InventoryEntry next() {
                if (!hasNext())
                    throw new NoSuchElementException();
                return entryAt(_next++);
            }
        };
    }

    private Iterable<InventoryEntry> slotRange(Predicate<ItemSlot> filter) {
        Segment<ItemSlot> slots = _equipment.indices();
        return () -> new Iterator<>() {
            private int _next = 0;

            @Override
            public boolean hasNext() {
                while (_next < slots.size() && !filter.test(slots.get(_next)))
                    _next++;
                return _next < slots.size();
            }

            @Override
            public InventoryEntry next() {
                if (!hasNext())
                    throw new NoSuchElementException();
                return entryAt(_equipment.get(slots.get(_next++)) - 1);
            }
        };
    }
}
