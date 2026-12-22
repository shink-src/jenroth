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
import static org.jenroth.io.Mouse.mouse;
import static org.jenroth.engine.graphics.renderer.Renderer.render;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.tables.ItemTable;
import org.jenroth.engine.objects.ItemTreasureLevel;
import org.jenroth.engine.objects.RandomItemType;
import org.jenroth.gui.DialogueId;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public class GUIWindow_ArmorShop extends GUIWindow_Shop {
    private static final IndexedArray<HouseId, Shops.ITEM_VARIATION> armorShopTopRowVariationStandard = topRow(
            ITEM_TREASURE_LEVEL_1, ITEM_TREASURE_LEVEL_1, ITEM_TREASURE_LEVEL_2, ITEM_TREASURE_LEVEL_2,
            ITEM_TREASURE_LEVEL_4, ITEM_TREASURE_LEVEL_4, ITEM_TREASURE_LEVEL_3, ITEM_TREASURE_LEVEL_2,
            ITEM_TREASURE_LEVEL_3, ITEM_TREASURE_LEVEL_3, ITEM_TREASURE_LEVEL_3, ITEM_TREASURE_LEVEL_3,
            ITEM_TREASURE_LEVEL_3, ITEM_TREASURE_LEVEL_4);

    private static final IndexedArray<HouseId, Shops.ITEM_VARIATION> armorShopTopRowVariationSpecial = topRow(
            ITEM_TREASURE_LEVEL_2, ITEM_TREASURE_LEVEL_2, ITEM_TREASURE_LEVEL_3, ITEM_TREASURE_LEVEL_3,
            ITEM_TREASURE_LEVEL_5, ITEM_TREASURE_LEVEL_5, ITEM_TREASURE_LEVEL_4, ITEM_TREASURE_LEVEL_3,
            ITEM_TREASURE_LEVEL_4, ITEM_TREASURE_LEVEL_4, ITEM_TREASURE_LEVEL_4, ITEM_TREASURE_LEVEL_4,
            ITEM_TREASURE_LEVEL_4, ITEM_TREASURE_LEVEL_5);

    private static final IndexedArray<HouseId, Shops.ITEM_VARIATION> armorShopBottomRowVariationStandard = builder()
            .put(HouseId.HOUSE_ARMOR_SHOP_EMERALD_ISLAND, variation(ITEM_TREASURE_LEVEL_1,
                    RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_SHIELD))
            .put(HouseId.HOUSE_ARMOR_SHOP_HARMONDALE, variation(ITEM_TREASURE_LEVEL_1, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_SHIELD))
            .put(HouseId.HOUSE_ARMOR_SHOP_ERATHIA, variation(ITEM_TREASURE_LEVEL_2, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_PLATE_ARMOR))
            .put(HouseId.HOUSE_ARMOR_SHOP_TULAREAN_FOREST, variation(ITEM_TREASURE_LEVEL_2,
                    RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_CHAIN_ARMOR,
                    RANDOM_ITEM_CHAIN_ARMOR))
            .put(HouseId.HOUSE_ARMOR_SHOP_CELESTE, variation(ITEM_TREASURE_LEVEL_4, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_PLATE_ARMOR, RANDOM_ITEM_SHIELD))
            .put(HouseId.HOUSE_ARMOR_SHOP_PIT, variation(ITEM_TREASURE_LEVEL_4, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_PLATE_ARMOR, RANDOM_ITEM_SHIELD))
            .put(HouseId.HOUSE_ARMOR_SHOP_MOUNT_NIGHON, variation(ITEM_TREASURE_LEVEL_3,
                    RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_LEATHER_ARMOR))
            .put(HouseId.HOUSE_ARMOR_SHOP_TATALIA_1, variation(ITEM_TREASURE_LEVEL_2, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_SHIELD, RANDOM_ITEM_SHIELD))
            .put(HouseId.HOUSE_ARMOR_SHOP_AVLEE, variation(ITEM_TREASURE_LEVEL_3, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_CHAIN_ARMOR))
            .put(HouseId.HOUSE_ARMOR_SHOP_STONE_CITY, variation(ITEM_TREASURE_LEVEL_3, RANDOM_ITEM_CHAIN_ARMOR,
                    RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_PLATE_ARMOR))
            .put(HouseId.HOUSE_ARMOR_SHOP_CASTLE_HARMONDALE, variation(ITEM_TREASURE_LEVEL_3,
                    RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_CHAIN_ARMOR))
            .put(HouseId.HOUSE_ARMOR_SHOP_TATALIA_2, variation(ITEM_TREASURE_LEVEL_3, RANDOM_ITEM_PLATE_ARMOR,
                    RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_SHIELD))
            .put(HouseId.HOUSE_27, variation(ITEM_TREASURE_LEVEL_3, RANDOM_ITEM_PLATE_ARMOR,
                    RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_SHIELD))
            .put(HouseId.HOUSE_28, variation(ITEM_TREASURE_LEVEL_4, RANDOM_ITEM_PLATE_ARMOR,
                    RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_SHIELD))
            .build();

    private static final IndexedArray<HouseId, Shops.ITEM_VARIATION> armorShopBottomRowVariationSpecial = builder()
            .put(HouseId.HOUSE_ARMOR_SHOP_EMERALD_ISLAND, variation(ITEM_TREASURE_LEVEL_2,
                    RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_SHIELD))
            .put(HouseId.HOUSE_ARMOR_SHOP_HARMONDALE, variation(ITEM_TREASURE_LEVEL_2, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_SHIELD))
            .put(HouseId.HOUSE_ARMOR_SHOP_ERATHIA, variation(ITEM_TREASURE_LEVEL_3, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_PLATE_ARMOR))
            .put(HouseId.HOUSE_ARMOR_SHOP_TULAREAN_FOREST, variation(ITEM_TREASURE_LEVEL_3,
                    RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_CHAIN_ARMOR,
                    RANDOM_ITEM_CHAIN_ARMOR))
            .put(HouseId.HOUSE_ARMOR_SHOP_CELESTE, variation(ITEM_TREASURE_LEVEL_5, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_PLATE_ARMOR, RANDOM_ITEM_SHIELD))
            .put(HouseId.HOUSE_ARMOR_SHOP_PIT, variation(ITEM_TREASURE_LEVEL_5, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_PLATE_ARMOR, RANDOM_ITEM_SHIELD))
            .put(HouseId.HOUSE_ARMOR_SHOP_MOUNT_NIGHON, variation(ITEM_TREASURE_LEVEL_4,
                    RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_LEATHER_ARMOR))
            .put(HouseId.HOUSE_ARMOR_SHOP_TATALIA_1, variation(ITEM_TREASURE_LEVEL_3, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_SHIELD, RANDOM_ITEM_SHIELD))
            .put(HouseId.HOUSE_ARMOR_SHOP_AVLEE, variation(ITEM_TREASURE_LEVEL_4, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_PLATE_ARMOR))
            .put(HouseId.HOUSE_ARMOR_SHOP_STONE_CITY, variation(ITEM_TREASURE_LEVEL_4, RANDOM_ITEM_CHAIN_ARMOR,
                    RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_PLATE_ARMOR, RANDOM_ITEM_SHIELD))
            .put(HouseId.HOUSE_ARMOR_SHOP_CASTLE_HARMONDALE, variation(ITEM_TREASURE_LEVEL_4,
                    RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_LEATHER_ARMOR, RANDOM_ITEM_LEATHER_ARMOR,
                    RANDOM_ITEM_CHAIN_ARMOR))
            .put(HouseId.HOUSE_ARMOR_SHOP_TATALIA_2, variation(ITEM_TREASURE_LEVEL_4, RANDOM_ITEM_CHAIN_ARMOR,
                    RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_CHAIN_ARMOR, RANDOM_ITEM_CHAIN_ARMOR))
            .put(HouseId.HOUSE_27, variation(ITEM_TREASURE_LEVEL_4, RANDOM_ITEM_SHIELD, RANDOM_ITEM_SHIELD,
                    RANDOM_ITEM_SHIELD, RANDOM_ITEM_SHIELD))
            .put(HouseId.HOUSE_28, variation(ITEM_TREASURE_LEVEL_5, RANDOM_ITEM_PLATE_ARMOR, RANDOM_ITEM_PLATE_ARMOR,
                    RANDOM_ITEM_PLATE_ARMOR, RANDOM_ITEM_PLATE_ARMOR))
            .build();

    public GUIWindow_ArmorShop(HouseId houseId) {
        super(houseId);
    }

    private static IndexedArray.Builder<HouseId, Shops.ITEM_VARIATION> builder() {
        return IndexedArray.builder(
                Segment.of(HouseId.HOUSE_FIRST_ARMOR_SHOP, HouseId.HOUSE_LAST_ARMOR_SHOP, HouseId::of));
    }

    // Every armor shop sells helmets and gauntlets in the top row, only the treasure level differs.
    private static IndexedArray<HouseId, Shops.ITEM_VARIATION> topRow(ItemTreasureLevel... levels) {
        IndexedArray.Builder<HouseId, Shops.ITEM_VARIATION> builder = builder();
        int first = HouseId.HOUSE_FIRST_ARMOR_SHOP.value();
        assert levels.length == HouseId.HOUSE_LAST_ARMOR_SHOP.value() - first + 1;
        for (int i = 0; i < levels.length; i++)
            builder.put(HouseId.of(first + i), variation(levels[i], RANDOM_ITEM_HELMET, RANDOM_ITEM_HELMET,
                    RANDOM_ITEM_GAUNTLETS, RANDOM_ITEM_GAUNTLETS));
        return builder.build();
    }

    @Override
    protected void shopWaresDialogue(boolean isSpecial) {
        Recti dialogwin = sideTextWindow();

        render.DrawQuad2D(_shopBackground, new Vec2i(8, 8));
        Item[] items = wares(isSpecial);
        int item_x = 0;

        for (int i = 0; i < 8; ++i) {
            if (items[i].itemId != ItemId.ITEM_NULL) {
                if (i >= 4) {
                    int itemPosX = 90 - shop_ui_items_in_store[i].width() / 2 + item_x - 420;
                    render.DrawQuad2D(shop_ui_items_in_store[i], new Vec2i(itemPosX, 126));
                } else {
                    int x = 86 - shop_ui_items_in_store[i].width() / 2 + item_x;
                    int y = 98 - shop_ui_items_in_store[i].height();
                    render.DrawQuad2D(shop_ui_items_in_store[i], new Vec2i(x, y));
                }
            }
            item_x += 105;
        }

        if (checkIfPlayerCanInteract()) {
            drawBuyPrompt();

            // Only the first 6 wares are counted, as in vanilla.
            if (countWares(items, 6) != 0) {
                Item item = wareAt(mouse.position(), items);
                if (item != null)
                    drawWareText(item, buildingType(), dialogwin);
            } else {
                drawNextGenerationTime(dialogwin);
            }
        }
    }

    @Override
    protected Item wareAt(Vec2i pt, Item[] items) {
        int testx = (pt.x() - 40) / 105;
        if (testx < 0 || testx >= 4)
            return null;

        if (pt.y() >= 126)
            testx += 4;

        if (items[testx].itemId == ItemId.ITEM_NULL)
            return null;

        int width = shop_ui_items_in_store[testx].width();
        int height = shop_ui_items_in_store[testx].height();
        int testpos = testx >= 4 ? 90 - width / 2 + testx * 105 - 420 : 86 - width / 2 + testx * 105;

        if (pt.x() >= testpos && pt.x() <= testpos + width
                && ((pt.y() >= 126 && pt.y() < 126 + height) || (pt.y() <= 98 && pt.y() >= 98 - height)))
            return items[testx];
        return null;
    }

    @Override
    protected void generateShopItems(boolean isSpecial) {
        Item[] itemArray = wares(isSpecial);
        Shops.ITEM_VARIATION variationTop = isSpecial ? armorShopTopRowVariationSpecial.get(houseId())
                : armorShopTopRowVariationStandard.get(houseId());
        Shops.ITEM_VARIATION variationBottom = isSpecial ? armorShopBottomRowVariationSpecial.get(houseId())
                : armorShopBottomRowVariationStandard.get(houseId());

        for (int i = 0; i < itemAmountInShop.get(buildingType()); i++) {
            Shops.ITEM_VARIATION variation = i >= 4 ? variationBottom : variationTop;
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

        addUniqueItemClasses(armorShopTopRowVariationStandard.get(houseId()), itemClasses);
        addUniqueItemClasses(armorShopBottomRowVariationStandard.get(houseId()), itemClasses);
        addUniqueItemClasses(armorShopTopRowVariationSpecial.get(houseId()), itemClasses);
        addUniqueItemClasses(armorShopBottomRowVariationSpecial.get(houseId()), itemClasses);

        for (RandomItemType itemClass : itemClasses) {
            DialogueId dialogue = getSkillLearnDualogueForItemClass(itemClass);
            if (dialogue != DialogueId.DIALOGUE_NULL)
                skillsOptions.add(dialogue);
        }

        return skillsOptions;
    }
}
