package org.jenroth.gui.ui.houses;

import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.objects.ItemTreasureLevel.*;
import static org.jenroth.engine.objects.RandomItemType.*;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.gui.ui.UIHouses.itemAmountInShop;
import static org.jenroth.gui.ui.houses.Shops.addUniqueItemClasses;
import static org.jenroth.gui.ui.houses.Shops.getSkillLearnDualogueForItemClass;
import static org.jenroth.gui.ui.houses.Shops.shop_ui_items_in_store;
import static org.jenroth.gui.ui.houses.Shops.variation;
import static org.jenroth.gui.ui.houses.Shops.weaponYPos;
import static org.jenroth.io.Mouse.mouse;
import static org.jenroth.engine.graphics.renderer.Renderer.render;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.HouseType;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.tables.ItemTable;
import org.jenroth.engine.objects.RandomItemType;
import org.jenroth.gui.DialogueId;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public class GUIWindow_WeaponShop extends GUIWindow_Shop {
    private static final IndexedArray<HouseId, Shops.ITEM_VARIATION> weaponShopVariationStandard = IndexedArray
            .<HouseId, Shops.ITEM_VARIATION>builder(
                    Segment.of(HouseId.HOUSE_FIRST_WEAPON_SHOP, HouseId.HOUSE_LAST_WEAPON_SHOP, HouseId::of))
            .put(HouseId.HOUSE_WEAPON_SHOP_EMERALD_ISLAND, variation(ITEM_TREASURE_LEVEL_1, RANDOM_ITEM_SWORD,
                    RANDOM_ITEM_BOW, RANDOM_ITEM_WEAPON, RANDOM_ITEM_WEAPON))
            .put(HouseId.HOUSE_WEAPON_SHOP_HARMONDALE, variation(ITEM_TREASURE_LEVEL_1, RANDOM_ITEM_SWORD,
                    RANDOM_ITEM_DAGGER, RANDOM_ITEM_MACE, RANDOM_ITEM_WEAPON))
            .put(HouseId.HOUSE_WEAPON_SHOP_ERATHIA, variation(ITEM_TREASURE_LEVEL_2, RANDOM_ITEM_SWORD,
                    RANDOM_ITEM_DAGGER, RANDOM_ITEM_AXE, RANDOM_ITEM_WEAPON))
            .put(HouseId.HOUSE_WEAPON_SHOP_TULAREAN_FOREST, variation(ITEM_TREASURE_LEVEL_2, RANDOM_ITEM_BOW,
                    RANDOM_ITEM_BOW, RANDOM_ITEM_SPEAR, RANDOM_ITEM_SPEAR))
            .put(HouseId.HOUSE_WEAPON_SHOP_CELESTE, variation(ITEM_TREASURE_LEVEL_4, RANDOM_ITEM_DAGGER,
                    RANDOM_ITEM_STAFF, RANDOM_ITEM_AXE, RANDOM_ITEM_BOW))
            .put(HouseId.HOUSE_WEAPON_SHOP_PIT, variation(ITEM_TREASURE_LEVEL_4, RANDOM_ITEM_DAGGER,
                    RANDOM_ITEM_STAFF, RANDOM_ITEM_AXE, RANDOM_ITEM_BOW))
            .put(HouseId.HOUSE_WEAPON_SHOP_MOUNT_NIGHON, variation(ITEM_TREASURE_LEVEL_3, RANDOM_ITEM_STAFF,
                    RANDOM_ITEM_DAGGER, RANDOM_ITEM_WEAPON, RANDOM_ITEM_WEAPON))
            .put(HouseId.HOUSE_WEAPON_SHOP_TATALIA_1, variation(ITEM_TREASURE_LEVEL_2, RANDOM_ITEM_WEAPON,
                    RANDOM_ITEM_WEAPON, RANDOM_ITEM_WEAPON, RANDOM_ITEM_WEAPON))
            .put(HouseId.HOUSE_WEAPON_SHOP_AVLEE, variation(ITEM_TREASURE_LEVEL_3, RANDOM_ITEM_BOW,
                    RANDOM_ITEM_BOW, RANDOM_ITEM_SPEAR, RANDOM_ITEM_SPEAR))
            .put(HouseId.HOUSE_WEAPON_SHOP_STONE_CITY, variation(ITEM_TREASURE_LEVEL_3, RANDOM_ITEM_MACE,
                    RANDOM_ITEM_MACE, RANDOM_ITEM_AXE, RANDOM_ITEM_AXE))
            .put(HouseId.HOUSE_WEAPON_SHOP_CASTLE_HARMONDALE, variation(ITEM_TREASURE_LEVEL_2, RANDOM_ITEM_SWORD,
                    RANDOM_ITEM_SWORD, RANDOM_ITEM_DAGGER, RANDOM_ITEM_DAGGER))
            .put(HouseId.HOUSE_WEAPON_SHOP_TATALIA_2, variation(ITEM_TREASURE_LEVEL_3, RANDOM_ITEM_SWORD,
                    RANDOM_ITEM_SWORD, RANDOM_ITEM_SPEAR, RANDOM_ITEM_SPEAR))
            .put(HouseId.HOUSE_13, variation(ITEM_TREASURE_LEVEL_2, RANDOM_ITEM_STAFF, RANDOM_ITEM_SPEAR,
                    RANDOM_ITEM_SPEAR, RANDOM_ITEM_SPEAR))
            .put(HouseId.HOUSE_14, variation(ITEM_TREASURE_LEVEL_2, RANDOM_ITEM_MACE, RANDOM_ITEM_AXE,
                    RANDOM_ITEM_MACE, RANDOM_ITEM_CLUB))
            .build();

    private static final IndexedArray<HouseId, Shops.ITEM_VARIATION> weaponShopVariationSpecial = IndexedArray
            .<HouseId, Shops.ITEM_VARIATION>builder(
                    Segment.of(HouseId.HOUSE_FIRST_WEAPON_SHOP, HouseId.HOUSE_LAST_WEAPON_SHOP, HouseId::of))
            .put(HouseId.HOUSE_WEAPON_SHOP_EMERALD_ISLAND, variation(ITEM_TREASURE_LEVEL_2, RANDOM_ITEM_AXE,
                    RANDOM_ITEM_STAFF, RANDOM_ITEM_WEAPON, RANDOM_ITEM_WEAPON))
            .put(HouseId.HOUSE_WEAPON_SHOP_HARMONDALE, variation(ITEM_TREASURE_LEVEL_2, RANDOM_ITEM_SWORD,
                    RANDOM_ITEM_DAGGER, RANDOM_ITEM_MACE, RANDOM_ITEM_WEAPON))
            .put(HouseId.HOUSE_WEAPON_SHOP_ERATHIA, variation(ITEM_TREASURE_LEVEL_3, RANDOM_ITEM_SWORD,
                    RANDOM_ITEM_DAGGER, RANDOM_ITEM_AXE, RANDOM_ITEM_WEAPON))
            .put(HouseId.HOUSE_WEAPON_SHOP_TULAREAN_FOREST, variation(ITEM_TREASURE_LEVEL_3, RANDOM_ITEM_BOW,
                    RANDOM_ITEM_BOW, RANDOM_ITEM_SPEAR, RANDOM_ITEM_SPEAR))
            .put(HouseId.HOUSE_WEAPON_SHOP_CELESTE, variation(ITEM_TREASURE_LEVEL_5, RANDOM_ITEM_SWORD,
                    RANDOM_ITEM_SPEAR, RANDOM_ITEM_MACE, RANDOM_ITEM_BOW))
            .put(HouseId.HOUSE_WEAPON_SHOP_PIT, variation(ITEM_TREASURE_LEVEL_5, RANDOM_ITEM_SWORD,
                    RANDOM_ITEM_SPEAR, RANDOM_ITEM_MACE, RANDOM_ITEM_BOW))
            .put(HouseId.HOUSE_WEAPON_SHOP_MOUNT_NIGHON, variation(ITEM_TREASURE_LEVEL_4, RANDOM_ITEM_STAFF,
                    RANDOM_ITEM_DAGGER, RANDOM_ITEM_WEAPON, RANDOM_ITEM_WEAPON))
            .put(HouseId.HOUSE_WEAPON_SHOP_TATALIA_1, variation(ITEM_TREASURE_LEVEL_3, RANDOM_ITEM_WEAPON,
                    RANDOM_ITEM_WEAPON, RANDOM_ITEM_WEAPON, RANDOM_ITEM_WEAPON))
            .put(HouseId.HOUSE_WEAPON_SHOP_AVLEE, variation(ITEM_TREASURE_LEVEL_4, RANDOM_ITEM_BOW,
                    RANDOM_ITEM_BOW, RANDOM_ITEM_SPEAR, RANDOM_ITEM_SPEAR))
            .put(HouseId.HOUSE_WEAPON_SHOP_STONE_CITY, variation(ITEM_TREASURE_LEVEL_4, RANDOM_ITEM_MACE,
                    RANDOM_ITEM_MACE, RANDOM_ITEM_AXE, RANDOM_ITEM_AXE))
            .put(HouseId.HOUSE_WEAPON_SHOP_CASTLE_HARMONDALE, variation(ITEM_TREASURE_LEVEL_4, RANDOM_ITEM_SWORD,
                    RANDOM_ITEM_SWORD, RANDOM_ITEM_DAGGER, RANDOM_ITEM_DAGGER))
            .put(HouseId.HOUSE_WEAPON_SHOP_TATALIA_2, variation(ITEM_TREASURE_LEVEL_4, RANDOM_ITEM_DAGGER,
                    RANDOM_ITEM_DAGGER, RANDOM_ITEM_BOW, RANDOM_ITEM_WEAPON))
            .put(HouseId.HOUSE_13, variation(ITEM_TREASURE_LEVEL_4, RANDOM_ITEM_STAFF, RANDOM_ITEM_SPEAR,
                    RANDOM_ITEM_SPEAR, RANDOM_ITEM_SPEAR))
            .put(HouseId.HOUSE_14, variation(ITEM_TREASURE_LEVEL_4, RANDOM_ITEM_MACE, RANDOM_ITEM_AXE,
                    RANDOM_ITEM_MACE, RANDOM_ITEM_CLUB))
            .build();

    public GUIWindow_WeaponShop(HouseId houseId) {
        super(houseId);
    }

    @Override
    protected void shopWaresDialogue(boolean isSpecial) {
        Recti dialogwin = sideTextWindow();

        render.DrawQuad2D(_shopBackground, new Vec2i(8, 8));
        Item[] items = wares(isSpecial);
        int item_X = 0;

        for (int i = 0; i < 6; ++i) {
            if (items[i].itemId != ItemId.ITEM_NULL) {
                int itemPosX = 60 - shop_ui_items_in_store[i].width() / 2 + item_X;
                render.DrawQuad2D(shop_ui_items_in_store[i], new Vec2i(itemPosX, weaponYPos[i] + 30));
            }

            item_X += 70;
        }

        if (checkIfPlayerCanInteract()) {
            drawBuyPrompt();

            if (countWares(items, 6) != 0) {
                Item item = wareAt(mouse.position(), items);
                if (item != null)
                    drawWareText(item, HouseType.HOUSE_TYPE_WEAPON_SHOP, dialogwin);
            } else {
                drawNextGenerationTime(dialogwin);
            }
        }
    }

    @Override
    protected Item wareAt(Vec2i pt, Item[] items) {
        int testx = (pt.x() - 30) / 70;
        if (testx < 0 || testx >= 6 || items[testx].itemId == ItemId.ITEM_NULL)
            return null;

        int width = shop_ui_items_in_store[testx].width();
        int top = weaponYPos[testx] + 30;
        int testpos = 60 - width / 2 + testx * 70;
        if (pt.x() >= testpos && pt.x() < testpos + width && pt.y() >= top
                && pt.y() < top + shop_ui_items_in_store[testx].height())
            return items[testx];
        return null;
    }

    @Override
    protected void generateShopItems(boolean isSpecial) {
        Item[] itemArray = wares(isSpecial);
        Shops.ITEM_VARIATION variation = isSpecial ? weaponShopVariationSpecial.get(houseId())
                : weaponShopVariationStandard.get(houseId());

        for (int i = 0; i < itemAmountInShop.get(buildingType()); i++) {
            RandomItemType itemClass = variation.itemClass()[grng.random(4)];
            ItemTable.pItemTable.generateItem(variation.treasureLevel(), itemClass, itemArray[i]);
            itemArray[i].SetIdentified();
        }

        pParty.InTheShopFlags.set(houseId(), 0);
    }

    @Override
    protected List<DialogueId> listShopLearnableSkills() {
        List<RandomItemType> itemClasses = new ArrayList<>();
        List<DialogueId> skillsOptions = new ArrayList<>();

        addUniqueItemClasses(weaponShopVariationStandard.get(houseId()), itemClasses);
        addUniqueItemClasses(weaponShopVariationSpecial.get(houseId()), itemClasses);

        for (RandomItemType itemClass : itemClasses) {
            DialogueId dialogue = getSkillLearnDualogueForItemClass(itemClass);
            if (dialogue != DialogueId.DIALOGUE_NULL)
                skillsOptions.add(dialogue);
        }

        return skillsOptions;
    }
}
