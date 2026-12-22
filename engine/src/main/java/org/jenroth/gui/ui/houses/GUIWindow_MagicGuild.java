package org.jenroth.gui.ui.houses;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7_data.skillMaxMasteryPerClass;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.data.HouseEnumFunctions.membershipAwardForGuild;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.tables.HouseTable.houseTable;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.tables.MerchantTable.pMerchantsBuyPhrases;
import static org.jenroth.engine.tables.NPCStats.pNPCTopics;
import static org.jenroth.gui.GUIWindow.pDialogueWindow;
import static org.jenroth.gui.ui.UIHouses.*;
import static org.jenroth.gui.ui.houses.Shops.shop_ui_items_in_store;
import static org.jenroth.io.Mouse.mouse;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.PriceCalculator;
import org.jenroth.engine.QuestBit;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.HouseType;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemEnumFunctions;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.spells.MagicSchool;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.MerchantPhrase;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.GUIDialogues;
import org.jenroth.gui.ShopScreen;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.ui.GUIWindow_House;
import org.jenroth.gui.ui.HouseSoundType;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public class GUIWindow_MagicGuild extends GUIWindow_House {
    private static final IndexedArray<HouseType, MagicSchool> guildSpellsSchool = IndexedArray.<HouseType, MagicSchool>builder(
            Segment.of(HouseType.HOUSE_TYPE_FIRE_GUILD, HouseType.HOUSE_TYPE_DARK_GUILD))
            .put(HouseType.HOUSE_TYPE_FIRE_GUILD, MagicSchool.MAGIC_SCHOOL_FIRE)
            .put(HouseType.HOUSE_TYPE_AIR_GUILD, MagicSchool.MAGIC_SCHOOL_AIR)
            .put(HouseType.HOUSE_TYPE_WATER_GUILD, MagicSchool.MAGIC_SCHOOL_WATER)
            .put(HouseType.HOUSE_TYPE_EARTH_GUILD, MagicSchool.MAGIC_SCHOOL_EARTH)
            .put(HouseType.HOUSE_TYPE_SPIRIT_GUILD, MagicSchool.MAGIC_SCHOOL_SPIRIT)
            .put(HouseType.HOUSE_TYPE_MIND_GUILD, MagicSchool.MAGIC_SCHOOL_MIND)
            .put(HouseType.HOUSE_TYPE_BODY_GUILD, MagicSchool.MAGIC_SCHOOL_BODY)
            .put(HouseType.HOUSE_TYPE_LIGHT_GUILD, MagicSchool.MAGIC_SCHOOL_LIGHT)
            .put(HouseType.HOUSE_TYPE_DARK_GUILD, MagicSchool.MAGIC_SCHOOL_DARK)
            .build();

    private static final IndexedArray<HouseType, DialogueId> learnableMagicSkillDialogue = IndexedArray.<HouseType, DialogueId>builder(
            Segment.of(HouseType.HOUSE_TYPE_FIRE_GUILD, HouseType.HOUSE_TYPE_DARK_GUILD))
            .put(HouseType.HOUSE_TYPE_FIRE_GUILD, DialogueId.DIALOGUE_LEARN_FIRE)
            .put(HouseType.HOUSE_TYPE_AIR_GUILD, DialogueId.DIALOGUE_LEARN_AIR)
            .put(HouseType.HOUSE_TYPE_WATER_GUILD, DialogueId.DIALOGUE_LEARN_WATER)
            .put(HouseType.HOUSE_TYPE_EARTH_GUILD, DialogueId.DIALOGUE_LEARN_EARTH)
            .put(HouseType.HOUSE_TYPE_SPIRIT_GUILD, DialogueId.DIALOGUE_LEARN_SPIRIT)
            .put(HouseType.HOUSE_TYPE_MIND_GUILD, DialogueId.DIALOGUE_LEARN_MIND)
            .put(HouseType.HOUSE_TYPE_BODY_GUILD, DialogueId.DIALOGUE_LEARN_BODY)
            .put(HouseType.HOUSE_TYPE_LIGHT_GUILD, DialogueId.DIALOGUE_LEARN_LIGHT)
            .put(HouseType.HOUSE_TYPE_DARK_GUILD, DialogueId.DIALOGUE_LEARN_DARK)
            .build();

    private static final IndexedArray<HouseType, DialogueId> learnableAdditionalSkillDialogue = IndexedArray.<HouseType, DialogueId>builder(
            Segment.of(HouseType.HOUSE_TYPE_FIRE_GUILD, HouseType.HOUSE_TYPE_DARK_GUILD))
            .put(HouseType.HOUSE_TYPE_FIRE_GUILD, DialogueId.DIALOGUE_LEARN_LEARNING)
            .put(HouseType.HOUSE_TYPE_AIR_GUILD, DialogueId.DIALOGUE_LEARN_LEARNING)
            .put(HouseType.HOUSE_TYPE_WATER_GUILD, DialogueId.DIALOGUE_LEARN_LEARNING)
            .put(HouseType.HOUSE_TYPE_EARTH_GUILD, DialogueId.DIALOGUE_LEARN_LEARNING)
            .put(HouseType.HOUSE_TYPE_SPIRIT_GUILD, DialogueId.DIALOGUE_LEARN_MEDITATION)
            .put(HouseType.HOUSE_TYPE_MIND_GUILD, DialogueId.DIALOGUE_LEARN_MEDITATION)
            .put(HouseType.HOUSE_TYPE_BODY_GUILD, DialogueId.DIALOGUE_LEARN_MEDITATION)
            .put(HouseType.HOUSE_TYPE_LIGHT_GUILD, DialogueId.DIALOGUE_NULL)
            .put(HouseType.HOUSE_TYPE_DARK_GUILD, DialogueId.DIALOGUE_NULL)
            .build();

    private static final IndexedArray<HouseId, Mastery> guildSpellsMastery = masteries(
            // Fire.
            Mastery.MASTERY_NOVICE, Mastery.MASTERY_EXPERT, Mastery.MASTERY_MASTER, Mastery.MASTERY_GRANDMASTER,
            // Air.
            Mastery.MASTERY_NOVICE, Mastery.MASTERY_EXPERT, Mastery.MASTERY_MASTER, Mastery.MASTERY_GRANDMASTER,
            // Water.
            Mastery.MASTERY_NOVICE, Mastery.MASTERY_EXPERT, Mastery.MASTERY_MASTER, Mastery.MASTERY_GRANDMASTER,
            // Earth.
            Mastery.MASTERY_NOVICE, Mastery.MASTERY_EXPERT, Mastery.MASTERY_MASTER, Mastery.MASTERY_GRANDMASTER,
            // Spirit.
            Mastery.MASTERY_NOVICE, Mastery.MASTERY_EXPERT, Mastery.MASTERY_MASTER, Mastery.MASTERY_GRANDMASTER,
            // Mind.
            Mastery.MASTERY_NOVICE, Mastery.MASTERY_EXPERT, Mastery.MASTERY_MASTER, Mastery.MASTERY_GRANDMASTER,
            // Body.
            Mastery.MASTERY_NOVICE, Mastery.MASTERY_EXPERT, Mastery.MASTERY_MASTER, Mastery.MASTERY_GRANDMASTER,
            // Light.
            Mastery.MASTERY_EXPERT, Mastery.MASTERY_GRANDMASTER,
            // Dark.
            Mastery.MASTERY_EXPERT, Mastery.MASTERY_GRANDMASTER);

    private static IndexedArray<HouseId, Mastery> masteries(Mastery... values) {
        assert values.length == HouseId.HOUSE_LAST_MAGIC_GUILD.value() - HouseId.HOUSE_FIRST_MAGIC_GUILD.value() + 1;
        return IndexedArray.generate(
                Segment.of(HouseId.HOUSE_FIRST_MAGIC_GUILD, HouseId.HOUSE_LAST_MAGIC_GUILD, HouseId::of),
                houseId -> values[houseId.value() - HouseId.HOUSE_FIRST_MAGIC_GUILD.value()]);
    }

    public GUIWindow_MagicGuild(HouseId houseId) {
        super(houseId);
    }

    private Recti sideTextBox() {
        return frameRect.withX(SIDE_TEXT_BOX_POS_X).withW(SIDE_TEXT_BOX_WIDTH);
    }

    private void mainDialogue() {
        Recti working_window = sideTextBox();

        if (!pParty.activeCharacter()._achievedAwardsBits.test(membershipAwardForGuild(houseId()))) {
            // you must be a member
            String text = pNPCTopics[121].pText;
            int textHeight = assets.pFontArrus.CalcTextHeight(text, working_window.w(), 0);
            DrawTitleText(assets.pFontArrus, 0, (212 - textHeight) / 2 + 101, colorTable.PaleCanary, text, 3,
                    working_window);
            pDialogueWindow.pNumPresenceButton = 0;
            return;
        }

        if (!checkIfPlayerCanInteract())
            return;

        List<String> optionsText = new ArrayList<>();

        boolean haveLearnableSkills = false;
        int buttonsLimit = pDialogueWindow.pStartingPosActiveItem + pDialogueWindow.pNumPresenceButton;
        for (int i = pDialogueWindow.pStartingPosActiveItem; i < buttonsLimit; ++i) {
            if (pDialogueWindow.GetControl(i).msg_param == DialogueId.DIALOGUE_GUILD_BUY_BOOKS.value()) {
                optionsText.add(localization.str(LstrId.LSTR_BUY_SPELLS));
            } else {
                Skill skill = GUIDialogues.GetLearningDialogueSkill(
                        DialogueId.of(pDialogueWindow.GetControl(i).msg_param));
                if (skillMaxMasteryPerClass.get(pParty.activeCharacter().classType).get(skill) != Mastery.MASTERY_NONE
                        && !pParty.activeCharacter().pActiveSkills.get(skill).exists()) {
                    optionsText.add(localization.skillName(skill));
                    haveLearnableSkills = true;
                } else {
                    optionsText.add("");
                }
            }
        }

        int pPrice = PriceCalculator.skillLearningCostForPlayer(pParty.activeCharacter(), houseTable.get(houseId()));

        if (haveLearnableSkills) {
            String skill_price_label = localization.format(LstrId.LSTR_SKILL_COST_LU, pPrice);
            DrawTitleText(assets.pFontArrus, 0, 146, colorTable.White, skill_price_label, 3, working_window);
        }

        drawOptions(optionsText, colorTable.PaleCanary, 24);
    }

    private Item[] spellBooks() {
        return pParty.spellBooksInGuilds.get(houseId());
    }

    private void buyBooksDialogue() {
        // TODO(pskelton): Extract common item picking code
        Recti working_window = sideTextBox();

        render.DrawQuad2D(_shopBackground, new Vec2i(8, 8));
        int itemxind = 0;

        for (int pX = 32; pX < 452; pX += 70) { // top row
            if (spellBooks()[itemxind].itemId != ItemId.ITEM_NULL)
                render.DrawQuad2D(shop_ui_items_in_store[itemxind], new Vec2i(pX, 90));
            if (spellBooks()[itemxind + 6].itemId != ItemId.ITEM_NULL)
                render.DrawQuad2D(shop_ui_items_in_store[itemxind + 6], new Vec2i(pX, 250));

            ++itemxind;
        }

        if (checkIfPlayerCanInteract()) {
            int itemcount = 0;
            for (int i = 0; i < itemAmountInShop.get(buildingType()); ++i)
                if (spellBooks()[i].itemId != ItemId.ITEM_NULL)
                    ++itemcount;

            engine._statusBar.drawForced(localization.str(LstrId.LSTR_SELECT_THE_ITEM_TO_BUY), colorTable.White);

            if (itemcount == 0) { // shop empty
                Time nextGenTime = pParty.PartyTimes.guildNextRefreshTime.get(houseId());
                DrawShops_next_generation_time_string(nextGenTime.minus(pParty.GetPlayingTime()), working_window);
                return;
            }

            Vec2i pt = mouse.position();
            int testx = hoveredSlot(pt);
            if (testx >= 0) {
                Item item = spellBooks()[testx];
                MerchantPhrase phrase = pParty.activeCharacter().SelectPhrasesTransaction(item,
                        HouseType.HOUSE_TYPE_MAGIC_SHOP, houseId(), ShopScreen.SHOP_SCREEN_BUY);
                String str = BuildDialogueString(pMerchantsBuyPhrases.get(phrase), pParty.activeCharacterIndex(),
                        houseNpcs.get(currentHouseNpc).npc, item, houseId(), ShopScreen.SHOP_SCREEN_BUY);
                int textHeight = assets.pFontArrus.CalcTextHeight(str, working_window.w(), 0);
                DrawTitleText(assets.pFontArrus, 0,
                        (SIDE_TEXT_BOX_BODY_TEXT_HEIGHT - textHeight) / 2 + SIDE_TEXT_BOX_BODY_TEXT_OFFSET,
                        colorTable.White, str, 3, working_window);
            }
        }
    }

    /**
     * @param pt                            Point in the shop window.
     * @return                              Slot of the spellbook drawn at {@code pt}, or {@code -1} if there is none.
     */
    private int hoveredSlot(Vec2i pt) {
        int testx = (pt.x() - 32) / 70;
        if (testx < 0 || testx >= 6)
            return -1;

        if (pt.y() >= 250)
            testx += 6;

        if (spellBooks()[testx].itemId == ItemId.ITEM_NULL)
            return -1;

        int testpos = pt.y() >= 250 ? 32 + 70 * testx - 420 : 32 + 70 * testx;
        if (pt.x() < testpos || pt.x() > testpos + shop_ui_items_in_store[testx].width())
            return -1;

        int height = shop_ui_items_in_store[testx].height();
        if ((pt.y() >= 90 && pt.y() <= 90 + height) || (pt.y() >= 250 && pt.y() <= 250 + height))
            return testx;
        return -1;
    }

    @Override
    public void houseDialogueOptionSelected(DialogueId option) {
        _currentDialogue = option;
        if (option == DialogueId.DIALOGUE_GUILD_BUY_BOOKS) {
            if (pParty.PartyTimes.guildNextRefreshTime.get(houseId()).compareTo(pParty.GetPlayingTime()) >= 0) {
                for (int i = 0; i < itemAmountInShop.get(buildingType()); ++i)
                    if (spellBooks()[i].itemId != ItemId.ITEM_NULL)
                        shop_ui_items_in_store[i] = assets.getIcon(spellBooks()[i].GetIconName());
            } else {
                Time nextGenTime = pParty.GetPlayingTime()
                        .plus(Duration.fromDays(houseTable.get(houseId()).generation_interval_days));
                generateSpellBooksForGuild();
                pParty.PartyTimes.guildNextRefreshTime.set(houseId(), nextGenTime);
            }
        } else if (GUIDialogues.IsSkillLearningDialogue(option)) {
            learnSelectedSkill(GUIDialogues.GetLearningDialogueSkill(option));
        }
    }

    @Override
    public void houseSpecificDialogue() {
        switch (_currentDialogue) {
            case DIALOGUE_MAIN -> mainDialogue();
            case DIALOGUE_GUILD_BUY_BOOKS -> buyBooksDialogue();
            default -> engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
        }
    }

    @Override
    public List<DialogueId> listDialogueOptions() {
        HouseType guildType = buildingType();

        return switch (_currentDialogue) {
            case DIALOGUE_MAIN -> {
                if (learnableAdditionalSkillDialogue.get(guildType) != DialogueId.DIALOGUE_NULL) {
                    yield List.of(DialogueId.DIALOGUE_GUILD_BUY_BOOKS, learnableMagicSkillDialogue.get(guildType),
                            learnableAdditionalSkillDialogue.get(guildType));
                } else {
                    yield List.of(DialogueId.DIALOGUE_GUILD_BUY_BOOKS, learnableMagicSkillDialogue.get(guildType));
                }
            }
            default -> List.of();
        };
    }

    @Override
    public void houseScreenClick() {
        if (!checkIfPlayerCanInteract()) {
            pAudioPlayer.playUISound(SoundId.SOUND_error);
            return;
        }

        int slot = hoveredSlot(mouse.position());
        if (slot < 0)
            return;

        Item boughtItem = spellBooks()[slot];
        float fPriceMultiplier = houseTable.get(houseId()).fPriceMultiplier;
        int uPriceItemService = PriceCalculator.itemBuyingPriceForPlayer(pParty.activeCharacter(),
                boughtItem.GetValue(), fPriceMultiplier);

        if (pParty.GetGold() < uPriceItemService) {
            playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_GENERAL_NOT_ENOUGH_GOLD);
            engine._statusBar.setEvent(LstrId.LSTR_YOU_DONT_HAVE_ENOUGH_GOLD);
            return;
        }

        Optional<Vec2i> pos = pParty.activeCharacter().inventory.findSpace(boughtItem);
        if (pos.isPresent()) {
            boughtItem.SetIdentified();
            pParty.activeCharacter().inventory.add(pos.get(), boughtItem);
            _transactionPerformed = true;
            pParty.TakeGold(uPriceItemService);
            boughtItem.Reset();
            pParty.activeCharacter().playReaction(SpeechId.SPEECH_ITEM_BUY);
            return;
        }

        pParty.activeCharacter().playReaction(SpeechId.SPEECH_NO_ROOM);
        engine._statusBar.setEvent(LstrId.LSTR_PACK_IS_FULL);
    }

    /**
     * @offset 0x4BC8D5
     */
    protected void generateSpellBooksForGuild() {
        HouseType guildType = buildingType();

        // Combined guilds exist only in MM6/MM8 and need to be processed separately
        assert guildType.value() >= HouseType.HOUSE_TYPE_FIRE_GUILD.value()
                && guildType.value() <= HouseType.HOUSE_TYPE_DARK_GUILD.value();

        MagicSchool schoolType = guildSpellsSchool.get(guildType);
        Mastery maxMastery = guildSpellsMastery.get(houseId());
        Segment<ItemId> spellbooksForGuild = ItemEnumFunctions.spellbooksForSchool(schoolType, maxMastery);

        for (int i = 0; i < itemAmountInShop.get(guildType); ++i) {
            ItemId pItemNum = grng.randomSample(spellbooksForGuild);

            if (pItemNum == ItemId.ITEM_SPELLBOOK_DIVINE_INTERVENTION
                    && !pParty._questBits.test(QuestBit.QBIT_DIVINE_INTERVENTION_RETRIEVED))
                pItemNum = ItemId.ITEM_SPELLBOOK_SUNRAY;

            Item itemSpellbook = spellBooks()[i];
            itemSpellbook.Reset();
            itemSpellbook.itemId = pItemNum;
            itemSpellbook.SetIdentified();

            shop_ui_items_in_store[i] = assets.getIcon(pItemTable.items.get(pItemNum).iconName);
        }
    }
}
