package org.jenroth.gui.ui.houses;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.data.AwardId.AWARD_FINE;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.tables.HouseTable.houseTable;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.engine.tables.MerchantTable.pMerchantsBuyPhrases;
import static org.jenroth.engine.tables.MerchantTable.pMerchantsIdentifyPhrases;
import static org.jenroth.engine.tables.MerchantTable.pMerchantsRepairPhrases;
import static org.jenroth.engine.tables.MerchantTable.pMerchantsSellPhrases;
import static org.jenroth.gui.GUIWindow.current_screen_type;
import static org.jenroth.gui.ui.UIHouses.*;
import static org.jenroth.gui.ui.houses.Shops.isStealingModeActive;
import static org.jenroth.gui.ui.houses.Shops.shop_ui_items_in_store;
import static org.jenroth.gui.ui.houses.Shops.weaponYPos;
import static org.jenroth.io.Mouse.mouse;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.LocationInfo;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.MapId;
import org.jenroth.engine.PriceCalculator;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.HouseType;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.LocationFunctions;
import org.jenroth.engine.objects.InventoryEntry;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemFlag;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.MerchantPhrase;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.GUIDialogues;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.ShopScreen;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.gui.ui.GUIWindow_House;
import org.jenroth.gui.ui.HouseSoundType;
import org.jenroth.gui.ui.ItemGrid;
import org.jenroth.gui.ui.UICharacter;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;

public abstract class GUIWindow_Shop extends GUIWindow_House {
    private static final Vec2i INVENTORY_TOP_LEFT = new Vec2i(14, 17);

    public GUIWindow_Shop(HouseId houseId) {
        super(houseId);
    }

    /**
     * @offset 0x4B1447
     */
    public void processStealingResult(int stealingResult, int fineToAdd) { // not working properly??
        int reputationDelta = 0;

        if (stealingResult == 0 || stealingResult == 1) { // got caught
            pParty.uFine = Math.clamp(pParty.uFine + fineToAdd, 0, 4000000);
            if (pParty.uFine != 0)
                for (OeCharacter player : pParty.pCharacters)
                    if (!player._achievedAwardsBits.test(AWARD_FINE))
                        player._achievedAwardsBits.set(AWARD_FINE);
            if (stealingResult == 1) {
                reputationDelta = 2;
            } else {
                reputationDelta = 1;
            }

            // only ban when caught
            pParty.PartyTimes.shopBanTimes.set(houseId(), pParty.GetPlayingTime().plus(Duration.fromDays(1)));
        } else {
            reputationDelta = 2;
        }

        pParty.InTheShopFlags.set(houseId(), 1);

        LocationInfo loc = LocationFunctions.currentLocationInfo();
        loc.reputation += reputationDelta;
        if (loc.reputation > 10000)
            loc.reputation = 10000;
    }

    private void mainDialogue() {
        if (!checkIfPlayerCanInteract())
            return;

        List<String> optionsText = new ArrayList<>(List.of(localization.str(LstrId.LSTR_STANDARD),
                localization.str(LstrId.LSTR_SPECIAL), localization.str(LstrId.LSTR_DISPLAY_INVENTORY)));
        // Vanilla MM7 always offers "Learn Skills", even in Vander's Blades & Bows in Tatalia, which has nothing to
        // teach.
        if (!listShopLearnableSkills().isEmpty())
            optionsText.add(localization.str(LstrId.LSTR_LEARN_SKILLS));

        drawOptions(optionsText, colorTable.Sunflower);
    }

    private void displayEquipmentDialogue() {
        UICharacter.draw_leather();
        UICharacter.CharacterUI_InventoryTab_Draw(pParty.activeCharacter(), true);

        List<String> optionsText = new ArrayList<>(List.of(localization.str(LstrId.LSTR_SELL),
                localization.str(LstrId.LSTR_IDENTIFY)));

        if (buildingType() != HouseType.HOUSE_TYPE_ALCHEMY_SHOP)
            optionsText.add(localization.str(LstrId.LSTR_REPAIR));

        drawOptions(optionsText, colorTable.Sunflower);
    }

    protected Recti sideTextWindow() {
        return frameRect.withX(SIDE_TEXT_BOX_POS_X).withW(SIDE_TEXT_BOX_WIDTH);
    }

    protected void drawMerchantText(String str, Recti dialogwin) {
        int vertMargin = (SIDE_TEXT_BOX_BODY_TEXT_HEIGHT - assets.pFontArrus.CalcTextHeight(str, dialogwin.w(), 0)) / 2
                + SIDE_TEXT_BOX_BODY_TEXT_OFFSET;
        DrawTitleText(assets.pFontArrus, 0, vertMargin, colorTable.White, str, 3, dialogwin);
    }

    protected String merchantString(String str, Item item, ShopScreen screen) {
        return BuildDialogueString(str, pParty.activeCharacterIndex(), houseNpcs.get(currentHouseNpc).npc, item,
                houseId(), screen);
    }

    /**
     * @return                              Inventory entry under the mouse cursor, or {@code null} if the cursor is
     *                                      outside the inventory or over an empty cell.
     */
    private InventoryEntry hoveredEntry() {
        Vec2i pt = mouse.position();
        if (pt.x() <= 13 || pt.x() >= 462)
            return null;

        Vec2i gridPos = ItemGrid.mapToInventoryGrid(pt, INVENTORY_TOP_LEFT);
        InventoryEntry entry = pParty.activeCharacter().inventory.entry(gridPos);
        return entry.isValid() ? entry : null;
    }

    private void sellDialogue() {
        Recti dialogwin = sideTextWindow();

        UICharacter.draw_leather();
        UICharacter.CharacterUI_InventoryTab_Draw(pParty.activeCharacter(), true);

        if (!checkIfPlayerCanInteract())
            return;

        engine._statusBar.drawForced(localization.str(LstrId.LSTR_SELECT_THE_ITEM_TO_SELL), colorTable.White);

        InventoryEntry entry = hoveredEntry();
        if (entry == null)
            return;

        MerchantPhrase phrases_id = pParty.activeCharacter().SelectPhrasesTransaction(entry.get(), buildingType(),
                houseId(), ShopScreen.SHOP_SCREEN_SELL);
        drawMerchantText(merchantString(pMerchantsSellPhrases.get(phrases_id), entry.get(), ShopScreen.SHOP_SCREEN_SELL),
                dialogwin);
    }

    private void identifyDialogue() {
        Recti dialogwin = sideTextWindow();
        UICharacter.draw_leather();
        UICharacter.CharacterUI_InventoryTab_Draw(pParty.activeCharacter(), true);

        if (!checkIfPlayerCanInteract())
            return;

        engine._statusBar.drawForced(localization.str(LstrId.LSTR_SELECT_THE_ITEM_TO_IDENTIFY), colorTable.White);

        InventoryEntry entry = hoveredEntry();
        if (entry == null)
            return;

        Item item = entry.get();
        String str;
        if (!item.IsIdentified()) {
            MerchantPhrase phrases_id = pParty.activeCharacter().SelectPhrasesTransaction(item, buildingType(),
                    houseId(), ShopScreen.SHOP_SCREEN_IDENTIFY);
            str = merchantString(pMerchantsIdentifyPhrases.get(phrases_id), item, ShopScreen.SHOP_SCREEN_IDENTIFY);
        } else {
            str = merchantString("%24", item, ShopScreen.SHOP_SCREEN_IDENTIFY);
        }

        drawMerchantText(str, dialogwin);
    }

    private void repairDialogue() {
        Recti dialogwin = sideTextWindow();

        UICharacter.draw_leather();
        UICharacter.CharacterUI_InventoryTab_Draw(pParty.activeCharacter(), true);

        if (!checkIfPlayerCanInteract())
            return;

        engine._statusBar.drawForced(localization.str(LstrId.LSTR_SELECT_THE_ITEM_TO_REPAIR), colorTable.White);

        InventoryEntry entry = hoveredEntry();
        if (entry == null || !entry.get().flags.has(ItemFlag.ITEM_BROKEN))
            return;

        Item item = entry.get();
        MerchantPhrase phrases_id = pParty.activeCharacter().SelectPhrasesTransaction(item, buildingType(), houseId(),
                ShopScreen.SHOP_SCREEN_REPAIR);
        drawMerchantText(merchantString(pMerchantsRepairPhrases.get(phrases_id), item, ShopScreen.SHOP_SCREEN_REPAIR),
                dialogwin);
    }

    /**
     * @param isSpecial                     Whether to list the special or the standard wares.
     * @return                              The 12 ware slots of this shop.
     */
    protected Item[] wares(boolean isSpecial) {
        return isSpecial ? pParty.specialItemsInShops.get(houseId()) : pParty.standartItemsInShops.get(houseId());
    }

    protected static int countWares(Item[] items, int amount) {
        int result = 0;
        for (int i = 0; i < amount; ++i)
            if (items[i].itemId != ItemId.ITEM_NULL)
                ++result;
        return result;
    }

    /**
     * Draws the status bar prompt of a buy screen.
     */
    protected void drawBuyPrompt() {
        LstrId prompt = isStealingModeActive() ? LstrId.LSTR_STEAL_ITEM : LstrId.LSTR_SELECT_THE_ITEM_TO_BUY;
        engine._statusBar.drawForced(localization.str(prompt), colorTable.White);
    }

    /**
     * Draws what the merchant says about a ware under the mouse cursor.
     */
    protected void drawWareText(Item item, HouseType houseType, Recti dialogwin) {
        String str;
        if (!isStealingModeActive()) {
            MerchantPhrase phrase = pParty.activeCharacter().SelectPhrasesTransaction(item, houseType, houseId(),
                    ShopScreen.SHOP_SCREEN_BUY);
            str = merchantString(pMerchantsBuyPhrases.get(phrase), item, ShopScreen.SHOP_SCREEN_BUY);
        } else {
            str = merchantString(localization.str(LstrId.LSTR_STEAL_24), item, ShopScreen.SHOP_SCREEN_BUY);
        }
        drawMerchantText(str, dialogwin);
    }

    protected void drawNextGenerationTime(Recti dialogwin) {
        DrawShops_next_generation_time_string(
                pParty.PartyTimes.shopNextRefreshTime.get(houseId()).minus(pParty.GetPlayingTime()), dialogwin);
    }

    @Override
    public void houseSpecificDialogue() {
        switch (_currentDialogue) {
            case DIALOGUE_MAIN -> mainDialogue();
            case DIALOGUE_SHOP_BUY_STANDARD -> shopWaresDialogue(false);
            case DIALOGUE_SHOP_BUY_SPECIAL -> shopWaresDialogue(true);
            case DIALOGUE_SHOP_DISPLAY_EQUIPMENT -> displayEquipmentDialogue();
            case DIALOGUE_SHOP_SELL -> sellDialogue();
            case DIALOGUE_SHOP_IDENTIFY -> identifyDialogue();
            case DIALOGUE_SHOP_REPAIR -> repairDialogue();
            case DIALOGUE_LEARN_SKILLS -> learnSkillsDialogue(colorTable.Sunflower);
            default -> engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
        }
    }

    @Override
    public void houseDialogueOptionSelected(DialogueId option) {
        _currentDialogue = option;
        if (option == DialogueId.DIALOGUE_SHOP_BUY_STANDARD || option == DialogueId.DIALOGUE_SHOP_BUY_SPECIAL) {
            if (pParty.PartyTimes.shopNextRefreshTime.get(houseId()).compareTo(pParty.GetPlayingTime()) < 0) {
                generateShopItems(false);
                generateShopItems(true);
                Time nextGenTime = pParty.GetPlayingTime()
                        .plus(Duration.fromDays(houseTable.get(houseId()).generation_interval_days));
                pParty.PartyTimes.shopNextRefreshTime.set(houseId(), nextGenTime);
            }

            HouseType shopType = buildingType();
            Item[] itemArray = wares(option == DialogueId.DIALOGUE_SHOP_BUY_SPECIAL);
            for (int i = 0; i < itemAmountInShop.get(shopType); ++i)
                if (itemArray[i].itemId != ItemId.ITEM_NULL)
                    shop_ui_items_in_store[i] = assets.getIcon(itemArray[i].GetIconName());
            if (shopType == HouseType.HOUSE_TYPE_WEAPON_SHOP) {
                // Note that we're using grng here for a reason - we want recorded mouse clicks to work.
                for (int i = 0; i < itemAmountInShop.get(shopType); ++i)
                    if (itemArray[i].itemId != ItemId.ITEM_NULL)
                        weaponYPos[i] = grng.random(300 - shop_ui_items_in_store[i].height());
            }
        } else if (option == DialogueId.DIALOGUE_SHOP_SELL || option == DialogueId.DIALOGUE_SHOP_IDENTIFY
                || option == DialogueId.DIALOGUE_SHOP_REPAIR) {
            pParty.placeHeldItemInInventoryOrDrop();
        } else if (GUIDialogues.IsSkillLearningDialogue(option)) {
            learnSelectedSkill(GUIDialogues.GetLearningDialogueSkill(option));
        }
    }

    @Override
    public List<DialogueId> listDialogueOptions() {
        return switch (_currentDialogue) {
            case DIALOGUE_MAIN -> {
                // Vanilla MM7 always offers "Learn Skills", even in Vander's Blades & Bows in Tatalia, which has
                // nothing to teach.
                if (listShopLearnableSkills().isEmpty())
                    yield List.of(DialogueId.DIALOGUE_SHOP_BUY_STANDARD, DialogueId.DIALOGUE_SHOP_BUY_SPECIAL,
                            DialogueId.DIALOGUE_SHOP_DISPLAY_EQUIPMENT);
                yield List.of(DialogueId.DIALOGUE_SHOP_BUY_STANDARD, DialogueId.DIALOGUE_SHOP_BUY_SPECIAL,
                        DialogueId.DIALOGUE_SHOP_DISPLAY_EQUIPMENT, DialogueId.DIALOGUE_LEARN_SKILLS);
            }
            case DIALOGUE_SHOP_DISPLAY_EQUIPMENT -> List.of(DialogueId.DIALOGUE_SHOP_SELL,
                    DialogueId.DIALOGUE_SHOP_IDENTIFY, DialogueId.DIALOGUE_SHOP_REPAIR);
            case DIALOGUE_LEARN_SKILLS -> listShopLearnableSkills();
            default -> List.of();
        };
    }

    @Override
    public void updateDialogueOnEscape() {
        if (GUIDialogues.IsSkillLearningDialogue(_currentDialogue)) {
            _currentDialogue = DialogueId.DIALOGUE_LEARN_SKILLS;
            return;
        }
        if (_currentDialogue == DialogueId.DIALOGUE_SHOP_SELL || _currentDialogue == DialogueId.DIALOGUE_SHOP_IDENTIFY
                || _currentDialogue == DialogueId.DIALOGUE_SHOP_REPAIR) {
            _currentDialogue = DialogueId.DIALOGUE_SHOP_DISPLAY_EQUIPMENT;
            return;
        }
        if (_currentDialogue == DialogueId.DIALOGUE_MAIN) {
            _currentDialogue = DialogueId.DIALOGUE_NULL;
            return;
        }
        _currentDialogue = DialogueId.DIALOGUE_MAIN;
    }

    @Override
    public void playHouseGoodbyeSpeech() {
        boolean rudeReaction = true;

        if (pParty.PartyTimes.shopBanTimes.get(houseId()).compareTo(pParty.GetPlayingTime()) <= 0) {
            if (pParty.GetGold() <= 10000) {
                if (_transactionPerformed)
                    playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_SHOP_GOODBYE_POLITE);
                return;
            }
            playHouseSound(houseId(), _transactionPerformed ? HouseSoundType.HOUSE_SOUND_SHOP_GOODBYE_POLITE
                    : HouseSoundType.HOUSE_SOUND_SHOP_GOODBYE_RUDE);
            rudeReaction = !_transactionPerformed;
        }
        if (rudeReaction && pParty._delayedReactionTimer.ticks() == 0) {
            int id = pParty.getRandomActiveCharacterId(vrng);

            if (id != -1)
                pParty.setDelayedReaction(SpeechId.SPEECH_SHOP_RUDE, id);
        }
    }

    @Override
    public void houseScreenClick() {
        if (current_screen_type == ScreenType.SCREEN_SHOP_INVENTORY) {
            pParty.activeCharacter().OnInventoryLeftClick();
            return;
        }

        if (!checkIfPlayerCanInteract()) {
            pAudioPlayer.playUISound(SoundId.SOUND_error);
            return;
        }

        switch (_currentDialogue) {
            case DIALOGUE_SHOP_DISPLAY_EQUIPMENT -> {
                current_character_screen_window = WindowType.WINDOW_CHARACTER_INVENTORY;
                pParty.activeCharacter().OnInventoryLeftClick();
            }
            case DIALOGUE_SHOP_SELL -> sellClick();
            case DIALOGUE_SHOP_IDENTIFY -> identifyClick();
            case DIALOGUE_SHOP_REPAIR -> repairClick();
            case DIALOGUE_SHOP_BUY_STANDARD, DIALOGUE_SHOP_BUY_SPECIAL -> buyClick();
            default -> {
                // Do nothing
            }
        }
    }

    private void sellClick() {
        InventoryEntry entry = hoveredEntry();
        if (entry == null)
            return;

        if (entry.get().canSellRepairIdentifyAt(houseId())) {
            _transactionPerformed = true;
            pParty.activeCharacter().SalesProcess(entry, houseId());
            pParty.activeCharacter().playReaction(SpeechId.SPEECH_ITEM_SOLD);
            return;
        }

        pParty.activeCharacter().playReaction(SpeechId.SPEECH_WRONG_SHOP);
        pAudioPlayer.playUISound(SoundId.SOUND_error);
    }

    private void identifyClick() {
        InventoryEntry entry = hoveredEntry();
        if (entry == null)
            return;

        float fPriceMultiplier = houseTable.get(houseId()).fPriceMultiplier;
        int uPriceItemService =
                PriceCalculator.itemIdentificationPriceForPlayer(pParty.activeCharacter(), fPriceMultiplier);
        Item item = entry.get();

        if (!item.flags.has(ItemFlag.ITEM_IDENTIFIED)) {
            if (!item.canSellRepairIdentifyAt(houseId())) {
                pAudioPlayer.playUISound(SoundId.SOUND_error);
                pParty.activeCharacter().playReaction(SpeechId.SPEECH_WRONG_SHOP);
                return;
            }
            if (pParty.GetGold() >= uPriceItemService) {
                _transactionPerformed = true;
                pParty.TakeGold(uPriceItemService);
                item.flags = item.flags.with(ItemFlag.ITEM_IDENTIFIED);
                pParty.activeCharacter().playReaction(SpeechId.SPEECH_SHOP_IDENTIFY);
                engine._statusBar.setEvent(LstrId.LSTR_DONE);
                return;
            }
            playNotEnoughGold();
            return;
        }

        pParty.activeCharacter().playReaction(SpeechId.SPEECH_ALREADY_INDENTIFIED);
    }

    private void repairClick() {
        InventoryEntry entry = hoveredEntry();
        if (entry == null)
            return;

        Item item = entry.get();
        float fPriceMultiplier = houseTable.get(houseId()).fPriceMultiplier;
        int uPriceItemService = PriceCalculator.itemRepairPriceForPlayer(pParty.activeCharacter(), item.GetValue(),
                fPriceMultiplier);

        if (item.flags.has(ItemFlag.ITEM_BROKEN)) {
            if (!item.canSellRepairIdentifyAt(houseId())) {
                pAudioPlayer.playUISound(SoundId.SOUND_error);
                pParty.activeCharacter().playReaction(SpeechId.SPEECH_WRONG_SHOP);
                return;
            }
            if (pParty.GetGold() >= uPriceItemService) {
                _transactionPerformed = true;
                pParty.TakeGold(uPriceItemService);
                item.flags = item.flags.without(ItemFlag.ITEM_BROKEN).with(ItemFlag.ITEM_IDENTIFIED);
                pParty.activeCharacter().playReaction(SpeechId.SPEECH_SHOP_REPAIR);
                engine._statusBar.setEvent(LstrId.LSTR_GOOD_AS_NEW);
                return;
            }
            playNotEnoughGold();
            return;
        }

        pParty.activeCharacter().playReaction(SpeechId.SPEECH_ALREADY_INDENTIFIED);
    }

    private void playNotEnoughGold() {
        playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_GENERAL_NOT_ENOUGH_GOLD);
        engine._statusBar.setEvent(LstrId.LSTR_YOU_DONT_HAVE_ENOUGH_GOLD);
    }

    private void buyClick() {
        Item boughtItem = wareAt(mouse.position(), wares(_currentDialogue == DialogueId.DIALOGUE_SHOP_BUY_SPECIAL));
        if (boughtItem == null)
            return;

        float fPriceMultiplier = houseTable.get(houseId()).fPriceMultiplier;
        int uPriceItemService = PriceCalculator.itemBuyingPriceForPlayer(pParty.activeCharacter(),
                boughtItem.GetValue(), fPriceMultiplier);
        int stealResult = 0;
        int stealDifficulty = 0;
        int fine = 0;
        if (engine._currentLoadedMapId != MapId.MAP_INVALID)
            stealDifficulty = pMapTable.pInfos.get(engine._currentLoadedMapId).baseStealingFine;
        int partyReputation = pParty.GetPartyReputation();
        if (isStealingModeActive()) {
            OeCharacter.StealFromShopResult steal =
                    pParty.activeCharacter().StealFromShop(boughtItem, stealDifficulty, partyReputation, 0);
            stealResult = steal.result();
            fine = steal.fineIfFailed();
            if (stealResult == 0) {
                // caught stealing no item
                processStealingResult(0, fine);
                return;
            }
        } else if (pParty.GetGold() < uPriceItemService) {
            playNotEnoughGold();
            return;
        }

        Optional<Vec2i> gridPos = pParty.activeCharacter().inventory.findSpace(boughtItem);
        if (gridPos.isEmpty()) {
            pParty.activeCharacter().playReaction(SpeechId.SPEECH_NO_ROOM);
            engine._statusBar.setEvent(LstrId.LSTR_PACK_IS_FULL);
            return;
        }

        boughtItem.SetIdentified();
        InventoryEntry entry = pParty.activeCharacter().inventory.add(gridPos.get(), boughtItem);
        if (stealResult != 0) { // stolen
            entry.get().SetStolen();
            processStealingResult(stealResult, fine);
        } else {
            _transactionPerformed = true;
            pParty.TakeGold(uPriceItemService);
        }
        boughtItem.Reset();
        pParty.activeCharacter().playReaction(SpeechId.SPEECH_ITEM_BUY);
    }

    /**
     * @param pt                            Point in the shop window.
     * @param items                         Wares on display.
     * @return                              The ware drawn at {@code pt}, or {@code null} if there is none.
     */
    protected abstract Item wareAt(Vec2i pt, Item[] items);

    protected abstract void shopWaresDialogue(boolean isSpecial);

    protected abstract void generateShopItems(boolean isSpecial);

    protected abstract List<DialogueId> listShopLearnableSkills();
}
