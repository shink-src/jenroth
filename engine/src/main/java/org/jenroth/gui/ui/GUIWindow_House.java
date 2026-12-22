package org.jenroth.gui.ui;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7_data.current_npc_text;
import static org.jenroth.engine.Mm7_data.pNPCPortraits_x;
import static org.jenroth.engine.Mm7_data.pNPCPortraits_y;
import static org.jenroth.engine.Mm7_data.skillMaxMasteryPerClass;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.data.HouseEnumFunctions.isShop;
import static org.jenroth.engine.data.HouseType.HOUSE_TYPE_JAIL;
import static org.jenroth.engine.data.HouseType.HOUSE_TYPE_MIRRORED_PATH_GUILD;
import static org.jenroth.engine.data.HouseType.HOUSE_TYPE_TAVERN;
import static org.jenroth.engine.data.HouseType.HOUSE_TYPE_TRAINING_GROUND;
import static org.jenroth.engine.data.HouseType.HOUSE_TYPE_WEAPON_SHOP;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.tables.HouseTable.houseTable;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;
import static org.jenroth.engine.tables.TransitionTable.pTransitionStrings;
import static org.jenroth.gui.GUIButton.pBtn_ExitCancel;
import static org.jenroth.gui.GUIWindow.current_screen_type;
import static org.jenroth.gui.GUIWindow.dialogue_ui_x_ok_u;
import static org.jenroth.gui.GUIWindow.dialogue_ui_x_x_u;
import static org.jenroth.gui.GUIWindow.game_ui_right_panel_frame;
import static org.jenroth.gui.GUIWindow.pDialogueWindow;
import static org.jenroth.gui.GUIWindow.ui_exit_cancel_button_background;
import static org.jenroth.gui.GUIWindow.ui_house_player_cant_interact_color;
import static org.jenroth.gui.GUIWindow.window_SpeakInHouse;
import static org.jenroth.gui.ui.UIGame.game_ui_evtnpc;
import static org.jenroth.gui.ui.UIHouses.*;
import static org.jenroth.io.KeyboardInputHandler.keyboardInputHandler;
import static org.jenroth.library.color.ColorTable.colorTable;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.core.time.Time;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.Localization;
import org.jenroth.engine.MapId;
import org.jenroth.engine.PriceCalculator;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.HouseType;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.NpcFlag;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIDialogues;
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
import org.jenroth.utility.math.TrigTableLookup;

public class GUIWindow_House extends GUIWindow {
    protected HouseId _houseId;
    protected DialogueId _currentDialogue = DialogueId.DIALOGUE_NULL;
    protected GraphicsImage _dialogueBackground;
    protected GraphicsImage _shopBackground; // Only shops and guilds have one.
    protected int _savedButtonsNum = 0;
    protected boolean _transactionPerformed = false;

    public GUIWindow_House(HouseId houseId) {
        super(WindowType.WINDOW_HOUSE_INTERIOR, new Vec2i(0, 0), render.GetRenderDimensions());
        _houseId = houseId;
        gameTimer.setPaused(true); // pause timer so not attacked

        current_screen_type = ScreenType.SCREEN_HOUSE;
        pBtn_ExitCancel = CreateButton(new Vec2i(471, 445), new Sizei(169, 35), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_Escape, 0, InputAction.INPUT_ACTION_INVALID,
                localization.str(LstrId.LSTR_EXIT_BUILDING), ui_exit_cancel_button_background);

        _dialogueBackground = UIDialogue.dialogueBackground(pParty.alignment);
        HouseType type = buildingType();
        if (type.value() >= HOUSE_TYPE_WEAPON_SHOP.value() && type.value() <= HOUSE_TYPE_MIRRORED_PATH_GUILD.value())
            _shopBackground = assets.getIcon(shopBackgroundNames.get(type));

        createNpcButtons();
        CreateCharacterButtons();
    }

    public HouseType buildingType() {
        return houseTable.get(houseId()).uType;
    }

    public HouseId houseId() {
        return _houseId;
    }

    public DialogueId currentDialogue() {
        return _currentDialogue;
    }

    public void setCurrentDialogue(DialogueId dialogue) {
        _currentDialogue = dialogue;
    }

    /**
     * Creates the portrait buttons the party picks a speaker with.
     */
    void createNpcButtons() {
        for (int i = 0; i < houseNpcs.size(); ++i) {
            Vec2i pos = new Vec2i(pNPCPortraits_x[houseNpcs.size() - 1][i], pNPCPortraits_y[houseNpcs.size() - 1][i]);
            houseNpcs.get(i).button = CreateButton(Format.format("House_Npc{}", i), pos, new Sizei(63, 73),
                    ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickHouseNPCPortrait, i,
                    InputAction.INPUT_ACTION_INVALID, houseNpcs.get(i).label);
        }
    }

    @Override
    public void Update() {
        if (window_SpeakInHouse == null)
            return;
        houseDialogManager();
        if (!isShop(houseId()))
            return;
        if (pParty.PartyTimes.shopBanTimes.get(houseId()).compareTo(pParty.GetPlayingTime()) <= 0) {
            pParty.PartyTimes.shopBanTimes.set(houseId(), new Time());
            return;
        }
        engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0); // banned from shop so leaving
    }

    @Override
    public void close() {
        keyboardInputHandler.EndTextInput(this); // Banks and town halls ask for a gold amount.

        houseNpcs.clear();

        if (engine.config.settings.FlipOnExit.value()) {
            pParty._viewYaw = (TrigTableLookup.uIntegerDoublePi - 1) & (TrigTableLookup.uIntegerPi + pParty._viewYaw);
            // TODO(captainurist): flip pCamera3D too once it's ported.
        }
        super.close();
    }

    public void houseDialogManager() {
        assert window_SpeakInHouse != null;

        Recti pWindow = frameRect.withW(frameRect.w() - 18);
        render.DrawQuad2D(_dialogueBackground, new Vec2i(477, 0));
        render.DrawQuad2D(game_ui_right_panel_frame, new Vec2i(468, 0));

        if (currentHouseNpc == -1 || houseNpcs.get(currentHouseNpc).type != HouseNpcType.HOUSE_TRANSITION) {
            // Draw house title
            String name = houseTable.get(houseId()).name;
            if (!name.isEmpty() && current_screen_type != ScreenType.SCREEN_SHOP_INVENTORY) {
                int yPos = 2 * assets.pFontCreate.GetHeight() - 6 - assets.pFontCreate.CalcTextHeight(name, 130, 0);
                if (yPos < 0)
                    yPos = 0;
                DrawTitleText(assets.pFontCreate, 0x1EA, yPos / 2 + 4, colorTable.White, name, 3, pWindow);
            }
        }

        pWindow = pWindow.withW(pWindow.w() + 8);
        if (currentHouseNpc == -1) {
            // Either house have no residents or current screen is for selecting resident to begin dialogue
            render.DrawQuad2D(ui_exit_cancel_button_background, new Vec2i(471, 445));

            if (buildingType() == HOUSE_TYPE_JAIL) {
                houseSpecificDialogue();
                return;
            }
            DrawDialoguePanel(current_npc_text);

            for (int i = 0; i < houseNpcs.size(); ++i) {
                HouseNpcDesc desc = houseNpcs.get(i);
                int portraitX = pNPCPortraits_x[houseNpcs.size() - 1][i];
                int portraitY = pNPCPortraits_y[houseNpcs.size() - 1][i];
                render.DrawQuad2D(game_ui_evtnpc, new Vec2i(portraitX - 4, portraitY - 4));
                render.DrawQuad2D(desc.icon, new Vec2i(portraitX, portraitY));
                if (houseNpcs.size() < 4) {
                    String pTitleText = "";
                    int yPos = 0;
                    switch (desc.type) {
                        case HOUSE_TRANSITION -> {
                            pTitleText = pMapTable.pInfos.get(desc.targetMapID).name;
                            yPos = 94 * i + SIDE_TEXT_BOX_POS_Y;
                        }
                        case HOUSE_PROPRIETOR -> {
                            pTitleText = houseTable.get(houseId()).pProprieterTitle;
                            yPos = SIDE_TEXT_BOX_POS_Y;
                        }
                        case HOUSE_NPC -> {
                            pTitleText = desc.npc.name;
                            yPos = portraitY + desc.icon.height() + 2;
                        }
                    }
                    DrawTitleText(assets.pFontCreate, SIDE_TEXT_BOX_POS_X, yPos, colorTable.EasternBlue, pTitleText, 3,
                            pWindow);
                }
            }
            return;
        }

        render.DrawQuad2D(game_ui_evtnpc, new Vec2i(pNPCPortraits_x[0][0] - 4, pNPCPortraits_y[0][0] - 4));
        render.DrawQuad2D(houseNpcs.get(currentHouseNpc).icon,
                new Vec2i(pNPCPortraits_x[0][0], pNPCPortraits_y[0][0]));
        if (current_screen_type == ScreenType.SCREEN_SHOP_INVENTORY) {
            UICharacter.CharacterUI_InventoryTab_Draw(pParty.activeCharacter(), true);
            render.DrawQuad2D(ui_exit_cancel_button_background, new Vec2i(471, 445));
            return;
        }
        if (currentHouseNpc != 0 || houseNpcs.get(0).type != HouseNpcType.HOUSE_PROPRIETOR) {
            // Dialogue with NPC in house
            houseNPCDialogue();
        } else {
            String nameAndTitle = Localization.NameAndTitle(houseTable.get(houseId()).pProprieterName,
                    houseTable.get(houseId()).pProprieterTitle);
            DrawTitleText(assets.pFontCreate, SIDE_TEXT_BOX_POS_X, SIDE_TEXT_BOX_POS_Y, colorTable.EasternBlue,
                    nameAndTitle, 3, pWindow);
            houseSpecificDialogue();
        }
        if (currentHouseNpc != -1 && houseNpcs.get(currentHouseNpc).type == HouseNpcType.HOUSE_TRANSITION) {
            render.DrawQuad2D(dialogue_ui_x_x_u, new Vec2i(556, 451));
            render.DrawQuad2D(dialogue_ui_x_ok_u, new Vec2i(476, 451));
        } else {
            render.DrawQuad2D(ui_exit_cancel_button_background, new Vec2i(471, 445));
        }
    }

    public void houseNPCDialogue() {
        if (houseNpcs.get(currentHouseNpc).type == HouseNpcType.HOUSE_TRANSITION) {
            Recti houseWindow = frameRect.withX(493).withW(126);
            MapId id = houseNpcs.get(currentHouseNpc).targetMapID;
            DrawTitleText(assets.pFontCreate, 0, 2, colorTable.White, pMapTable.pInfos.get(id).name, 3, houseWindow);
            houseWindow = houseWindow.withX(SIDE_TEXT_BOX_POS_X).withW(SIDE_TEXT_BOX_WIDTH);
            // TODO(captainurist): this is a weird access into pTransitionStrings, investigate & add docs
            String text = pTransitionStrings[id.value()];
            if (text.isEmpty())
                text = localization.format(LstrId.LSTR_ENTER_S, pMapTable.pInfos.get(id).name);

            int vertMargin = (212 - assets.pFontCreate.CalcTextHeight(text, houseWindow.w(), 0)) / 2 + 101;
            DrawTitleText(assets.pFontCreate, 0, vertMargin, colorTable.White, text, 3, houseWindow);
            return;
        }

        NPCData pNPC = houseNpcs.get(currentHouseNpc).npc;
        drawNpcHouseNameAndTitle(pNPC);
        drawNpcHouseGreetingMessage(pNPC);
        drawNpcHouseDialogueOptions(pNPC);
        drawNpcHouseDialogueResponse();
    }

    private void drawNpcHouseNameAndTitle(NPCData npcData) {
        Recti window = frameRect.withW(frameRect.w() - 10);
        DrawTitleText(assets.pFontCreate, SIDE_TEXT_BOX_POS_X, SIDE_TEXT_BOX_POS_Y, colorTable.EasternBlue,
                Localization.NameAndTitle(npcData), 3, window);
    }

    private void drawNpcHouseGreetingMessage(NPCData npcData) {
        if (houseNpcs.get(0).type != HouseNpcType.HOUSE_PROPRIETOR) {
            if (current_npc_text.isEmpty() && _currentDialogue == DialogueId.DIALOGUE_MAIN) {
                if (npcData.greetingIndex != 0) {
                    String greetString;
                    if (npcData.flags.has(NpcFlag.NPC_GREETED_SECOND)) {
                        greetString = pNPCStats.pNPCGreetings[npcData.greetingIndex].pGreeting2;
                    } else {
                        greetString = pNPCStats.pNPCGreetings[npcData.greetingIndex].pGreeting1;
                    }
                    DrawDialoguePanel(greetString);
                }
            }
        }
    }

    private void drawNpcHouseDialogueOptions(NPCData npcData) {
        List<String> optionsText = new ArrayList<>();

        int buttonLimit = pDialogueWindow.pStartingPosActiveItem + pDialogueWindow.pNumPresenceButton;
        for (int i = pDialogueWindow.pStartingPosActiveItem; i < buttonLimit; ++i) {
            GUIButton pButton = pDialogueWindow.GetControl(i);
            if (pButton != null) {
                DialogueId topic = DialogueId.of(pButton.msg_param);
                String str = NPCTopics.npcDialogueOptionString(topic, npcData);
                if (str.isEmpty() && topic.value() >= DialogueId.DIALOGUE_SCRIPTED_LINE_1.value()
                        && topic.value() <= DialogueId.DIALOGUE_SCRIPTED_LINE_6.value())
                    pButton.msg_param = 0;
                optionsText.add(str);
            }
        }

        if (!optionsText.isEmpty())
            drawOptions(optionsText, colorTable.Sunflower);
    }

    private void drawNpcHouseDialogueResponse() {
        DrawDialoguePanel(current_npc_text);
    }

    public void reinitDialogueWindow() {
        if (pDialogueWindow != null) {
            // reset dialogue window to default state, so it can be reused for different NPCs dialogues without creating
            // new one
            pDialogueWindow.frameRect = new Recti(0, 0, render.GetPresentDimensions().w(), 345);
            pDialogueWindow.sHint = "";
            pDialogueWindow.receives_keyboard_input = false;
            pDialogueWindow.DeleteButtons();
        } else {
            pDialogueWindow = new GUIWindow(WindowType.WINDOW_DIALOGUE, new Vec2i(0, 0),
                    new Sizei(render.GetPresentDimensions().w(), 345));
        }

        pBtn_ExitCancel = pDialogueWindow.CreateButton(new Vec2i(471, 445), new Sizei(169, 35),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_Escape, 0, InputAction.INPUT_ACTION_INVALID,
                localization.str(LstrId.LSTR_END_CONVERSATION), ui_exit_cancel_button_background);
        pDialogueWindow.CreateButton(new Vec2i(8, 8), new Sizei(450, 320), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_HouseScreenClick, 0, InputAction.INPUT_ACTION_INVALID, "");
    }

    public boolean checkIfPlayerCanInteract() {
        if (!pParty.hasActiveCharacter()) // to avoid access zeroeleement
            return false;

        // Do nothing if no current conversation exist
        if (pDialogueWindow == null)
            return true;

        if (pParty.activeCharacter().CanAct()) {
            pDialogueWindow.pNumPresenceButton = _savedButtonsNum;
            return true;
        } else {
            pDialogueWindow.pNumPresenceButton = 0;
            Recti window = window_SpeakInHouse.frameRect.withX(SIDE_TEXT_BOX_POS_X).withW(SIDE_TEXT_BOX_WIDTH);

            String str = localization.format(LstrId.LSTR_S_IS_IN_NO_CONDITION_TO_S, pParty.activeCharacter().name,
                    localization.str(LstrId.LSTR_DO_ANYTHING));
            DrawTitleText(assets.pFontArrus, 0,
                    (212 - assets.pFontArrus.CalcTextHeight(str, window.w(), 0)) / 2 + 101,
                    ui_house_player_cant_interact_color, str, 3, window);
            return false;
        }
    }

    public void drawOptions(List<String> optionsText, Color selectColor) {
        drawOptions(optionsText, selectColor, 0, false);
    }

    public void drawOptions(List<String> optionsText, Color selectColor, int topOptionShift) {
        drawOptions(optionsText, selectColor, topOptionShift, false);
    }

    // TODO(Nik-RE-dev): maybe need to unify selectColor for all dialogue
    public void drawOptions(List<String> optionsText, Color selectColor, int topOptionShift, boolean denseSpacing) {
        Recti window = frameRect.withX(SIDE_TEXT_BOX_POS_X).withW(SIDE_TEXT_BOX_WIDTH);

        assert optionsText.size() == pDialogueWindow.pNumPresenceButton;

        int allTextHeight = 0;
        int activeOptions = 0;
        for (String option : optionsText) {
            if (!option.isEmpty()) {
                allTextHeight += assets.pFontArrus.CalcTextHeight(option, window.w(), 0);
                activeOptions++;
            }
        }

        int spacing = 0;
        int offset = topOptionShift;
        if (!denseSpacing) {
            spacing = (SIDE_TEXT_BOX_BODY_TEXT_HEIGHT - topOptionShift - allTextHeight)
                    / (activeOptions != 0 ? activeOptions : 1);
            if (spacing > SIDE_TEXT_BOX_MAX_SPACING)
                spacing = SIDE_TEXT_BOX_MAX_SPACING;
            offset += (SIDE_TEXT_BOX_BODY_TEXT_HEIGHT - topOptionShift - spacing * activeOptions - allTextHeight) / 2
                    - spacing / 2 + SIDE_TEXT_BOX_BODY_TEXT_OFFSET;
        }

        for (int i = 0; i < pDialogueWindow.pNumPresenceButton; ++i) {
            int buttonIndex = i + pDialogueWindow.pStartingPosActiveItem;
            GUIButton button = pDialogueWindow.GetControl(buttonIndex);

            if (!optionsText.get(i).isEmpty()) {
                Color textColor = pDialogueWindow.pCurrentPosActiveItem == buttonIndex ? selectColor : colorTable.White;
                int textHeight = assets.pFontArrus.CalcTextHeight(optionsText.get(i), window.w(), 0);
                button.rect = button.rect.withY(spacing + offset).withH(textHeight + 6);
                button.label = optionsText.get(i);
                if (denseSpacing) {
                    offset += assets.pFontArrus.GetHeight() - 3 + textHeight;
                } else {
                    offset = button.rect.y() + textHeight - 1 + 6;
                }
                DrawTitleText(assets.pFontArrus, 0, button.rect.y(), textColor, optionsText.get(i), 3, window);
            } else if (button != null) {
                button.rect = button.rect.withY(0).withH(0);
                button.label = "";
            }
        }
    }

    public void initializeProprietorDialogue() {
        if (pDialogueWindow == null)
            return;

        List<DialogueId> optionList = listDialogueOptions();

        for (int i = 0; i < optionList.size(); i++)
            pDialogueWindow.CreateButton(Format.format("HouseDialogue_Option{}", i), new Vec2i(480, 146 + 30 * i),
                    new Sizei(140, 30), ButtonType.BUTTON_TYPE_NORMAL, 0,
                    UIMessageType.UIMSG_SelectProprietorDialogueOption, optionList.get(i).value(),
                    InputAction.INPUT_ACTION_INVALID, "");
        pDialogueWindow.setKeyboardControlGroup(optionList.size(), false, 0, 2);
        _savedButtonsNum = pDialogueWindow.pNumPresenceButton;
    }

    public void initializeNPCDialogue(int npc) {
        if (pDialogueWindow == null)
            return;

        initializeNPCDialogueButtons(NPCTopics.prepareScriptedNPCDialogueTopics(houseNpcs.get(npc).npc));
    }

    public void initializeNPCDialogueButtons(List<DialogueId> optionList) {
        for (int i = 0; i < optionList.size(); i++)
            pDialogueWindow.CreateButton(Format.format("HouseNpcDialogue_Option{}", i), new Vec2i(480, 160 + 30 * i),
                    new Sizei(140, 30), ButtonType.BUTTON_TYPE_NORMAL, 0,
                    UIMessageType.UIMSG_SelectHouseNPCDialogueOption, optionList.get(i).value(),
                    InputAction.INPUT_ACTION_INVALID, "");
        pDialogueWindow.setKeyboardControlGroup(optionList.size(), false, 0, 2);
        _savedButtonsNum = pDialogueWindow.pNumPresenceButton;
    }

    protected void learnSkillsDialogue(Color selectColor) {
        if (!checkIfPlayerCanInteract())
            return;

        boolean haveLearnableSkills = false;
        List<String> optionsText = new ArrayList<>();
        int cost = PriceCalculator.skillLearningCostForPlayer(pParty.activeCharacter(), houseTable.get(houseId()));
        int buttonsLimit = pDialogueWindow.pStartingPosActiveItem + pDialogueWindow.pNumPresenceButton;
        for (int i = pDialogueWindow.pStartingPosActiveItem; i < buttonsLimit; i++) {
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

        Recti dialogue = frameRect.withX(SIDE_TEXT_BOX_POS_X).withW(SIDE_TEXT_BOX_WIDTH);

        if (!haveLearnableSkills) {
            OeCharacter player = pParty.activeCharacter();
            String str = localization.format(LstrId.LSTR_SEEK_KNOWLEDGE_ELSEWHERE_S_THE_S, player.name,
                    localization.className(player.classType));
            str = str + "\n \n" + localization.str(LstrId.LSTR_I_CAN_OFFER_YOU_NOTHING_FURTHER);

            int textHeight = assets.pFontArrus.CalcTextHeight(str, dialogue.w(), 0);
            DrawTitleText(assets.pFontArrus, 0,
                    (SIDE_TEXT_BOX_BODY_TEXT_HEIGHT - textHeight) / 2 + SIDE_TEXT_BOX_BODY_TEXT_OFFSET,
                    colorTable.PaleCanary, str, 3, dialogue);
        } else {
            String skillPriceLabel = localization.format(LstrId.LSTR_SKILL_COST_LU, cost);
            DrawTitleText(assets.pFontArrus, 0, 146, colorTable.White, skillPriceLabel, 3, dialogue);
        }

        drawOptions(optionsText, selectColor, 18);
    }

    public void learnSelectedSkill(Skill skill) {
        int pPrice = PriceCalculator.skillLearningCostForPlayer(pParty.activeCharacter(), houseTable.get(houseId()));
        if (skillMaxMasteryPerClass.get(pParty.activeCharacter().classType).get(skill) != Mastery.MASTERY_NONE) {
            if (!pParty.activeCharacter().pActiveSkills.get(skill).exists()) {
                if (pParty.GetGold() < pPrice) {
                    engine._statusBar.setEvent(LstrId.LSTR_YOU_DONT_HAVE_ENOUGH_GOLD);
                    if (buildingType() == HOUSE_TYPE_TRAINING_GROUND) {
                        playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_TRAINING_NOT_ENOUGH_GOLD);
                    } else if (buildingType() == HOUSE_TYPE_TAVERN) {
                        playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_TAVERN_NOT_ENOUGH_GOLD);
                    } else {
                        playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_GENERAL_NOT_ENOUGH_GOLD);
                    }
                } else {
                    pParty.TakeGold(pPrice);
                    _transactionPerformed = true;
                    pParty.activeCharacter().pActiveSkills.set(skill, CombinedSkillValue.novice());
                    pParty.activeCharacter().playReaction(SpeechId.SPEECH_SKILL_LEARNED);
                }
            }
        }
    }

    public void houseDialogueOptionSelected(DialogueId option) {
        _currentDialogue = option;
    }

    public void houseSpecificDialogue() {
        // Nothing
    }

    public List<DialogueId> listDialogueOptions() {
        return new ArrayList<>();
    }

    public void updateDialogueOnEscape() {
        if (_currentDialogue == DialogueId.DIALOGUE_MAIN) {
            _currentDialogue = DialogueId.DIALOGUE_NULL;
            return;
        }
        _currentDialogue = DialogueId.DIALOGUE_MAIN;
    }

    public void houseScreenClick() {
        // Nothing to do by default
    }

    public void playHouseGoodbyeSpeech() {
        // No speech by default
    }
}
