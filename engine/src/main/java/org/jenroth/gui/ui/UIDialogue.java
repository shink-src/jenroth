package org.jenroth.gui.ui;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7Data.dialogue_show_profession_details;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.objects.NPC.getNPCData;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;
import static org.jenroth.gui.GUIButton.pBtn_ExitCancel;
import static org.jenroth.gui.GUIWindow.pDialogueWindow;
import static org.jenroth.gui.ui.UIHouses.currentHouseNpc;
import static org.jenroth.gui.ui.UIHouses.houseNpcs;

import java.util.List;

import org.jenroth.engine.LstrId;
import org.jenroth.engine.PartyAlignment;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.NPCStats;
import org.jenroth.engine.tables.NpcFlag;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.UIMessageType;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.string.Format;

public final class UIDialogue {
    private UIDialogue() {
    }

    public static int speakingNpcId = 0;
    public static Actor currentSpeakingActor = null;

    public static GraphicsImage dialogueBackground(PartyAlignment alignment) {
        return assets.getIcon(switch (alignment) {
            case PartyAlignment_Good -> "evt02-b";
            case PartyAlignment_Neutral -> "evt02";
            case PartyAlignment_Evil -> "evt02-c";
        });
    }

    public static void initializeNPCDialogue(int npcId, boolean bPlayerSaysHello) {
        initializeNPCDialogue(npcId, bPlayerSaysHello, null);
    }

    public static void initializeNPCDialogue(int npcId, boolean bPlayerSaysHello, Actor actor) {
        NPCStats.dword_AE336C_LastMispronouncedNameFirstLetter = -1;
        gameTimer.setPaused(true);
        animTimer.setPaused(true);
        speakingNpcId = npcId;
        currentSpeakingActor = actor;
        NPCData pNPCInfo = getNPCData(npcId);
        if (!pNPCInfo.flags.has(NpcFlag.NPC_GREETED_SECOND)) {
            if (pNPCInfo.flags.has(NpcFlag.NPC_GREETED_FIRST)) {
                pNPCInfo.flags = pNPCInfo.flags.without(NpcFlag.NPC_GREETED_FIRST).with(NpcFlag.NPC_GREETED_SECOND);
            } else {
                pNPCInfo.flags = pNPCInfo.flags.with(NpcFlag.NPC_GREETED_FIRST);
            }
        }

        currentHouseNpc = 0;

        UIHouses.HouseNpcDesc desc = new UIHouses.HouseNpcDesc();
        desc.type = UIHouses.HouseNpcType.HOUSE_NPC;
        desc.label = localization.format(LstrId.LSTR_CONVERSE_WITH_S, pNPCInfo.name);
        desc.icon = assets.getIcon(Format.format("npc{:03}", pNPCInfo.portraitId));
        desc.npc = pNPCInfo;

        houseNpcs.add(desc);

        pDialogueWindow = GUIWindow.replace(pDialogueWindow,
                new GUIWindowDialogue(GUIWindowDialogue.DialogWindowType.DIALOG_WINDOW_FULL));

        if (bPlayerSaysHello && pParty.hasActiveCharacter() && !pNPCInfo.hired()) {
            if (pParty.uCurrentHour < 5 || pParty.uCurrentHour > 21) {
                pParty.activeCharacter().playReaction(SpeechId.SPEECH_GOOD_EVENING);
            } else {
                pParty.activeCharacter().playReaction(SpeechId.SPEECH_GOOD_DAY);
            }
        }
    }

    public static void buildHireableNpcDialogue() {
        pDialogueWindow = GUIWindow.replace(pDialogueWindow,
                new GUIWindowDialogue(GUIWindowDialogue.DialogWindowType.DIALOG_WINDOW_HIRE_FIRE_SHORT));
    }

    public static void selectNPCDialogueOption(DialogueId option) {
        NPCData speakingNPC = getNPCData(speakingNpcId);

        ((GUIWindowDialogue) pDialogueWindow).setDisplayedDialogueType(option);

        if (speakingNPC.flags.isEmpty())
            speakingNPC.flags = speakingNPC.flags.with(NpcFlag.NPC_GREETED_FIRST);

        if (option.value() >= DialogueId.DIALOGUE_SCRIPTED_LINE_1.value()
                && option.value() <= DialogueId.DIALOGUE_SCRIPTED_LINE_6.value()) {
            DialogueId newTopic = NPCTopics.handleScriptedNPCTopicSelection(option, speakingNPC);

            if (newTopic != DialogueId.DIALOGUE_MAIN) {
                List<DialogueId> topics = NPCTopics.listNPCDialogueOptions(newTopic);
                ((GUIWindowDialogue) pDialogueWindow).setDisplayedDialogueType(newTopic);
                pDialogueWindow.deleteButtons();
                pBtn_ExitCancel = pDialogueWindow.createButton("NpcDialogue_Exit", new Vec2i(471, 445),
                        new Sizei(0xA9, 0x23), ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_Escape, 0,
                        InputAction.INPUT_ACTION_INVALID, localization.str(LstrId.LSTR_EXIT_DIALOGUE),
                        GUIWindow.ui_exit_cancel_button_background);

                for (int i = 0; i < topics.size(); i++) {
                    pDialogueWindow.createButton(Format.format("NpcDialogue_Option{}", i), new Vec2i(480, 160 + i * 30),
                            new Sizei(140, 30), ButtonType.BUTTON_TYPE_NORMAL, 0,
                            UIMessageType.UIMSG_SelectNPCDialogueOption, topics.get(i).value(),
                            InputAction.INPUT_ACTION_INVALID, "");
                }
                pDialogueWindow.setKeyboardControlGroup(topics.size(), false, 0, 1);

                pDialogueWindow.createCharacterButtons();
            }
            return;
        }

        if (option == DialogueId.DIALOGUE_13_hiring_related) {
            if (!speakingNPC.hired()) {
                buildHireableNpcDialogue();
                dialogue_show_profession_details = 0;
            } else {
                for (int i = 0; i < pNPCStats.uNumNewNPCs; ++i)
                    if (pNPCStats.pNPCData[i].hired() && speakingNPC.name.equals(pNPCStats.pNPCData[i].name))
                        pNPCStats.pNPCData[i].flags = pNPCStats.pNPCData[i].flags.without(NpcFlag.NPC_HIRED);
                // TODO(captainurist): #unicode this is not ascii
                if (Ascii.noCaseEquals(pParty.pHirelings[0].name, speakingNPC.name)) {
                    pParty.pHirelings[0] = new NPCData();
                } else if (Ascii.noCaseEquals(pParty.pHirelings[1].name, speakingNPC.name)) {
                    pParty.pHirelings[1] = new NPCData();
                }
                pParty.hirelingScrollPosition = 0;
                pParty.countHirelings();
                engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
            }
            return;
        }

        NPCTopics.selectSpecialNPCTopicSelection(option, speakingNPC);

        if (option == DialogueId.DIALOGUE_HIRE_FIRE && speakingNPC.hired() && currentSpeakingActor != null
                && currentSpeakingActor.npcId >= 0)
            currentSpeakingActor.aiState = AIState.Removed;
    }
}
