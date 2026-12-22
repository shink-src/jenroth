package org.jenroth.gui.ui.houses;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7_data.current_npc_text;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.objects.MonsterEnumFunctions.allMonsters;
import static org.jenroth.engine.objects.MonsterEnumFunctions.isBountyHuntable;
import static org.jenroth.engine.objects.MonsterEnumFunctions.monsterTypeForMonsterId;
import static org.jenroth.engine.objects.MonsterStats.pMonsterStats;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.tables.NPCStats.pNPCTopics;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.gui.ui.UIHouses.*;
import static org.jenroth.library.color.ColorTable.colorTable;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.core.time.Time;
import org.jenroth.engine.GoldReceivePolicy;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.data.AwardId;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.objects.MonsterId;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.gui.DialogueId;
import org.jenroth.io.TextInputType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.io.WindowInputStatus;
import org.jenroth.gui.ui.GUIWindow_House;
import org.jenroth.gui.ui.HouseSoundType;
import org.jenroth.library.geometry.Recti;
import org.jenroth.utility.string.Format;

public class GUIWindow_TownHall extends GUIWindow_House {
    private String _bountyHuntText = "";
    private MonsterId _bountyHuntMonsterId = MonsterId.MONSTER_INVALID;

    public GUIWindow_TownHall(HouseId houseId) {
        super(houseId);
    }

    private Recti sideTextBox() {
        return frameRect.withX(SIDE_TEXT_BOX_POS_X).withW(SIDE_TEXT_BOX_WIDTH);
    }

    private void drawFine(Recti townHallWindow) {
        DrawTitleText(assets.pFontArrus, 0, 260, colorTable.PaleCanary,
                Format.format("{}: {}", localization.str(LstrId.LSTR_CURRENT_FINE), pParty.uFine), 3, townHallWindow);
    }

    private void mainDialogue() {
        List<String> optionsText = new ArrayList<>();
        optionsText.add(localization.str(LstrId.LSTR_BOUNTY_HUNT));
        drawFine(sideTextBox());
        if (pParty.uFine > 0)
            optionsText.add(localization.str(LstrId.LSTR_PAY_FINE));

        drawOptions(optionsText, colorTable.PaleCanary, 170, true);
    }

    private void bountyHuntDialogue() {
        drawFine(sideTextBox());

        current_npc_text = bountyHuntingText();
        DrawDialoguePanel(current_npc_text);
    }

    private void payFineDialogue() {
        Recti townHallWindow = sideTextBox();
        drawFine(townHallWindow);

        if (keyboard_input_status == WindowInputStatus.WINDOW_INPUT_IN_PROGRESS) {
            DrawTitleText(assets.pFontArrus, 0, 146, colorTable.PaleCanary, Format.format("{}\n{}",
                    localization.str(LstrId.LSTR_PAY), localization.str(LstrId.LSTR_HOW_MUCH)), 3, townHallWindow);
            DrawTitleText(assets.pFontArrus, 0, 186, colorTable.White, deps.GetTextInput(), 3, townHallWindow);
            DrawFlashingInputCursor(assets.pFontArrus.GetLineWidth(deps.GetTextInput()) / 2 + 80, 185,
                    assets.pFontArrus, townHallWindow);
            return;
        } else if (keyboard_input_status == WindowInputStatus.WINDOW_INPUT_CONFIRMED) {
            int sum = GUIWindow_Bank.parseAmount(deps.GetTextInput());
            if (sum > 0) {
                int party_gold = pParty.GetGold();
                if (sum > party_gold) {
                    // TODO(Nik-RE-dev): game resources does not contain such sounds for town halls
                    playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_GENERAL_NOT_ENOUGH_GOLD);
                    sum = party_gold;
                }

                if (sum > 0) {
                    int required_sum = pParty.GetFine();
                    if (sum > required_sum)
                        sum = required_sum;

                    pParty.TakeGold(sum);
                    pParty.TakeFine(sum);
                    if (pParty.hasActiveCharacter())
                        pParty.activeCharacter().playReaction(SpeechId.SPEECH_BANK_DEPOSIT);
                }
            }
        }
        keyboard_input_status = WindowInputStatus.WINDOW_INPUT_NONE;
        engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
    }

    @Override
    public void houseSpecificDialogue() {
        switch (_currentDialogue) {
            case DIALOGUE_MAIN -> mainDialogue();
            case DIALOGUE_TOWNHALL_BOUNTY_HUNT -> bountyHuntDialogue();
            case DIALOGUE_TOWNHALL_PAY_FINE -> payFineDialogue();
            default -> {}
        }
    }

    @Override
    public void houseDialogueOptionSelected(DialogueId option) {
        _currentDialogue = option;
        if (option == DialogueId.DIALOGUE_TOWNHALL_BOUNTY_HUNT) {
            bountyHuntingDialogueOptionClicked();
        } else if (option == DialogueId.DIALOGUE_TOWNHALL_PAY_FINE) {
            deps.StartTextInput(TextInputType.TEXT_INPUT_NUMBER, 10, this);
        }
    }

    @Override
    public List<DialogueId> listDialogueOptions() {
        return switch (_currentDialogue) {
            case DIALOGUE_MAIN -> pParty.uFine != 0
                    ? List.of(DialogueId.DIALOGUE_TOWNHALL_BOUNTY_HUNT, DialogueId.DIALOGUE_TOWNHALL_PAY_FINE)
                    : List.of(DialogueId.DIALOGUE_TOWNHALL_BOUNTY_HUNT);
            default -> List.of();
        };
    }

    public static MonsterId randomMonsterForHunting(HouseId townhall) {
        while (true) {
            MonsterId result = grng.randomSample(allMonsters());
            if (isBountyHuntable(monsterTypeForMonsterId(result), townhall))
                return result;
        }
    }

    private void bountyHuntingDialogueOptionClicked() {
        HouseId house = houseId();

        // Generate new bounty
        if (pParty.PartyTimes.bountyHuntNextGenTime.get(house).compareTo(pParty.GetPlayingTime()) < 0) {
            pParty.monster_for_hunting_killed.set(house, false);
            pParty.PartyTimes.bountyHuntNextGenTime.set(house,
                    Time.fromMonths(pParty.GetPlayingTime().toMonths() + 1));
            pParty.monster_id_for_hunting.set(house, randomMonsterForHunting(house));
        }

        _bountyHuntMonsterId = pParty.monster_id_for_hunting.get(house);

        if (!pParty.monster_for_hunting_killed.get(house)) {
            if (pParty.monster_id_for_hunting.get(house) != MonsterId.MONSTER_INVALID) {
                _bountyHuntText = pNPCTopics[351].pText; // "This month's bounty is on a %s..."
            } else {
                _bountyHuntText = pNPCTopics[353].pText; // "Someone has already claimed the bounty this month..."
            }
        } else {
            // Get prize
            if (pParty.monster_id_for_hunting.get(house) != MonsterId.MONSTER_INVALID) {
                int bounty = 100 * pMonsterStats.infos.get(pParty.monster_id_for_hunting.get(house)).level;

                pParty.partyFindsGold(bounty, GoldReceivePolicy.GOLD_RECEIVE_SHARE);
                for (OeCharacter player : pParty.pCharacters)
                    player.giveAward(AwardId.AWARD_BOUNTIES_COLLECTED);
                pParty.uNumBountiesCollected += bounty;
                pParty.monster_id_for_hunting.set(house, MonsterId.MONSTER_INVALID);
                pParty.monster_for_hunting_killed.set(house, false);
            }

            // "Congratulations on defeating the %s! Here is the %lu gold reward..."
            _bountyHuntText = pNPCTopics[352].pText;
        }
    }

    private String bountyHuntingText() {
        assert !_bountyHuntText.isEmpty();

        // This happens when you claim a bounty and revisit the town hall the same month.
        // Assumes _bountyHuntText is already containing the "someone has already" text (pNPCTopics[353]).
        if (_bountyHuntMonsterId == MonsterId.MONSTER_INVALID)
            return _bountyHuntText;

        String name = Format.format("{::}{}{::}", colorTable.PaleCanary.tag(),
                pMonsterStats.infos.get(_bountyHuntMonsterId).name, colorTable.White.tag());
        return Format.sprintf(_bountyHuntText, name, 100 * pMonsterStats.infos.get(_bountyHuntMonsterId).level);
    }
}
