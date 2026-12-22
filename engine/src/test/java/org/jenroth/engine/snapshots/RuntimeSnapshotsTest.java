package org.jenroth.engine.snapshots;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_ANIMATED;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_EVENT_IS_HINT;
import static org.jenroth.engine.objects.Attribute.ATTRIBUTE_LAST_ENCHANTABLE;
import static org.jenroth.engine.objects.ItemEnumFunctions.isPotion;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import org.jenroth.application.GameConfig;
import org.jenroth.engine.Engine;
import org.jenroth.engine.PersistentVariables;
import org.jenroth.engine.SaveGame;
import org.jenroth.engine.data.ObjectData;
import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.BLVMapOutline;
import org.jenroth.engine.graphics.BSPModel;
import org.jenroth.engine.graphics.IndoorLocation;
import org.jenroth.engine.graphics.OutdoorLocation;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.MonsterEnumFunctions;
import org.jenroth.engine.objects.MonsterId;
import org.jenroth.engine.objects.MonsterStats;
import org.jenroth.engine.objects.SpriteAttribute;
import org.jenroth.engine.objects.SpriteId;
import org.jenroth.engine.tables.ChestTable;
import org.jenroth.engine.tables.ItemTable;
import org.jenroth.engine.tables.ObjectTable;
import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BlobSerialization;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.image.Pcx;
import org.jenroth.library.lodformats.LodFormats;
import org.jenroth.library.snapshots.CommonSnapshots;
import org.jenroth.utility.Flags;
import org.jenroth.utility.memory.Blob;

/**
 * Loads the savegames of the repository into the runtime structures and writes them back.
 */
class RuntimeSnapshotsTest {
    private static final int CHARACTER_GRID_WIDTH = 14;

    private static ItemTable savedItemTable;
    private static ObjectTable savedObjectTable;
    private static MonsterStats savedMonsterStats;
    private static Engine savedEngine;

    @BeforeAll
    static void createTables() {
        savedItemTable = ItemTable.pItemTable;
        savedObjectTable = ObjectTable.pObjectTable;
        savedMonsterStats = MonsterStats.pMonsterStats;
        ItemTable.pItemTable = new ItemTable();
        ObjectTable.pObjectTable = new ObjectTable();
        MonsterStats.pMonsterStats = new MonsterStats();
        ChestTable.initializeChests();
        savedEngine = Engine.engine;
        Engine.engine = new Engine(new GameConfig());
    }

    @AfterAll
    static void restoreTables() {
        Engine.engine = savedEngine;
        ItemTable.pItemTable = savedItemTable;
        ObjectTable.pObjectTable = savedObjectTable;
        MonsterStats.pMonsterStats = savedMonsterStats;
    }

    @Test
    void repositoryMapDeltasSurviveTheRuntimeStructures() throws IOException {
        int indoor = 0;
        int outdoor = 0;
        for (Path path : CompositeSnapshotsTest.savegames()) {
            for (Map.Entry<String, Blob> entry : SaveGame_MM7.deserialize(Blob.fromFile(path.toString()))
                    .mapDeltas.entrySet()) {
                Blob delta = LodFormats.decodeMaybeCompressed(entry.getValue());
                LocationHeader_MM7 header = LocationHeader_MM7.read(BinaryReader.of(delta));
                if (header.totalFacesCount == 0 || header.decorationCount == 0)
                    continue;

                String message = path + " " + entry.getKey();
                pLevelDecorations.clear();
                for (int i = 0; i < header.decorationCount; i++)
                    pLevelDecorations.add(new LevelDecoration());

                if (entry.getKey().endsWith(".dlv")) {
                    IndoorLocation_MM7 context = CompositeSnapshotsTest.indoorContext(header, delta);
                    checkIndoorDelta(BlobSerialization.deserialize(delta, r -> IndoorDelta_MM7.read(r, context)),
                            message);
                    indoor++;
                } else {
                    OutdoorLocation_MM7 context = CompositeSnapshotsTest.outdoorContext(header);
                    checkOutdoorDelta(BlobSerialization.deserialize(delta, r -> OutdoorDelta_MM7.read(r, context)),
                            message);
                    outdoor++;
                }
            }
        }
        assertTrue(indoor > 100 && outdoor > 100, indoor + " indoor, " + outdoor + " outdoor");
    }

    private static void checkIndoorDelta(IndoorDelta_MM7 original, String message) {
        fillTables(original.actors, original.spriteObjects, original.chests);

        IndoorLocation location = new IndoorLocation();
        for (int i = 0; i < original.faceAttributes.length; i++)
            location.faces.add(new BLVFace());
        for (int i = 0; i < 64; i++)
            location.mapOutlines.add(new BLVMapOutline());
        location.vertices = new ArrayList<>(java.util.Collections.nCopies(32768, new Vec3f()));

        PersistentVariables variables = new PersistentVariables();
        for (Actor_MM7 actor : original.actors) {
            // issue_403.mm7 has monsters with a spell mastery but no level, which C++ asserts on too.
            if ((actor.monsterInfo.spell1SkillMastery & 0x3F) == 0)
                actor.monsterInfo.spell1SkillMastery = 0;
        }
        CompositeSnapshots.reconstruct(original, location, variables);
        IndoorDelta_MM7 written = new IndoorDelta_MM7();
        nameActors(original.actors);
        CompositeSnapshots.snapshot(location, written, variables);
        restoreNames(original.actors, written.actors);

        // Snapshotting writes zeros into the parts of a delta that the engine doesn't keep.
        normalize(original.header);
        normalize(original.faceAttributes);
        normalize(original.actors);
        normalizeFreedSprites(original.spriteObjects, written.spriteObjects);
        normalizeSprites(original.spriteObjects);
        normalizeChests(original.chests);
        original.weather = new MapWeather_MM7();
        normalizeDoors(original.doors);
        for (IndoorDelta_MM7 delta : List.of(original, written))
            clearDoorTextureDeltas(delta);

        assertSame(original.header, written.header, message + " header");
        assertArrayEquals(original.visibleOutlines, written.visibleOutlines, message);
        assertArrayEquals(original.faceAttributes, written.faceAttributes, message + " face attributes");
        assertArrayEquals(original.decorationFlags, written.decorationFlags, message + " decoration flags");
        assertSameElements(original.actors, written.actors, message + " actor");
        assertSameElements(original.spriteObjects, written.spriteObjects, message + " sprite object");
        assertSameElements(original.chests, written.chests, message + " chest");
        assertSameElements(original.doors, written.doors, message + " door");
        assertArrayEquals(original.doorsData, written.doorsData, message + " door data");
        assertSame(original.eventVariables, written.eventVariables, message + " variables");
        assertEquals(original.lastVisitTime, written.lastVisitTime, message);
        assertSame(original.weather, written.weather, message + " weather");
    }

    private static void checkOutdoorDelta(OutdoorDelta_MM7 original, String message) {
        fillTables(original.actors, original.spriteObjects, original.chests);

        OutdoorLocation location = new OutdoorLocation();
        for (int i = 0; i < original.faceAttributes.length; i++)
            location.faces.add(new BLVFace());
        for (int i = 0; i < original.header.bmodelCount; i++)
            location.pBModels.add(new BSPModel());

        PersistentVariables variables = new PersistentVariables();
        CompositeSnapshots.reconstruct(original, location, variables);
        OutdoorDelta_MM7 written = new OutdoorDelta_MM7();
        nameActors(original.actors);
        CompositeSnapshots.snapshot(location, written, variables);
        restoreNames(original.actors, written.actors);

        normalize(original.header);
        normalize(original.faceAttributes);
        normalize(original.actors);
        normalizeSprites(original.spriteObjects);
        normalizeChests(original.chests);
        Arrays.fill(original.weather.field_2F4, (byte) 0);

        assertSame(original.header, written.header, message + " header");
        assertArrayEquals(original.fullyRevealedCells, written.fullyRevealedCells, message);
        assertArrayEquals(original.partiallyRevealedCells, written.partiallyRevealedCells, message);
        assertArrayEquals(original.faceAttributes, written.faceAttributes, message + " face attributes");
        assertArrayEquals(original.decorationFlags, written.decorationFlags, message + " decoration flags");
        assertSameElements(original.actors, written.actors, message + " actor");
        assertSameElements(original.spriteObjects, written.spriteObjects, message + " sprite object");
        assertSameElements(original.chests, written.chests, message + " chest");
        assertSame(original.eventVariables, written.eventVariables, message + " variables");
        assertEquals(original.lastVisitTime, written.lastVisitTime, message);
        assertSame(original.weather, written.weather, message + " weather");
    }

    @Test
    void repositorySavegamesSurviveTheRuntimeStructures() throws IOException {
        for (Path path : CompositeSnapshotsTest.savegames()) {
            SaveGame_MM7 original = SaveGame_MM7.deserialize(Blob.fromFile(path.toString()));
            for (Character_MM7 character : original.party.characters)
                fillItemSizes(character.inventoryMatrix, CHARACTER_GRID_WIDTH, character.inventoryItems);

            // Beacon images become textures, and there's no renderer here.
            for (Character_MM7 character : original.party.characters)
                Arrays.setAll(character.installedBeacons, i -> new LloydBeacon_MM7());
            original.lloydImages.clear();

            SaveGame save = new SaveGame();
            CompositeSnapshots.reconstruct(original, save);
            SaveGame_MM7 written = new SaveGame_MM7();
            CompositeSnapshots.snapshot(save, written);

            for (Character_MM7 character : original.party.characters)
                normalize(character);
            normalizeBuffs(original.party.partyBuffs);
            // Vanilla leaves bytes of longer names behind the terminator.
            CommonSnapshots.snapshot(CommonSnapshots.reconstruct(original.header.name), original.header.name);
            CommonSnapshots.snapshot(CommonSnapshots.reconstruct(original.header.locationName),
                    original.header.locationName);
            // Unused fields are written as zeros.
            Party_MM7 party = original.party;
            party.field_6E0 = party.field_6E4 = party.field_6EC = party.field_880 = party.inTheShopFlag0 = 0;
            party.field_72C = party.field_730 = party.field_740 = party.field_74C = 0;
            party.field_70B = 0;
            party.field_28 = 0;
            Arrays.fill(party.field_7d7, (byte) 0);
            Arrays.fill(party.field_818, (byte) 0);
            Arrays.fill(party.field_1605C, (byte) 0);
            Arrays.fill(party.randomNumbersUnused, (byte) 0);
            Arrays.fill(party.torchLightColorRgbUnused, 0);
            party.walkSoundTimerUnused = 0;
            // HOUSE_INVALID has no stock.
            Arrays.setAll(party.standartItemsInShop0, i -> new Item_MM7());
            Arrays.setAll(party.specialItemsInShop0, i -> new Item_MM7());
            normalizeItems(new Item_MM7[] {party.pickedItem});
            normalizeItems(party.standartItemsInShops);
            normalizeItems(party.specialItemsInShops);
            normalizeItems(party.spellBooksInGuilds);

            assertSame(original.header, written.header, path + " header");
            // The party keeps no floor face, and zero is stored for it.
            original.party.floorFaceIdUnused = 0;
            for (int i = 0; i < 4; i++)
                assertSame(original.party.characters[i], written.party.characters[i], path + " character " + i);
            assertSame(original.party, written.party, path + " party");
            // Where a pause or a turn-based fight has started isn't stored.
            original.eventTimer.pauseTime = 0;
            original.eventTimer.turnBasedTime = 0;
            assertSame(original.eventTimer, written.eventTimer, path + " clock");
            // Overlays are always redrawn.
            original.overlays.redraw = 1;
            original.overlays.field_3E8 = 0;
            for (ActiveOverlay_MM7 overlay : original.overlays.overlays)
                overlay.field_0 = 0;
            assertSame(original.overlays, written.overlays, path + " overlays");
            for (int i = 0; i < original.npcData.length; i++)
                assertSame(original.npcData[i], written.npcData[i], path + " npc " + i);
            assertArrayEquals(original.npcGroups, written.npcGroups, path.toString());
            assertEquals(List.copyOf(original.mapDeltas.keySet()), List.copyOf(written.mapDeltas.keySet()));
            assertArrayEquals(original.thumbnail.toByteArray(), written.thumbnail.toByteArray(), path.toString());
        }
    }

    @Test
    void beaconImagesAreStoredAsPcx() throws IOException {
        int images = 0;
        for (Path path : CompositeSnapshotsTest.savegames()) {
            for (Blob image : SaveGame_MM7.deserialize(Blob.fromFile(path.toString())).lloydImages.values()) {
                assertEquals(Pcx.decode(image).size(), Pcx.decode(Pcx.encode(Pcx.decode(image))).size());
                images++;
            }
        }
        assertTrue(images > 0);
    }

    //
    // Game data stand-ins, filled from what a savegame says about it.
    //

    private static void fillTables(List<Actor_MM7> actors, List<SpriteObject_MM7> sprites, List<Chest_MM7> chests) {
        List<ObjectData> objects = new ArrayList<>();
        for (int i = 0; i < 1000; i++)
            objects.add(new ObjectData());
        for (SpriteObject_MM7 sprite : sprites) {
            if (sprite.containing_item.itemId == ItemId.ITEM_NULL.value()
                    || Flags.<SpriteAttribute>fromValue(sprite.uAttributes).has(SpriteAttribute.SPRITE_MISSILE))
                continue;
            ItemTable.pItemTable.items.get(ItemId.of(sprite.containing_item.itemId)).spriteId =
                    SpriteId.of(sprite.spriteId);
            objects.get(sprite.objectDescId).uObjectID = SpriteId.of(sprite.spriteId);
        }
        ObjectTable.pObjectTable.pObjects = objects;

        for (Chest_MM7 chest : chests) {
            int width = ChestTable.chestTable[chest.chestTypeId].size.w();
            fillItemSizes(toInts(chest.inventoryMatrix), width, chest.items);
        }
    }

    // Item sizes come from the game data, the inventory grids of the savegames tell them too.
    private static void fillItemSizes(int[] matrix, int width, Item_MM7[] items) {
        for (int corner = 0; corner < matrix.length; corner++) {
            int value = matrix[corner];
            if (value <= 0 || value > items.length || items[value - 1].itemId == ItemId.ITEM_NULL.value())
                continue;

            int w = 1;
            while (corner % width + w < width && corner + w < matrix.length && matrix[corner + w] == -corner - 1)
                w++;
            int h = 1;
            while (corner + h * width < matrix.length && matrix[corner + h * width] == -corner - 1)
                h++;
            ItemTable.pItemTable.itemSizes.set(ItemId.of(items[value - 1].itemId), new Sizei(w, h));
        }
    }

    // Actor names come from the monster and npc tables, so here they are passed through the unique name table.
    private static void nameActors(List<Actor_MM7> original) {
        String[] names = new String[original.size() + 1];
        for (int i = 0; i < original.size(); i++) {
            names[i + 1] = CommonSnapshots.reconstruct(original.get(i).name);
            Actor.pActors.get(i).uniqueNameIndex = i + 1;
        }
        MonsterStats.pMonsterStats.uniqueNames = names;
    }

    private static void restoreNames(List<Actor_MM7> original, List<Actor_MM7> written) {
        assertEquals(original.size(), written.size());
        for (int i = 0; i < original.size(); i++)
            written.get(i).uniqueNameIndex = original.get(i).uniqueNameIndex;
    }

    private static void normalize(LocationHeader_MM7 header) {
        LocationHeader_MM7 zero = new LocationHeader_MM7();
        header.field_1C = zero.field_1C;
        header.field_20 = zero.field_20;
        header.field_24 = zero.field_24;
    }

    private static void normalize(List<Actor_MM7> actors) {
        for (Actor_MM7 actor : actors) {
            // Vanilla leaves bytes of longer names behind the terminator, and pointers of its own.
            CommonSnapshots.snapshot(CommonSnapshots.reconstruct(actor.name), actor.name);
            actor.monsterInfo.name = new Pointer_MM7();
            actor.monsterInfo.internalName = new Pointer_MM7();
            actor.actorBuffZeroUnused = new SpellBuff_MM7();
            normalizeBuffs(actor.buffs);
            normalizeItems(actor.items);
            // Zero stands for the group of the monster's own type.
            if (actor.hostilityGroup == 0)
                actor.hostilityGroup = MonsterEnumFunctions.monsterTypeForMonsterId(
                        MonsterId.of(actor.monsterInfo.id)).value();
        }
    }

    private static void normalizeSprites(List<SpriteObject_MM7> sprites) {
        for (SpriteObject_MM7 sprite : sprites) {
            // Only the low 16 bits of a packed pid are kept.
            sprite.spell_caster_pid &= 0xFFFF;
            sprite.spell_target_pid &= 0xFFFF;
            sprite._pad = 0;
            sprite.preloadedSoundSlotUnused = 0;
            normalize(sprite.containing_item);
            // Items lying on the ground aren't equipped by anyone.
            sprite.containing_item.equippedSlot = 0;
        }
    }

    // Sprite object slots that are freed memory are loaded as free slots.
    private static void normalizeFreedSprites(List<SpriteObject_MM7> original, List<SpriteObject_MM7> written) {
        for (int i = 0; i < original.size(); i++) {
            if (original.get(i).containing_item.itemId == 0xDDDDDDDD) {
                assertEquals(0, written.get(i).objectDescId);
                original.set(i, written.get(i));
            }
        }
    }

    // Vanilla leaves pointers of its own in the doors.
    private static void normalizeDoors(List<BLVDoor_MM7> doors) {
        for (BLVDoor_MM7 door : doors) {
            door.vertexIds = new Pointer_MM7();
            door.faceIds = new Pointer_MM7();
            door.sectorIds = new Pointer_MM7();
            door.deltaUs = new Pointer_MM7();
            door.deltaVs = new Pointer_MM7();
            door.xOffsets = new Pointer_MM7();
            door.yOffsets = new Pointer_MM7();
            door.zOffsets = new Pointer_MM7();
            door._pad = 0;
        }
    }

    // Items that neither the backpack nor the equipment refer to are dropped on load.
    private static void normalize(Character_MM7 character) {
        // Talk animations don't survive a save.
        character.talkAnimTime = 0;
        character.talkFrameSet = 0;
        Arrays.setAll(character.unusedItems, i -> new Item_MM7());
        // Unnamed fields are written as zeros.
        character._pad = 0;
        Arrays.fill(character._pad2, (byte) 0);
        Arrays.fill(character.field_1988, 0);
        character.field_192C = character.field_1930 = 0;
        character.field_1936 = character.field_1937 = character.field_1B3B = 0;
        character.field_1A4C = character.field_1A4D = 0;
        character.field_1A91 = character.field_1A93 = character.field_1A95 = character.field_1A97 = 0;
        normalizeBuffs(character.playerBuffs);
        dropBrokenReferences(character.inventoryMatrix, CHARACTER_GRID_WIDTH, character.inventoryItems);

        boolean[] visible = new boolean[character.inventoryItems.length];
        for (int[] references : List.of(character.inventoryMatrix, character.equipment))
            for (int reference : references)
                if (reference > 0 && reference <= visible.length)
                    visible[reference - 1] = true;
        for (int i = 0; i < visible.length; i++) {
            Item_MM7 item = character.inventoryItems[i];
            if (!visible[i] || item.itemId == ItemId.ITEM_NULL.value()) {
                character.inventoryItems[i] = new Item_MM7();
                continue;
            }
            // The equipped slot is written from the equipment.
            normalize(item);
            item.equippedSlot = 0;
            for (int slot = 0; slot < character.equipment.length; slot++)
                if (character.equipment[slot] == i + 1)
                    item.equippedSlot = slot + 1;
        }
    }

    // Old Jenroth saves hold -1 in buffs that ran out.
    private static void normalizeBuffs(SpellBuff_MM7[] buffs) {
        for (int i = 0; i < buffs.length; i++)
            if (buffs[i].expireTime < 0)
                buffs[i] = new SpellBuff_MM7();
    }

    // Only the first reference to an item counts, and references to empty slots don't. Grids are read column by column.
    private static void dropBrokenReferences(int[] matrix, int width, Item_MM7[] items) {
        boolean[] seen = new boolean[items.length];
        for (int x = 0; x < width; x++) {
            for (int cell = x; cell < matrix.length; cell += width) {
                int reference = matrix[cell];
                if (reference <= 0)
                    continue;
                if (items[reference - 1].itemId == ItemId.ITEM_NULL.value() || seen[reference - 1])
                    matrix[cell] = 0;
                seen[reference - 1] = true;
            }
        }

        // Negative references point at the cell that holds the item. Stale ones point at a cell that holds none.
        for (int cell = 0; cell < matrix.length; cell++)
            if (matrix[cell] < 0 && matrix[-matrix[cell] - 1] <= 0)
                matrix[cell] = 0;
    }

    private static void normalizeChests(List<Chest_MM7> chests) {
        for (Chest_MM7 chest : chests) {
            int[] matrix = toInts(chest.inventoryMatrix);
            dropBrokenReferences(matrix, ChestTable.chestTable[chest.chestTypeId].size.w(), chest.items);
            for (int cell = 0; cell < matrix.length; cell++)
                chest.inventoryMatrix[cell] = (short) matrix[cell];

            // Empty slots are dropped on load, along with whatever is left in them.
            for (int i = 0; i < chest.items.length; i++) {
                if (chest.items[i].itemId == ItemId.ITEM_NULL.value())
                    chest.items[i] = new Item_MM7();
                chest.items[i]._pad = 0;
                chest.items[i].equippedSlot = 0;
                normalize(chest.items[i]);
            }
        }
    }

    private static int[] toInts(short[] shorts) {
        int[] result = new int[shorts.length];
        for (int i = 0; i < shorts.length; i++)
            result[i] = shorts[i];
        return result;
    }

    private static void normalizeItems(Item_MM7[]... items) {
        for (Item_MM7[] array : items)
            for (Item_MM7 item : array)
                normalize(item);
    }

    // Enchantments with attributes that can't be enchanted are dropped on load.
    private static void normalize(Item_MM7 item) {
        item._pad = 0;
        boolean isEnchanted = item.standardEnchantmentOrPotionPower > 0 && !isPotion(ItemId.of(item.itemId));
        if (isEnchanted && item.standardEnchantmentOrPotionPower - 1 > ATTRIBUTE_LAST_ENCHANTABLE.value())
            item.standardEnchantmentOrPotionPower = 0;
    }

    private static void normalize(int[] faceAttributes) {
        int runtime = Flags.of(FACE_ANIMATED, FACE_EVENT_IS_HINT).value();
        for (int i = 0; i < faceAttributes.length; i++)
            faceAttributes[i] &= ~runtime;
    }

    // These are recomputed from the faces of the level on load.
    private static void clearDoorTextureDeltas(IndoorDelta_MM7 delta) {
        int j = 0;
        for (BLVDoor_MM7 door : delta.doors) {
            j += door.numVertices + door.numFaces + door.numSectors;
            Arrays.fill(delta.doorsData, j, j + 2 * door.numFaces, (short) 0);
            j += 2 * door.numFaces + 3 * door.numOffsets;
        }
    }

    private static <T extends BinaryWritable> void assertSameElements(List<T> expected, List<T> actual,
                                                                     String message) {
        assertEquals(expected.size(), actual.size(), message);
        for (int i = 0; i < expected.size(); i++)
            assertSame(expected.get(i), actual.get(i), message + " " + i);
    }

    private static void assertSame(BinaryWritable expected, BinaryWritable actual, String message) {
        assertArrayEquals(BlobSerialization.serialize(expected).toByteArray(),
                BlobSerialization.serialize(actual).toByteArray(), message);
    }
}
