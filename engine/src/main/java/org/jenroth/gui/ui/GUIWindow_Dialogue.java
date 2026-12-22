package org.jenroth.gui.ui;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7_data.branchless_dialogue_str;
import static org.jenroth.engine.Mm7_data.current_npc_text;
import static org.jenroth.engine.Mm7_data.dialogue_show_profession_details;
import static org.jenroth.engine.Mm7_data.pNPCPortraits_x;
import static org.jenroth.engine.Mm7_data.pNPCPortraits_y;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.NPC.getNPCData;
import static org.jenroth.engine.objects.NPC.getNPCType;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;
import static org.jenroth.gui.GUIButton.pBtn_ExitCancel;
import static org.jenroth.gui.GUIWindow.current_screen_type;
import static org.jenroth.gui.GUIWindow.game_ui_right_panel_frame;
import static org.jenroth.gui.GUIWindow.pDialogueWindow;
import static org.jenroth.gui.GUIWindow.prev_screen_type;
import static org.jenroth.gui.GUIWindow.ui_exit_cancel_button_background;
import static org.jenroth.gui.GUIWindow.ui_game_dialogue_npc_name_color;
import static org.jenroth.gui.GUIWindow.ui_game_dialogue_option_highlight_color;
import static org.jenroth.gui.GUIWindow.ui_game_dialogue_option_normal_color;
import static org.jenroth.gui.ui.UIDialogue.currentSpeakingActor;
import static org.jenroth.gui.ui.UIDialogue.speakingNpcId;
import static org.jenroth.gui.ui.UIGame.game_ui_evtnpc;
import static org.jenroth.gui.ui.UIHouses.SIDE_TEXT_BOX_BODY_TEXT_HEIGHT;
import static org.jenroth.gui.ui.UIHouses.SIDE_TEXT_BOX_BODY_TEXT_OFFSET;
import static org.jenroth.gui.ui.UIHouses.SIDE_TEXT_BOX_MAX_SPACING;
import static org.jenroth.gui.ui.UIHouses.SIDE_TEXT_BOX_POS_X;
import static org.jenroth.gui.ui.UIHouses.SIDE_TEXT_BOX_POS_Y;
import static org.jenroth.gui.ui.UIHouses.SIDE_TEXT_BOX_WIDTH;
import static org.jenroth.gui.ui.UIHouses.houseNpcs;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.engine.ArenaState;
import org.jenroth.engine.Localization;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.NpcProfession;
import org.jenroth.engine.objects.NpcType;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.NpcFlag;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.string.Format;

public class GUIWindow_Dialogue extends GUIWindow {
    public enum DialogWindowType {
        /** This one doesn't seem to be used on MM7, only creates the profession details and hire/fire topics. */
        DIALOG_WINDOW_HIRE_FIRE_SHORT,

        /** Creates all appropriate dialog options, including scripted ones. */
        DIALOG_WINDOW_FULL,
    }

    protected DialogueId _displayedDialogue = DialogueId.DIALOGUE_MAIN;
    protected GraphicsImage _dialogueBackground;

    public GUIWindow_Dialogue(DialogWindowType type) {
        super(WindowType.WINDOW_DIALOGUE, new Vec2i(0, 0), render.GetRenderDimensions());
        prev_screen_type = current_screen_type;
        current_screen_type = ScreenType.SCREEN_NPC_DIALOGUE;
        _dialogueBackground = UIDialogue.dialogueBackground(pParty.alignment);
        pBtn_ExitCancel = CreateButton("NpcDialogue_Exit", new Vec2i(0x1D7, 0x1BD), new Sizei(0xA9, 0x23),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_Escape, 0, InputAction.INPUT_ACTION_INVALID,
                localization.str(LstrId.LSTR_EXIT_DIALOGUE), ui_exit_cancel_button_background);

        int text_line_height = assets.pFontArrus.GetHeight() - 3;
        NPCData speakingNPC = getNPCData(speakingNpcId);
        List<DialogueId> optionList = new ArrayList<>();

        if (type == DialogWindowType.DIALOG_WINDOW_FULL) {
            if (getNPCType(speakingNpcId) == NpcType.NPC_TYPE_QUEST) {
                optionList.addAll(NPCTopics.prepareScriptedNPCDialogueTopics(speakingNPC));
            } else if (speakingNPC.canJoin) {
                optionList.add(DialogueId.DIALOGUE_PROFESSION_DETAILS);
                optionList.add(DialogueId.DIALOGUE_HIRE_FIRE);
            }
            if (speakingNPC.Hired() && speakingNPC.hasUsedAbility == 0) {
                if (hasDialogueAbility(speakingNPC.profession)) {
                    optionList.add(DialogueId.DIALOGUE_USE_HIRED_NPC_ABILITY);
                    // TODO(Nik-RE-dev): this is for compatability. Previously when NPC can use ability, dialogue
                    //                   allocated 4 buttons unconditionally. Without it many test will fail because of
                    //                   changed buttons positions.
                    optionList.add(DialogueId.DIALOGUE_NULL);
                }
            }
        } else {
            assert type == DialogWindowType.DIALOG_WINDOW_HIRE_FIRE_SHORT;
            if (!pNPCStats.pProfessions.get(speakingNPC.profession).pBenefits.isEmpty())
                optionList.add(DialogueId.DIALOGUE_PROFESSION_DETAILS);
            optionList.add(DialogueId.DIALOGUE_HIRE_FIRE);
        }
        for (int i = 0; i < optionList.size(); i++) {
            CreateButton(Format.format("NpcDialogue_Option{}", i), new Vec2i(480, 130 + i * text_line_height),
                    new Sizei(140, text_line_height), ButtonType.BUTTON_TYPE_NORMAL, 0,
                    UIMessageType.UIMSG_SelectNPCDialogueOption, optionList.get(i).value(),
                    InputAction.INPUT_ACTION_INVALID, "");
        }
        setKeyboardControlGroup(optionList.size(), false, 0, 1);

        CreateCharacterButtons();
    }

    private static boolean hasDialogueAbility(NpcProfession profession) {
        return switch (profession) {
            case NPC_PROFESSION_HEALER, NPC_PROFESSION_EXPERT_HEALER, NPC_PROFESSION_MASTER_HEALER,
                    NPC_PROFESSION_COOK, NPC_PROFESSION_CHEF, NPC_PROFESSION_WIND_MASTER,
                    NPC_PROFESSION_WATER_MASTER, NPC_PROFESSION_GATE_MASTER, NPC_PROFESSION_CHAPLAIN,
                    NPC_PROFESSION_PIPER, NPC_PROFESSION_FALLEN_WIZARD -> true;
            default -> false;
        };
    }

    public void setDisplayedDialogueType(DialogueId type) {
        _displayedDialogue = type;
    }

    public DialogueId displayedDialogueType() {
        return _displayedDialogue;
    }

    @Override
    public void close() {
        houseNpcs.clear();

        current_screen_type = prev_screen_type;
        currentSpeakingActor = null;
        pParty.switchToNextActiveCharacter();
        super.close();
    }

    @Override
    public void Update() {
        if (pDialogueWindow == null)
            return;

        // Window title
        NPCData pNPC = getNPCData(speakingNpcId);
        NpcType npcType = getNPCType(speakingNpcId);
        render.DrawQuad2D(_dialogueBackground, new Vec2i(477, 0));
        render.DrawQuad2D(game_ui_right_panel_frame, new Vec2i(468, 0));
        render.DrawQuad2D(game_ui_evtnpc, new Vec2i(pNPCPortraits_x[0][0] - 4, pNPCPortraits_y[0][0] - 4));
        render.DrawQuad2D(houseNpcs.get(0).icon, new Vec2i(pNPCPortraits_x[0][0], pNPCPortraits_y[0][0]));

        Recti titleWindow = pDialogueWindow.frameRect.withW(pDialogueWindow.frameRect.w() - 10);
        DrawTitleText(assets.pFontArrus, SIDE_TEXT_BOX_POS_X, SIDE_TEXT_BOX_POS_Y, ui_game_dialogue_npc_name_color,
                Localization.NameAndTitle(pNPC), 3, titleWindow);

        String dialogue_string = "";
        switch (_displayedDialogue) {
            case DIALOGUE_13_hiring_related ->
                    dialogue_string = BuildDialogueString(pNPCStats.pProfessions.get(pNPC.profession).pJoinText, 0, pNPC);

            case DIALOGUE_PROFESSION_DETAILS -> {
                if (dialogue_show_profession_details != 0) {
                    dialogue_string = BuildDialogueString(pNPCStats.pProfessions.get(pNPC.profession).pBenefits, 0,
                            pNPC);
                } else if (pNPC.Hired()) {
                    dialogue_string = BuildDialogueString(pNPCStats.pProfessions.get(pNPC.profession).pDismissText, 0,
                            pNPC);
                } else {
                    dialogue_string = BuildDialogueString(pNPCStats.pProfessions.get(pNPC.profession).pJoinText, 0,
                            pNPC);
                }
            }

            case DIALOGUE_ARENA_WELCOME ->
                    dialogue_string = localization.str(LstrId.LSTR_WELCOME_TO_THE_ARENA_OF_LIFE_AND_DEATH);

            case DIALOGUE_ARENA_FIGHT_NOT_OVER_YET ->
                    dialogue_string = localization.str(LstrId.LSTR_GET_BACK_IN_THERE_YOU_WIMPS);

            case DIALOGUE_ARENA_REWARD ->
                    dialogue_string = localization.format(LstrId.LSTR_CONGRATULATIONS_ON_YOUR_WIN_HERES_YOUR,
                            NPCTopics.gold_transaction_amount);

            case DIALOGUE_ARENA_ALREADY_WON ->
                    dialogue_string = localization.str(LstrId.LSTR_YOU_ALREADY_WON_THIS_TRIP_TO_THE_ARENA);

            default -> {
                if (_displayedDialogue.value() >= DialogueId.DIALOGUE_SCRIPTED_LINE_1.value()
                        && _displayedDialogue.value() < DialogueId.DIALOGUE_SCRIPTED_LINE_6.value()
                        && branchless_dialogue_str.isEmpty()) {
                    dialogue_string = current_npc_text;
                } else if (npcType == NpcType.NPC_TYPE_QUEST) {
                    if (pNPC.greetingIndex != 0) {
                        if (pNPC.flags.has(NpcFlag.NPC_GREETED_SECOND)) {
                            dialogue_string = pNPCStats.pNPCGreetings[pNPC.greetingIndex].pGreeting2;
                        } else {
                            dialogue_string = pNPCStats.pNPCGreetings[pNPC.greetingIndex].pGreeting1;
                        }
                    }
                } else if (npcType == NpcType.NPC_TYPE_HIREABLE) {
                    var prof = pNPCStats.pProfessions.get(pNPC.profession);

                    if (pNPC.Hired()) {
                        dialogue_string = BuildDialogueString(prof.pDismissText, 0, pNPC);
                    } else {
                        dialogue_string = BuildDialogueString(prof.pJoinText, 0, pNPC);
                    }
                }
            }
        }

        // Message window
        pDialogueWindow.DrawDialoguePanel(dialogue_string);

        // Right panel
        for (int i = pDialogueWindow.pStartingPosActiveItem;
                i < pDialogueWindow.pStartingPosActiveItem + pDialogueWindow.pNumPresenceButton; ++i) {
            GUIButton pButton = pDialogueWindow.GetControl(i);
            if (pButton == null)
                break;

            DialogueId topic = DialogueId.of(pButton.msg_param);
            pButton.label = NPCTopics.npcDialogueOptionString(topic, pNPC);
            if (pButton.label.isEmpty() && topic.value() >= DialogueId.DIALOGUE_SCRIPTED_LINE_1.value()
                    && topic.value() <= DialogueId.DIALOGUE_SCRIPTED_LINE_6.value())
                pButton.msg_param = 0;

            if (pParty.arenaState == ArenaState.ARENA_STATE_FIGHTING) {
                int num_dead_actors = 0;
                for (Actor actor : Actor.pActors) {
                    if (actor.aiState == AIState.Dead
                            || actor.aiState == AIState.Removed
                            || actor.aiState == AIState.Disabled) {
                        ++num_dead_actors;
                    } else if (actor.summonerId.type() == ObjectType.OBJECT_Character) {
                        ++num_dead_actors;
                    }
                }
                if (num_dead_actors == Actor.pActors.size())
                    pButton.label = localization.str(LstrId.LSTR_COLLECT_PRIZE);
            }
        }

        // Button layout
        Recti window = pDialogueWindow.frameRect.withX(SIDE_TEXT_BOX_POS_X).withW(SIDE_TEXT_BOX_WIDTH);
        int index = 0;
        int all_text_height = 0;
        for (int i = pDialogueWindow.pStartingPosActiveItem;
                i < pDialogueWindow.pStartingPosActiveItem + pDialogueWindow.pNumPresenceButton; ++i) {
            GUIButton pButton = pDialogueWindow.GetControl(i);
            if (pButton == null)
                break;
            all_text_height += assets.pFontArrus.CalcTextHeight(pButton.label, window.w(), 0);
            index++;
        }

        if (index != 0) {
            int v45 = (SIDE_TEXT_BOX_BODY_TEXT_HEIGHT - all_text_height) / index;
            if (v45 > SIDE_TEXT_BOX_MAX_SPACING)
                v45 = SIDE_TEXT_BOX_MAX_SPACING;
            int v42 = (SIDE_TEXT_BOX_BODY_TEXT_HEIGHT - v45 * index - all_text_height) / 2 - v45 / 2
                    + SIDE_TEXT_BOX_BODY_TEXT_OFFSET;
            for (int i = pDialogueWindow.pStartingPosActiveItem;
                    i < pDialogueWindow.pNumPresenceButton + pDialogueWindow.pStartingPosActiveItem; ++i) {
                GUIButton pButton = pDialogueWindow.GetControl(i);
                if (pButton == null)
                    break;
                int pTextHeight = assets.pFontArrus.CalcTextHeight(pButton.label, window.w(), 0);
                pButton.rect = pButton.rect.withY(v45 + v42).withH(pTextHeight + 1);
                v42 = pButton.rect.y() + pTextHeight - 1;
                Color pTextColor = ui_game_dialogue_option_normal_color;
                if (pDialogueWindow.pCurrentPosActiveItem == i)
                    pTextColor = ui_game_dialogue_option_highlight_color;
                DrawTitleText(assets.pFontArrus, 0, pButton.rect.y(), pTextColor, pButton.label, 3, window);
            }
        }
        render.DrawQuad2D(ui_exit_cancel_button_background, new Vec2i(471, 445));
    }
}
