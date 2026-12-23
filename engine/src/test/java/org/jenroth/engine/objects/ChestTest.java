package org.jenroth.engine.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.objects.ItemId.ITEM_CRUDE_LONGSWORD;
import static org.jenroth.engine.objects.ItemId.ITEM_PLATE_ARMOR;
import static org.jenroth.engine.tables.ItemTable.pItemTable;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.Engine;
import org.jenroth.engine.MapId;
import org.jenroth.engine.MapTreasureLevel;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.engine.tables.ChestTable;
import org.jenroth.engine.tables.ItemTable;
import org.jenroth.engine.tables.MapTable;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.random.SequentialRandomEngine;
import org.jenroth.utility.Flags;

class ChestTest {
    @BeforeEach
    void setUp() {
        Engine.engine = new Engine(new GameConfig());
        ItemTable.pItemTable = new ItemTable();
        pItemTable.items.get(ITEM_CRUDE_LONGSWORD).type = ItemType.ITEM_TYPE_SINGLE_HANDED;
        pItemTable.itemSizes.set(ITEM_CRUDE_LONGSWORD, new Sizei(1, 2));
        pItemTable.itemSizes.set(ITEM_PLATE_ARMOR, new Sizei(10, 1));
        ChestTable.initializeChests();
        EngineRandom.grng = new SequentialRandomEngine();
        for (int i = 0; i < 20; i++) {
            Chest chest = new Chest();
            chest.inventory = new ChestInventory(ChestTable.chestTable[chest.chestTypeId].size);
            Chest.vChests.add(chest);
        }
    }

    @AfterEach
    void tearDown() {
        Chest.vChests.clear();
        MapTable.pMapTable = null;
        ItemTable.pItemTable = null;
        EngineRandom.grng = null;
        Engine.engine = null;
    }

    private static List<InventoryEntry> entries(Chest chest) {
        List<InventoryEntry> result = new ArrayList<>();
        for (InventoryEntry entry : chest.inventory.entries())
            result.add(entry);
        return result;
    }

    @Test
    void placeItemsMovesStashedItemsIntoTheGrid() {
        Chest chest = Chest.vChests.get(0);
        chest.flags = Flags.of(ChestFlag.CHEST_OPENED);
        chest.inventory.stash(new Item(ITEM_PLATE_ARMOR));
        chest.inventory.stash(new Item(ITEM_CRUDE_LONGSWORD));
        chest.inventory.stash(new Item(ITEM_CRUDE_LONGSWORD));

        Chest.placeItems(0);

        List<InventoryEntry> entries = entries(chest);
        assertEquals(3, entries.size());
        assertTrue(chest.initialized());

        int stashed = 0;
        List<Vec2i> positions = new ArrayList<>();
        for (InventoryEntry entry : entries) {
            if (entry.zone() == InventoryZone.INVENTORY_ZONE_STASH) {
                assertEquals(ITEM_PLATE_ARMOR, entry.get().itemId);
                assertFalse(entry.get().flags.has(ItemFlag.ITEM_IDENTIFIED));
                stashed++;
            } else {
                assertTrue(entry.get().flags.has(ItemFlag.ITEM_IDENTIFIED));
                positions.add(entry.geometry().topLeft());
            }
        }
        assertEquals(1, stashed);
        assertEquals(List.of(new Vec2i(0, 0), new Vec2i(1, 0)), positions);
    }

    @Test
    void toggleFlagIgnoresChestsOutOfRange() {
        Chest.toggleFlag(19, ChestFlag.CHEST_TRAPPED, true);
        assertTrue(Chest.vChests.get(19).trapped());

        Chest.toggleFlag(19, ChestFlag.CHEST_TRAPPED, false);
        assertFalse(Chest.vChests.get(19).trapped());

        Chest.toggleFlag(20, ChestFlag.CHEST_TRAPPED, true);
        Chest.toggleFlag(-1, ChestFlag.CHEST_TRAPPED, true);
        for (Chest chest : Chest.vChests)
            assertFalse(chest.trapped());
    }

    @Test
    void randomItemsAreReplacedOnGeneration() {
        MapTable.pMapTable = new MapTable();
        MapTable.pMapTable.pInfos.get(MapId.MAP_FIRST).mapTreasureLevel = MapTreasureLevel.MAP_TREASURE_LEVEL_1;
        Engine.engine._currentLoadedMapId = MapId.MAP_FIRST;
        Chest chest = Chest.vChests.get(0);
        chest.inventory.stash(new Item(ItemId.of(-1)));
        EngineRandom.grng.seed(29); // Rolls two gold piles.

        Chest.generateItemsInChest();

        List<InventoryEntry> entries = entries(chest);
        assertEquals(2, entries.size());
        assertEquals(ItemId.ITEM_GOLD_SMALL, entries.get(0).get().itemId);
        assertEquals(83, entries.get(0).get().goldAmount);
        assertEquals(ItemId.ITEM_GOLD_SMALL, entries.get(1).get().itemId);
        assertEquals(85, entries.get(1).get().goldAmount);
    }
}
