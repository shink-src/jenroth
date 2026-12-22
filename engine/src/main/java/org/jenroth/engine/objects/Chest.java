package org.jenroth.engine.objects;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Mm7_data.OpenedTelekinesis;
import static org.jenroth.engine.Mm7_data.uLastPointedObjectID;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.objects.Item.RemapTreasureLevel;
import static org.jenroth.engine.objects.ItemEnumFunctions.isRandomItem;
import static org.jenroth.engine.objects.ItemEnumFunctions.randomItemTreasureLevel;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.tables.ChestTable.chestTable;
import static org.jenroth.engine.tables.DecorationTable.pDecorationTable;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.engine.tables.ObjectTable.pObjectTable;
import static org.jenroth.gui.GUIWindow.pGUIWindow_CurrentChest;
import static org.jenroth.gui.ui.ItemGrid.itemOffset;
import static org.jenroth.gui.ui.ItemGrid.mapToInventoryGrid;
import static org.jenroth.io.Mouse.mouse;
import static org.jenroth.library.logger.Logger.MM_TRACE;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.GoldReceivePolicy;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.MapId;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.Pid;
import org.jenroth.engine.data.MapData;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundPlaybackMode;
import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.SpriteFrame;
import org.jenroth.engine.graphics.SpriteFrameFlag;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.gui.ui.GUIWindow_Chest;
import org.jenroth.library.geometry.BBoxf;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;
import org.jenroth.utility.string.Format;

public class Chest {
    public static ArrayList<Chest> vChests = new ArrayList<>();

    public int chestTypeId = 0;
    public Flags<ChestFlag> flags = Flags.none();

    public ChestInventory inventory = new ChestInventory();

    public Chest copy() {
        Chest result = new Chest();
        result.chestTypeId = chestTypeId;
        result.flags = flags;
        result.inventory = inventory.copy();
        return result;
    }

    public boolean Initialized() {
        return flags.has(ChestFlag.CHEST_ITEMS_PLACED);
    }

    public void SetInitialized(boolean b) {
        flags = flags.with(ChestFlag.CHEST_ITEMS_PLACED, b);
    }

    public boolean Trapped() {
        return flags.has(ChestFlag.CHEST_TRAPPED);
    }

    public static void PlaceItems(int uChestID) { // only used for setup
        Chest chest = vChests.get(uChestID);

        int[] chest_cells_map = new int[144];

        int uChestArea = chestTable[chest.chestTypeId].size.w() * chestTable[chest.chestTypeId].size.h();
        // fill cell map at random positions
        for (int items_counter = 0; items_counter < uChestArea; ++items_counter) {
            // get random position in chest
            int random_chest_pos = 0;
            do {
                random_chest_pos = grng.random(256);
            } while (random_chest_pos >= uChestArea);
            // if this pos occupied move to next
            while (chest_cells_map[random_chest_pos] != 0) {
                ++random_chest_pos;
                if (random_chest_pos == uChestArea)
                    random_chest_pos = 0;
            }
            chest_cells_map[random_chest_pos] = items_counter;
        }

        Sizei chestSize = chest.inventory.gridSize();
        for (InventoryEntry entry : chest.inventory.entries()) {
            if (entry.zone() != InventoryZone.INVENTORY_ZONE_STASH)
                continue;

            assert !isRandomItem(entry.get().itemId) : "Checking that generated items are valid";

            Sizei itemSize = entry.get().inventorySize();
            for (int i = 0; i < uChestArea; i++) {
                Vec2i pos = new Vec2i(chest_cells_map[i] % chestSize.w(), chest_cells_map[i] / chestSize.w());

                if (chest.inventory.canAdd(pos, itemSize)) {
                    // TODO(captainurist): this is a weird place to call postGenerate, and we won't call it for items
                    //                     that end up buried. But it's here b/c we don't want to break the traces, at
                    //                     least now. Redo this properly and write a small test.
                    entry.get().postGenerate(ItemSource.ITEM_SOURCE_CHEST);
                    if (chest.flags.has(ChestFlag.CHEST_OPENED))
                        entry.get().SetIdentified();
                    entry = chest.inventory.add(pos, chest.inventory.take(entry));
                    break;
                }
            }

            if (entry.zone() == InventoryZone.INVENTORY_ZONE_STASH)
                MM_TRACE("Cannot place item with id {} in the chest!", entry.get().itemId.value());
        }

        chest.SetInitialized(true);
    }

    /**
     * Opens a chest, setting off its trap if the active character fails to disarm it.
     *
     * @param uChestID                  Index into {@code vChests}.
     * @param objectPid                 Face or decoration the chest was opened through, or empty.
     * @return                          Whether the chest window opened.
     */
    public static boolean open(int uChestID, Pid objectPid) {
        assert uChestID < 20;
        if ((uChestID < 0) || (uChestID >= 20))
            return false;
        Chest chest = vChests.get(uChestID);

        if (!chest.Initialized() || engine.config.gameplay.ChestTryPlaceItems.value() == 1)
            PlaceItems(uChestID);

        if (!pParty.hasActiveCharacter())
            return false;
        boolean flag_shout = false;
        if (chest.Trapped() && engine._currentLoadedMapId != MapId.MAP_INVALID) {
            if (pParty.activeCharacter().GetDisarmTrap()
                    < 2 * pMapTable.pInfos.get(engine._currentLoadedMapId).disarmDifficulty) {
                SpriteId[] pSpriteID = {
                    SpriteId.SPRITE_TRAP_FIRE,
                    SpriteId.SPRITE_TRAP_LIGHTNING,
                    SpriteId.SPRITE_TRAP_COLD,
                    SpriteId.SPRITE_TRAP_BODY,
                };
                int pRandom = grng.random(4); // Not sure if this should be grng or vrng, so we'd rather err on the side of safety.
                int objId = objectPid.id();

                Vec3f chestPoint = new Vec3f();
                if (objectPid.type() == ObjectType.OBJECT_Decoration) {
                    LevelDecoration decoration = pLevelDecorations.get(objId);
                    chestPoint = decoration.vPosition.plus(new Vec3f(0, 0,
                            pDecorationTable.decoration(decoration.uDecorationDescID).uDecorationHeight / 2));
                } else if (objectPid.type() == ObjectType.OBJECT_Face) {
                    chestPoint = faceCenter(objectPid);
                }
                Vec3f explosionPoint = trapExplosionPoint(chestPoint);

                SpriteObject pSpellObject = new SpriteObject();
                pSpellObject.containing_item.Reset();
                pSpellObject.spell_skill = Mastery.MASTERY_NONE;
                pSpellObject.spell_level = 0;
                pSpellObject.uSpellID = SpellId.SPELL_NONE;
                pSpellObject.field_54 = 0;
                pSpellObject.spriteId = pSpriteID[pRandom];
                pSpellObject.uObjectDescID = pObjectTable.ObjectIDByItemID(pSpellObject.spriteId);

                SpriteFrame frame = pSpellObject.spriteFrame();
                pSpellObject.vPosition = explosionPoint;
                if (!frame.flags.has(SpriteFrameFlag.SPRITE_FRAME_CENTER)) {
                    // The renderer draws these up from their position.
                    pSpellObject.vPosition = pSpellObject.vPosition.minus(
                            new Vec3f(0, 0, frame.scale * frame.sprites[0].height() / 2));
                }

                // TODO(captainurist): draw SPRITE_NO_Z_BUFFER sprites without the depth test, nothing reads the flag
                //                     now. A tall cabinet the party stands against can hide part of the explosion.
                pSpellObject.uAttributes =
                        Flags.of(SpriteAttribute.SPRITE_IGNORE_RANGE, SpriteAttribute.SPRITE_NO_Z_BUFFER);
                pSpellObject.uSectorID = pIndoor.GetSector(explosionPoint); // The sprite's own position can sit under the floor.
                pSpellObject.timeSinceCreated = new Duration();
                pSpellObject.spell_caster_pid = new Pid();
                pSpellObject.spell_target_pid = new Pid();
                pSpellObject.uFacing = 0;
                pSpellObject.Create(0, 0, 0, 0);
                // TODO(Nik-RE-dev): chest is originator in this case
                pAudioPlayer.playSound(SoundId.SOUND_fireBall, SoundPlaybackMode.SOUND_MODE_UI);
                pSpellObject.explosionTraps();
                chest.flags = chest.flags.with(ChestFlag.CHEST_TRAPPED, false);
                if (pParty.hasActiveCharacter() && !OpenedTelekinesis)
                    pParty.setDelayedReaction(SpeechId.SPEECH_TRAP_EXPLODED, pParty.activeCharacterIndex());
                OpenedTelekinesis = false;
                return false;
            }
            chest.flags = chest.flags.with(ChestFlag.CHEST_TRAPPED, false);
            flag_shout = true;
        }
        pAudioPlayer.playUISound(SoundId.SOUND_openchest0101);
        if (flag_shout && !OpenedTelekinesis)
            pParty.activeCharacter().playReaction(SpeechId.SPEECH_TRAP_DISARMED);
        OpenedTelekinesis = false;

        pGUIWindow_CurrentChest = new GUIWindow_Chest(uChestID);

        return true;
    }

    public static void toggleFlag(int uChestID, ChestFlag uFlag, boolean bValue) {
        if (uChestID >= 0 && uChestID <= 19) {
            Chest chest = vChests.get(uChestID);
            chest.flags = chest.flags.with(uFlag, bValue);
        }
    }

    public static boolean ChestUI_WritePointedObjectStatusString() {
        Chest chest = vChests.get(pGUIWindow_CurrentChest.chestId());

        Vec2i mousePos = mouse.position();
        // TODO(captainurist): need to use mouse->pickedItemOffset here?
        Vec2i inventoryPos = mapToInventoryGrid(mousePos, chestTable[chest.chestTypeId].inventoryOffset);

        InventoryEntry entry = chest.inventory.entry(inventoryPos);
        if (entry.isValid()) {
            engine._statusBar.setPermanent(entry.get().GetDisplayName());
            uLastPointedObjectID = Pid.dummy();
            return true;
        } else {
            return false;
        }
    }

    public static void OnChestLeftClick() {
        int uChestID = pGUIWindow_CurrentChest.chestId();
        Chest chest = vChests.get(uChestID);

        Vec2i mousePos = mouse.position();
        Vec2i inventoryPos = mapToInventoryGrid(mousePos.plus(mouse.pickedItemOffset),
                chestTable[chest.chestTypeId].inventoryOffset, pParty.pPickedItem);

        if (pParty.pPickedItem.itemId != ItemId.ITEM_NULL) { // item held
            Optional<Vec2i> pos;
            if (chest.inventory.canAdd(inventoryPos, pParty.pPickedItem)) {
                pos = Optional.of(inventoryPos);
            } else {
                pos = chest.inventory.findSpace(pParty.pPickedItem);
            }

            if (pos.isPresent()) {
                chest.inventory.add(pos.get(), pParty.takeHoldingItem());
            } else {
                engine._statusBar.setEvent(LstrId.LSTR_THE_CHEST_IS_FULL);
                pAudioPlayer.playUISound(SoundId.SOUND_error);
            }
        } else {
            InventoryEntry entry = chest.inventory.entry(inventoryPos);
            if (entry.isValid()) {
                Item item = chest.inventory.take(entry);

                if (item.isGold()) {
                    pParty.partyFindsGold(item.goldAmount, GoldReceivePolicy.GOLD_RECEIVE_SHARE);
                } else {
                    GraphicsImage texture = assets.getIcon(item.GetIconName());
                    Vec2i offset = mousePos.plus(mouse.pickedItemOffset)
                            .minus(chestTable[chest.chestTypeId].inventoryOffset)
                            .minus(new Vec2i(inventoryPos.x() * 32, inventoryPos.y() * 32))
                            .minus(new Vec2i(itemOffset(texture.width()), itemOffset(texture.height())));

                    pParty.setHoldingItem(item, new Vec2i(-offset.x(), -offset.y()));
                }

                if (engine.config.gameplay.ChestTryPlaceItems.value() == 2)
                    PlaceItems(uChestID);
            }
        }
    }

    public static void GrabItem() {
        GrabItem(false);
    }

    //----- (new function) --------------------------------------------------------
    /** Grabs items from the open chest, which is what the spacebar does. */
    public static void GrabItem(boolean all) {
        if (pParty.pPickedItem.itemId != ItemId.ITEM_NULL || !pParty.hasActiveCharacter())
            return;

        int grabcount = 0;
        int goldcount = 0;
        int goldamount = 0;
        boolean packFull = false;

        int chestId = pGUIWindow_CurrentChest.chestId();
        Chest chest = vChests.get(chestId);

        for (InventoryEntry entry : chest.inventory.entries()) {
            if (entry.get().isGold()) {
                pParty.partyFindsGold(entry.get().goldAmount, GoldReceivePolicy.GOLD_RECEIVE_SHARE);
                goldamount += entry.get().goldAmount;
                goldcount++;
            } else { // this should add item to invetory of active char - if that fails set as holding item and break
                Optional<Vec2i> pos = Optional.empty();
                if (pParty.hasActiveCharacter())
                    pos = pParty.activeCharacter().inventory.findSpace(entry.get());

                if (pos.isPresent()) { // can place
                    pParty.activeCharacter().inventory.add(pos.get(), entry.get());
                    grabcount++;
                    engine._statusBar.setEvent(LstrId.LSTR_YOU_FOUND_AN_ITEM_S,
                            pItemTable.items.get(entry.get().itemId).unidentifiedName);
                } else { // no room so set as holding item
                    packFull = true;
                    pParty.setHoldingItem(entry.get());
                    chest.inventory.take(entry);
                    break;
                }
            }
            chest.inventory.take(entry);
            if (!all) // only grab 1 item
                break;
        }

        if (engine.config.gameplay.ChestTryPlaceItems.value() == 2)
            PlaceItems(chestId);

        if (packFull) {
            engine._statusBar.setEvent(LstrId.LSTR_PACK_IS_FULL);
            if (pParty.activeCharacter().CanAct()) {
                pParty.activeCharacter().playReaction(SpeechId.SPEECH_NO_ROOM);
            } else {
                pAudioPlayer.playUISound(SoundId.SOUND_error);
            }
        } else if (grabcount > 1 || goldcount > 1) { // found items
            engine._statusBar.setEvent(Format.format("You found {} item(s) and {} Gold!", grabcount, goldamount));
        } else if (grabcount == 0 && goldcount == 0) {
            engine._statusBar.setEvent(LstrId.LSTR_NOTHING_HERE);
        }
    }

    private static Vec3f faceCenter(Pid facePid) {
        boolean outdoor = uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR;
        List<Vec3f> vertices = outdoor ? pOutdoor.vertices : pIndoor.vertices;
        BLVFace face = outdoor ? pOutdoor.faces.get(facePid.id()) : pIndoor.faces.get(facePid.id());
        List<Vec3f> points = Arrays.stream(face.vertexIds).mapToObj(vertices::get).toList();
        return BBoxf.forPoints(points).center(); // Door faces move, and their stored bounding boxes span the whole travel.
    }

    /**
     * @param chestPoint                Point on the chest to start from.
     * @return                          Where a trap on the chest explodes, between {@code chestPoint} and the party's
     *                                  eyes. That's halfway, but at most 256 units from {@code chestPoint}, and it
     *                                  moves no nearer than 64 to the eyes.
     */
    private static Vec3f trapExplosionPoint(Vec3f chestPoint) {
        Vec3f toEyes = pParty.pos.plus(new Vec3f(0, 0, pParty.eyeLevel)).minus(chestPoint);
        float distance = toEyes.length();
        if (distance <= 64)
            return chestPoint;
        // Within 64 of the eyes, the sprite's bottom can be nearer than the near clip distance, and the renderer skips
        // the sprite.
        float step = Math.min(Math.min(distance / 2, 256.0f), distance - 64);
        return chestPoint.plus(toEyes.times(step / distance));
    }

    public static void GenerateItemsInChest() {
        MapData mapData = pMapTable.pInfos.get(engine._currentLoadedMapId);
        for (int i = 0; i < 20; ++i) {
            ChestInventory inventory = vChests.get(i).inventory;
            for (InventoryEntry entry : inventory.entries()) {
                if (!isRandomItem(entry.get().itemId))
                    continue;

                ItemTreasureLevel resultTreasureLevel = grng.randomSample(
                        RemapTreasureLevel(randomItemTreasureLevel(entry.get().itemId), mapData.mapTreasureLevel));

                if (resultTreasureLevel == ItemTreasureLevel.ITEM_TREASURE_LEVEL_7) {
                    // TODO(captainurist): GenerateArtifact calls Reset on failure, this messes up inventory state.
                    //                     Rewrite properly.
                    Item item = new Item();
                    if (item.GenerateArtifact()) {
                        entry.get().assign(item);
                    } else {
                        inventory.take(entry);
                    }
                    continue;
                }

                int itemCount = grng.randomInSegment(1, 5);
                for (int k = 0; k < itemCount; k++) {
                    Item item = new Item();
                    int whatToGenerateProb = grng.random(100);
                    if (whatToGenerateProb < 20) {
                        // Do nothing.
                    } else if (whatToGenerateProb < 60) { // generate gold
                        item.generateGold(resultTreasureLevel);
                    } else {
                        pItemTable.generateItem(resultTreasureLevel, RandomItemType.RANDOM_ITEM_ANY, item);
                    }
                    if (item.itemId != ItemId.ITEM_NULL) {
                        if (entry.isValid()) {
                            entry.get().assign(item);
                            entry = new InventoryEntry();
                        } else {
                            inventory.stash(item);
                        }
                    }
                }
                if (entry.isValid()) // We didn't generate anything.
                    inventory.take(entry);
            }
        }
    }
}
