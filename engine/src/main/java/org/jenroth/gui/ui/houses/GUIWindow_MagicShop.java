package org.jenroth.gui.ui.houses;

import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.objects.ItemTreasureLevel.*;
import static org.jenroth.gui.ui.UIHouses.itemAmountInShop;

import java.util.List;

import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.tables.ItemTable;
import org.jenroth.engine.objects.ItemTreasureLevel;
import org.jenroth.engine.objects.RandomItemType;
import org.jenroth.gui.DialogueId;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public class GUIWindow_MagicShop extends GUIWindow_MagicAlchemyShop {
    private static final IndexedArray<HouseId, ItemTreasureLevel> magicShopVariationStandard = builder()
            .put(HouseId.HOUSE_MAGIC_SHOP_EMERALD_ISLAND, ITEM_TREASURE_LEVEL_1)
            .put(HouseId.HOUSE_MAGIC_SHOP_HARMONDALE, ITEM_TREASURE_LEVEL_1)
            .put(HouseId.HOUSE_MAGIC_SHOP_ERATHIA, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_MAGIC_SHOP_TULAREAN_FOREST, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_MAGIC_SHOP_DEYJA, ITEM_TREASURE_LEVEL_4)
            .put(HouseId.HOUSE_MAGIC_SHOP_BRACADA_DESERT, ITEM_TREASURE_LEVEL_4)
            .put(HouseId.HOUSE_MAGIC_SHOP_CELESTE, ITEM_TREASURE_LEVEL_3)
            .put(HouseId.HOUSE_MAGIC_SHOP_PIT, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_MAGIC_SHOP_MOUNT_NIGHON, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_MAGIC_SHOP_STONE_CITY, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_39, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_40, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_41, ITEM_TREASURE_LEVEL_2)
            .build();

    private static final IndexedArray<HouseId, ItemTreasureLevel> magicShopVariationSpecial = builder()
            .put(HouseId.HOUSE_MAGIC_SHOP_EMERALD_ISLAND, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_MAGIC_SHOP_HARMONDALE, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_MAGIC_SHOP_ERATHIA, ITEM_TREASURE_LEVEL_3)
            .put(HouseId.HOUSE_MAGIC_SHOP_TULAREAN_FOREST, ITEM_TREASURE_LEVEL_3)
            .put(HouseId.HOUSE_MAGIC_SHOP_DEYJA, ITEM_TREASURE_LEVEL_5)
            .put(HouseId.HOUSE_MAGIC_SHOP_BRACADA_DESERT, ITEM_TREASURE_LEVEL_5)
            .put(HouseId.HOUSE_MAGIC_SHOP_CELESTE, ITEM_TREASURE_LEVEL_4)
            .put(HouseId.HOUSE_MAGIC_SHOP_PIT, ITEM_TREASURE_LEVEL_3)
            .put(HouseId.HOUSE_MAGIC_SHOP_MOUNT_NIGHON, ITEM_TREASURE_LEVEL_3)
            .put(HouseId.HOUSE_MAGIC_SHOP_STONE_CITY, ITEM_TREASURE_LEVEL_3)
            .put(HouseId.HOUSE_39, ITEM_TREASURE_LEVEL_3)
            .put(HouseId.HOUSE_40, ITEM_TREASURE_LEVEL_3)
            .put(HouseId.HOUSE_41, ITEM_TREASURE_LEVEL_3)
            .build();

    public GUIWindow_MagicShop(HouseId houseId) {
        super(houseId);
    }

    private static IndexedArray.Builder<HouseId, ItemTreasureLevel> builder() {
        return IndexedArray.builder(
                Segment.of(HouseId.HOUSE_FIRST_MAGIC_SHOP, HouseId.HOUSE_LAST_MAGIC_SHOP, HouseId::of));
    }

    @Override
    protected void generateShopItems(boolean isSpecial) {
        Item[] itemArray = wares(isSpecial);
        ItemTreasureLevel treasureLvl = isSpecial ? magicShopVariationSpecial.get(houseId())
                : magicShopVariationStandard.get(houseId());

        for (int i = 0; i < itemAmountInShop.get(buildingType()); i++) {
            ItemTable.pItemTable.generateItem(treasureLvl, RandomItemType.RANDOM_ITEM_MICS, itemArray[i]);
            itemArray[i].SetIdentified();
        }

        pParty.InTheShopFlags.set(houseId(), 0);
    }

    @Override
    protected List<DialogueId> listShopLearnableSkills() {
        return List.of(DialogueId.DIALOGUE_LEARN_ITEM_ID, DialogueId.DIALOGUE_LEARN_REPAIR);
    }
}
