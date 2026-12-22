package org.jenroth.gui.ui.houses;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.gui.ui.UIHouses.*;
import static org.jenroth.library.color.ColorTable.colorTable;

import java.util.List;

import org.jenroth.engine.LstrId;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.gui.DialogueId;
import org.jenroth.io.TextInputType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.io.WindowInputStatus;
import org.jenroth.gui.ui.GUIWindow_House;
import org.jenroth.gui.ui.HouseSoundType;
import org.jenroth.library.geometry.Recti;
import org.jenroth.utility.string.Format;

public class GUIWindow_Bank extends GUIWindow_House {
    public GUIWindow_Bank(HouseId houseId) {
        super(houseId);
    }

    private Recti sideTextBox() {
        return frameRect.withX(SIDE_TEXT_BOX_POS_X).withW(SIDE_TEXT_BOX_WIDTH);
    }

    private void drawBalance(Recti bankWindow, int y) {
        DrawTitleText(assets.pFontArrus, 0, y, colorTable.PaleCanary,
                Format.format("{}: {}", localization.str(LstrId.LSTR_BALANCE), pParty.uNumGoldInBank), 3, bankWindow);
    }

    private void mainDialogue() {
        List<String> optionsText = List.of(localization.str(LstrId.LSTR_DEPOSIT),
                localization.str(LstrId.LSTR_WITHDRAW));
        drawBalance(sideTextBox(), 220);

        drawOptions(optionsText, colorTable.PaleCanary, 146, true);
    }

    private void drawAmountPrompt(Recti bankWindow, LstrId action) {
        DrawTitleText(assets.pFontArrus, 0, 146, colorTable.PaleCanary,
                Format.format("{}\n{}", localization.str(action), localization.str(LstrId.LSTR_HOW_MUCH)), 3,
                bankWindow);
        DrawTitleText(assets.pFontArrus, 0, 186, colorTable.White, deps.GetTextInput(), 3, bankWindow);
        DrawFlashingInputCursor(assets.pFontArrus.GetLineWidth(deps.GetTextInput()) / 2 + 80, 185, assets.pFontArrus,
                bankWindow);
    }

    private void putGoldDialogue() {
        Recti bankWindow = sideTextBox();
        drawBalance(bankWindow, 220);

        if (keyboard_input_status == WindowInputStatus.WINDOW_INPUT_IN_PROGRESS) {
            drawAmountPrompt(bankWindow, LstrId.LSTR_DEPOSIT);
            return;
        }
        if (keyboard_input_status == WindowInputStatus.WINDOW_INPUT_CONFIRMED) {
            int sum = parseAmount(deps.GetTextInput());
            if (sum <= 0) {
                engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
                return;
            }

            int party_gold = pParty.GetGold();
            if (sum > party_gold) {
                playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_GENERAL_NOT_ENOUGH_GOLD);
                sum = party_gold;
            }

            if (sum > 0) {
                pParty.TakeGold(sum);
                pParty.AddBankGold(sum);
                _transactionPerformed = true;
                if (pParty.hasActiveCharacter())
                    pParty.activeCharacter().playReaction(SpeechId.SPEECH_BANK_DEPOSIT);
            }
        }
        keyboard_input_status = WindowInputStatus.WINDOW_INPUT_NONE;
        engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
    }

    private void getGoldDialogue() {
        Recti bankWindow = sideTextBox();
        drawBalance(bankWindow, 220);

        if (keyboard_input_status == WindowInputStatus.WINDOW_INPUT_IN_PROGRESS) {
            drawAmountPrompt(bankWindow, LstrId.LSTR_WITHDRAW);
            return;
        } else if (keyboard_input_status == WindowInputStatus.WINDOW_INPUT_CONFIRMED) {
            keyboard_input_status = WindowInputStatus.WINDOW_INPUT_NONE;
            int sum = parseAmount(deps.GetTextInput());
            if (sum <= 0) {
                engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
                return;
            }

            int bank_gold = pParty.GetBankGold();
            if (sum > bank_gold) {
                playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_GENERAL_NOT_ENOUGH_GOLD);
                sum = bank_gold;
            }

            if (sum > 0) {
                _transactionPerformed = true;
                pParty.TakeBankGold(sum);
                pParty.AddGold(sum);
            }
        }
        keyboard_input_status = WindowInputStatus.WINDOW_INPUT_NONE;
        engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
    }

    @Override
    public void houseDialogueOptionSelected(DialogueId option) {
        _currentDialogue = option;
        if (option == DialogueId.DIALOGUE_BANK_PUT_GOLD || option == DialogueId.DIALOGUE_BANK_GET_GOLD)
            deps.StartTextInput(TextInputType.TEXT_INPUT_NUMBER, 10, this);
    }

    @Override
    public void houseSpecificDialogue() {
        switch (_currentDialogue) {
            case DIALOGUE_MAIN -> mainDialogue();
            case DIALOGUE_BANK_PUT_GOLD -> putGoldDialogue();
            case DIALOGUE_BANK_GET_GOLD -> getGoldDialogue();
            default -> {}
        }
    }

    @Override
    public List<DialogueId> listDialogueOptions() {
        return switch (_currentDialogue) {
            case DIALOGUE_MAIN -> List.of(DialogueId.DIALOGUE_BANK_PUT_GOLD, DialogueId.DIALOGUE_BANK_GET_GOLD);
            default -> List.of();
        };
    }

    @Override
    public void playHouseGoodbyeSpeech() {
        if (_transactionPerformed)
            playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_BANK_GOODBYE);
    }

    static int parseAmount(String text) {
        int i = 0;
        while (i < text.length() && Character.isWhitespace(text.charAt(i)))
            i++;
        boolean negative = i < text.length() && text.charAt(i) == '-';
        if (i < text.length() && (text.charAt(i) == '-' || text.charAt(i) == '+'))
            i++;
        long result = 0;
        while (i < text.length() && text.charAt(i) >= '0' && text.charAt(i) <= '9' && result <= Integer.MAX_VALUE)
            result = result * 10 + text.charAt(i++) - '0';
        result = Math.min(result, Integer.MAX_VALUE);
        return (int) (negative ? -result : result);
    }
}
