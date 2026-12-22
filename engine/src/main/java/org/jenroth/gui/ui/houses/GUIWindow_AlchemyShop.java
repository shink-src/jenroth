package org.jenroth.gui.ui.houses;

import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.objects.ItemTreasureLevel.*;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.gui.ui.UIHouses.itemAmountInShop;
import static org.jenroth.gui.ui.UIHouses.playHouseSound;

import java.util.List;

import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemEnumFunctions;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.tables.ItemTable;
import org.jenroth.engine.objects.ItemTreasureLevel;
import org.jenroth.engine.objects.RandomItemType;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.ui.HouseSoundType;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public class GUIWindow_AlchemyShop extends GUIWindow_MagicAlchemyShop {
    private static final IndexedArray<HouseId, ItemTreasureLevel> alchemyShopVariationStandard = builder()
            .put(HouseId.HOUSE_ALCHEMY_SHOP_EMERALD_ISLAND, ITEM_TREASURE_LEVEL_1)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_HARMONDALE, ITEM_TREASURE_LEVEL_1)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_ERATHIA, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_TULAREAN_FOREST, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_DEYJA, ITEM_TREASURE_LEVEL_3)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_BRACADA_DESERT, ITEM_TREASURE_LEVEL_3)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_CELESTE, ITEM_TREASURE_LEVEL_4)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_PIT, ITEM_TREASURE_LEVEL_4)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_STONE_CITY, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_CASTLE_HARMONDALE, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_52, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_53, ITEM_TREASURE_LEVEL_2)
            .build();

    private static final IndexedArray<HouseId, ItemTreasureLevel> alchemyShopVariationSpecial = builder()
            .put(HouseId.HOUSE_ALCHEMY_SHOP_EMERALD_ISLAND, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_HARMONDALE, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_ERATHIA, ITEM_TREASURE_LEVEL_3)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_TULAREAN_FOREST, ITEM_TREASURE_LEVEL_3)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_DEYJA, ITEM_TREASURE_LEVEL_4)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_BRACADA_DESERT, ITEM_TREASURE_LEVEL_4)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_CELESTE, ITEM_TREASURE_LEVEL_5)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_PIT, ITEM_TREASURE_LEVEL_5)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_STONE_CITY, ITEM_TREASURE_LEVEL_3)
            .put(HouseId.HOUSE_ALCHEMY_SHOP_CASTLE_HARMONDALE, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_52, ITEM_TREASURE_LEVEL_2)
            .put(HouseId.HOUSE_53, ITEM_TREASURE_LEVEL_2)
            .build();

    public GUIWindow_AlchemyShop(HouseId houseId) {
        super(houseId);
    }

    private static IndexedArray.Builder<HouseId, ItemTreasureLevel> builder() {
        return IndexedArray.builder(
                Segment.of(HouseId.HOUSE_FIRST_ALCHEMY_SHOP, HouseId.HOUSE_LAST_ALCHEMY_SHOP, HouseId::of));
    }

    @Override
    public List<DialogueId> listDialogueOptions() {
        if (_currentDialogue == DialogueId.DIALOGUE_SHOP_DISPLAY_EQUIPMENT)
            return List.of(DialogueId.DIALOGUE_SHOP_SELL, DialogueId.DIALOGUE_SHOP_IDENTIFY);
        return super.listDialogueOptions();
    }

    // Alchemy shop is special. Instead of polite and rude goodbye dialogue it has polite and enthusiastic ones.
    @Override
    public void playHouseGoodbyeSpeech() {
        if (pParty.PartyTimes.shopBanTimes.get(houseId()).compareTo(pParty.GetPlayingTime()) <= 0) {
            playHouseSound(houseId(), _transactionPerformed ? HouseSoundType.HOUSE_SOUND_ALCHEMY_SHOP_GOODBYE_BOUGHT
                    : HouseSoundType.HOUSE_SOUND_ALCHEMY_SHOP_GOODBYE_REGULAR);
        } else if (pParty._delayedReactionTimer.ticks() == 0) {
            int id = pParty.getRandomActiveCharacterId(vrng);

            if (id != -1)
                pParty.setDelayedReaction(SpeechId.SPEECH_SHOP_RUDE, id);
        }
    }

    @Override
    protected void generateShopItems(boolean isSpecial) {
        Item[] itemArray = wares(isSpecial);
        ItemTreasureLevel treasureLvl = isSpecial ? alchemyShopVariationSpecial.get(houseId())
                : alchemyShopVariationStandard.get(houseId());
        RandomItemType bottomRowItemClass =
                isSpecial ? RandomItemType.RANDOM_ITEM_POTION : RandomItemType.RANDOM_ITEM_REAGENT;

        for (int i = 0; i < itemAmountInShop.get(buildingType()); i++) {
            if (i < 6) {
                itemArray[i].Reset();
                if (isSpecial) {
                    itemArray[i].itemId = grng.randomSample(ItemEnumFunctions.allRecipeScrolls());
                } else {
                    itemArray[i].itemId = ItemId.ITEM_POTION_BOTTLE;
                }
            } else {
                ItemTable.pItemTable.generateItem(treasureLvl, bottomRowItemClass, itemArray[i]);
                itemArray[i].SetIdentified();
            }
        }

        pParty.InTheShopFlags.set(houseId(), 0);
    }

    @Override
    protected List<DialogueId> listShopLearnableSkills() {
        return List.of(DialogueId.DIALOGUE_LEARN_ALCHEMY, DialogueId.DIALOGUE_LEARN_MONSTER_ID);
    }
}
