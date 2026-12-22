package org.jenroth.gui.ui.houses;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.data.AwardId.AWARD_INVALID;
import static org.jenroth.engine.tables.NPCStats.pNPCTopics;
import static org.jenroth.gui.GUIWindow.pDialogueWindow;
import static org.jenroth.gui.ui.UIHouses.*;
import static org.jenroth.library.color.ColorTable.colorTable;

import java.util.Arrays;

import org.jenroth.engine.data.AwardId;
import org.jenroth.engine.data.HouseId;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.ui.GUIWindow_House;
import org.jenroth.library.geometry.Recti;

public class GUIWindow_MercenaryGuild extends GUIWindow_House {
    public static final AwardId[] word_4F0754 = new AwardId[49];

    static {
        Arrays.fill(word_4F0754, AWARD_INVALID);
    }

    public GUIWindow_MercenaryGuild(HouseId houseId) {
        super(houseId);
    }

    @Override
    public void houseSpecificDialogue() {
        Recti dialog_window = frameRect.withX(SIDE_TEXT_BOX_POS_X).withW(SIDE_TEXT_BOX_WIDTH);

        if (_currentDialogue == DialogueId.DIALOGUE_MAIN) {
            int index = 2 * houseId().value();
            AwardId membership = index < word_4F0754.length ? word_4F0754[index] : AWARD_INVALID;
            if (membership.equals(AWARD_INVALID)
                    || !pParty.activeCharacter()._achievedAwardsBits.test(membership)) {
                // 171 looks like Mercenary Stronghold message from NPCNews.txt in MM6
                String text = pNPCTopics[171].pText;
                int pTextHeight = assets.pFontArrus.CalcTextHeight(text, dialog_window.w(), 0);
                DrawTitleText(assets.pFontArrus, 0, (212 - pTextHeight) / 2 + 101, colorTable.PaleCanary, text, 3,
                        dialog_window);
                pDialogueWindow.pNumPresenceButton = 0;
                return;
            }
            learnSkillsDialogue(colorTable.PaleCanary);
            return;
        }

        if (checkIfPlayerCanInteract()) {
            // TODO(captainurist): #mm6 the training purchase here is MM6 legacy and was never reversed.
            assert false : "what type of house that even is?";
        }
        engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
    }

    @Override
    public void houseDialogueOptionSelected(DialogueId option) {
        _currentDialogue = option;
    }
}
