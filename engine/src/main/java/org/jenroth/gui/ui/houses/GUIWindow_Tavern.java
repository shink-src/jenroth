package org.jenroth.gui.ui.houses;

import static org.jenroth.arcomage.Arcomage.pArcomageGame;
import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.data.HouseEnumFunctions.arcomageTopicForTavern;
import static org.jenroth.engine.tables.HouseTable.houseTable;
import static org.jenroth.engine.tables.NPCStats.pNPCTopics;
import static org.jenroth.gui.ui.UIHouses.*;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.media.MPlayer.pMediaPlayer;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.engine.LstrId;
import org.jenroth.engine.PriceCalculator;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.GUIDialogues;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.ui.GUIWindow_House;
import org.jenroth.gui.ui.HouseSoundType;
import org.jenroth.library.geometry.Recti;

public class GUIWindow_Tavern extends GUIWindow_House {
    public GUIWindow_Tavern(HouseId houseId) {
        super(houseId);
    }

    private void mainDialogue() {
        if (!checkIfPlayerCanInteract())
            return;

        int pPriceRoom = PriceCalculator.tavernRoomCostForPlayer(pParty.activeCharacter(), houseTable.get(houseId()));
        int pPriceFood = PriceCalculator.tavernFoodCostForPlayer(pParty.activeCharacter(), houseTable.get(houseId()));
        int foodNum = (int) houseTable.get(houseId()).fPriceMultiplier;

        List<String> optionsText = new ArrayList<>(List.of(
                localization.format(LstrId.LSTR_RENT_ROOM_FOR_D_GOLD, pPriceRoom),
                localization.format(LstrId.LSTR_FILL_PACKS_TO_D_DAYS_FOR_D_GOLD, foodNum, pPriceFood),
                localization.str(LstrId.LSTR_LEARN_SKILLS)));

        if (!houseId().equals(HouseId.HOUSE_TAVERN_EMERALD_ISLAND))
            optionsText.add(localization.str(LstrId.LSTR_PLAY_ARCOMAGE));

        drawOptions(optionsText, colorTable.PaleCanary);
    }

    private void arcomageMainDialogue() {
        if (!checkIfPlayerCanInteract())
            return;

        List<String> optionsText = new ArrayList<>(List.of(localization.str(LstrId.LSTR_RULES),
                localization.str(LstrId.LSTR_VICTORY_CONDITIONS)));
        if (pParty.hasItem(ItemId.ITEM_QUEST_ARCOMAGE_DECK))
            optionsText.add(localization.str(LstrId.LSTR_PLAY));

        drawOptions(optionsText, colorTable.PaleCanary);
    }

    private void arcomageRulesDialogue() {
        DrawDialoguePanel(pNPCTopics[354].pText);
    }

    private void arcomageVictoryCondDialogue() {
        DrawDialoguePanel(pNPCTopics[arcomageTopicForTavern(houseId())].pText);
    }

    private void arcomageResultDialogue() {
        Recti dialog_window = frameRect.withX(SIDE_TEXT_BOX_POS_X).withW(SIDE_TEXT_BOX_WIDTH);

        if (!pParty.hasItem(ItemId.ITEM_QUEST_ARCOMAGE_DECK)) {
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
            return;
        }

        if (pArcomageGame._gameInProgress)
            return;
        String pText;
        if (pArcomageGame._gameWinner != 0) {
            if (pArcomageGame._gameWinner == 1) {
                pText = localization.str(LstrId.LSTR_YOU_WON);
            } else {
                pText = localization.str(LstrId.LSTR_YOU_LOST);
            }
        } else {
            pText = localization.str(LstrId.LSTR_A_TIE);
        }
        int vertMargin = (SIDE_TEXT_BOX_BODY_TEXT_HEIGHT - assets.pFontArrus.CalcTextHeight(pText, dialog_window.w(), 0))
                / 2 + SIDE_TEXT_BOX_BODY_TEXT_OFFSET;
        DrawTitleText(assets.pFontArrus, 0, vertMargin, colorTable.PaleCanary, pText, 3, dialog_window);
    }

    private void restDialogue() {
        int pPriceRoom = PriceCalculator.tavernRoomCostForPlayer(pParty.activeCharacter(), houseTable.get(houseId()));

        if (pParty.GetGold() >= pPriceRoom) {
            pParty.TakeGold(pPriceRoom);
            playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_TAVERN_RENT_ROOM);
            _currentDialogue = DialogueId.DIALOGUE_NULL;
            houseDialogueGoBack();
            playHouseGoodbyeSpeech();
            pMediaPlayer.Unload();

            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_RentRoom, houseId().value(), 1);
            return;
        }
        engine._statusBar.setEvent(LstrId.LSTR_YOU_DONT_HAVE_ENOUGH_GOLD);
        playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_TAVERN_NOT_ENOUGH_GOLD);
        engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
    }

    private void buyFoodDialogue() {
        int pPriceFood = PriceCalculator.tavernFoodCostForPlayer(pParty.activeCharacter(), houseTable.get(houseId()));

        if ((double) pParty.GetFood() >= houseTable.get(houseId()).fPriceMultiplier) {
            engine._statusBar.setEvent(LstrId.LSTR_YOUR_PACKS_ARE_ALREADY_FULL);
            if (pParty.hasActiveCharacter())
                pParty.activeCharacter().playReaction(SpeechId.SPEECH_PACKS_FULL);
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
            return;
        }
        if (pParty.GetGold() >= pPriceFood) {
            pParty.TakeGold(pPriceFood);
            pParty.SetFood((int) houseTable.get(houseId()).fPriceMultiplier);
            playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_TAVERN_BUY_FOOD);
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
            return;
        }
        engine._statusBar.setEvent(LstrId.LSTR_YOU_DONT_HAVE_ENOUGH_GOLD);
        playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_TAVERN_NOT_ENOUGH_GOLD);
        engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
    }

    @Override
    public void houseDialogueOptionSelected(DialogueId option) {
        _currentDialogue = option;
        if (option == DialogueId.DIALOGUE_TAVERN_ARCOMAGE_RESULT) {
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_PlayArcomage, 0, 0);
        } else if (GUIDialogues.IsSkillLearningDialogue(option)) {
            learnSelectedSkill(GUIDialogues.GetLearningDialogueSkill(option));
        }
    }

    @Override
    public void houseSpecificDialogue() {
        // TODO(pskelton): check this behaviour
        if (!pParty.hasActiveCharacter()) // avoid nzi
            pParty.setActiveToFirstCanAct();

        switch (_currentDialogue) {
            case DIALOGUE_MAIN -> mainDialogue();
            case DIALOGUE_TAVERN_ARCOMAGE_MAIN -> arcomageMainDialogue();
            case DIALOGUE_TAVERN_ARCOMAGE_RULES -> arcomageRulesDialogue();
            case DIALOGUE_TAVERN_ARCOMAGE_VICTORY_CONDITIONS -> arcomageVictoryCondDialogue();
            case DIALOGUE_TAVERN_ARCOMAGE_RESULT -> arcomageResultDialogue();
            case DIALOGUE_TAVERN_REST -> restDialogue();
            case DIALOGUE_TAVERN_BUY_FOOD -> buyFoodDialogue();
            case DIALOGUE_LEARN_SKILLS -> learnSkillsDialogue(colorTable.PaleCanary);
            default -> engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
        }
    }

    @Override
    public List<DialogueId> listDialogueOptions() {
        return switch (_currentDialogue) {
            case DIALOGUE_MAIN -> {
                if (houseId().equals(HouseId.HOUSE_TAVERN_EMERALD_ISLAND)) {
                    yield List.of(DialogueId.DIALOGUE_TAVERN_REST, DialogueId.DIALOGUE_TAVERN_BUY_FOOD,
                            DialogueId.DIALOGUE_LEARN_SKILLS);
                } else {
                    yield List.of(DialogueId.DIALOGUE_TAVERN_REST, DialogueId.DIALOGUE_TAVERN_BUY_FOOD,
                            DialogueId.DIALOGUE_LEARN_SKILLS, DialogueId.DIALOGUE_TAVERN_ARCOMAGE_MAIN);
                }
            }
            case DIALOGUE_LEARN_SKILLS -> List.of(DialogueId.DIALOGUE_LEARN_STEALING,
                    DialogueId.DIALOGUE_LEARN_TRAP_DISARM, DialogueId.DIALOGUE_LEARN_PERCEPTION);
            case DIALOGUE_TAVERN_ARCOMAGE_MAIN -> {
                if (pParty.hasItem(ItemId.ITEM_QUEST_ARCOMAGE_DECK)) {
                    yield List.of(DialogueId.DIALOGUE_TAVERN_ARCOMAGE_RULES,
                            DialogueId.DIALOGUE_TAVERN_ARCOMAGE_VICTORY_CONDITIONS,
                            DialogueId.DIALOGUE_TAVERN_ARCOMAGE_RESULT);
                } else {
                    yield List.of(DialogueId.DIALOGUE_TAVERN_ARCOMAGE_RULES,
                            DialogueId.DIALOGUE_TAVERN_ARCOMAGE_VICTORY_CONDITIONS);
                }
            }
            default -> List.of();
        };
    }

    @Override
    public void updateDialogueOnEscape() {
        if (GUIDialogues.IsSkillLearningDialogue(_currentDialogue)) {
            _currentDialogue = DialogueId.DIALOGUE_LEARN_SKILLS;
            return;
        }
        if (_currentDialogue == DialogueId.DIALOGUE_TAVERN_ARCOMAGE_RULES
                || _currentDialogue == DialogueId.DIALOGUE_TAVERN_ARCOMAGE_VICTORY_CONDITIONS
                || _currentDialogue == DialogueId.DIALOGUE_TAVERN_ARCOMAGE_RESULT) {
            _currentDialogue = DialogueId.DIALOGUE_TAVERN_ARCOMAGE_MAIN;
            return;
        }
        if (_currentDialogue == DialogueId.DIALOGUE_MAIN) {
            _currentDialogue = DialogueId.DIALOGUE_NULL;
            return;
        }
        _currentDialogue = DialogueId.DIALOGUE_MAIN;
    }
}
