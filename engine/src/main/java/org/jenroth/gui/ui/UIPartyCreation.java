package org.jenroth.gui.ui;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.EngineFlag;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.GameState;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.Attribute;
import org.jenroth.engine.objects.CharacterBuff;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.InventoryEntry;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.ItemTreasureLevel;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.RandomItemType;
import org.jenroth.engine.objects.Sex;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.spells.MagicSchool;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.tables.NpcFlag;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIMessageQueue;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.OnButtonClick;
import org.jenroth.io.TextInputType;
import org.jenroth.io.WindowInputStatus;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Engine.uGameState;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.Mm7_data.uPlayerCreationUI_NameEditCharacter;
import static org.jenroth.engine.Mm7_data.uPlayerCreationUI_SelectedCharacter;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.data.SoundId.*;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.CharacterEnumFunctions.allSkills;
import static org.jenroth.engine.objects.CharacterEnumFunctions.allVisibleSkills;
import static org.jenroth.engine.objects.CharacterEnumFunctions.skillForMagicSchool;
import static org.jenroth.engine.objects.ItemEnumFunctions.allLevel1Reagents;
import static org.jenroth.engine.spells.SpellEnumFunctions.allMagicSchools;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;
import static org.jenroth.gui.GUIWindow.GUI_UpdateWindows;
import static org.jenroth.gui.GUIWindow.GetCurrentMenuID;
import static org.jenroth.gui.GUIWindow.SetCurrentMenuID;
import static org.jenroth.gui.GUIWindow.pGUIWindow_CurrentMenu;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.gui.UIMessageType.UIMSG_ChangeGameState;
import static org.jenroth.library.logger.Logger.MM_ERROR;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

public final class UIPartyCreation {
    private UIPartyCreation() {
    }

    static GraphicsImage ui_partycreation_top;
    static GraphicsImage ui_partycreation_sky_scroller;

    static GraphicsImage ui_partycreation_left;
    static GraphicsImage ui_partycreation_right;
    static GraphicsImage ui_partycreation_minus;
    static GraphicsImage ui_partycreation_plus;
    static GraphicsImage ui_partycreation_buttmake2;
    static GraphicsImage ui_partycreation_buttmake;

    static GraphicsImage ui_partycreation_character_frame;

    static final GraphicsImage[] ui_partycreation_class_icons = new GraphicsImage[9];
    static final GraphicsImage[] ui_partycreation_portraits = new GraphicsImage[22];

    static final GraphicsImage[] ui_partycreation_arrow_r = new GraphicsImage[19];
    static final GraphicsImage[] ui_partycreation_arrow_l = new GraphicsImage[19];

    static final GUIButton[] pCreationUI_BtnPressRight2 = new GUIButton[4];
    static final GUIButton[] pCreationUI_BtnPressLeft2 = new GUIButton[4];
    static final GUIButton[] pCreationUI_BtnPressLeft = new GUIButton[4];
    static final GUIButton[] pCreationUI_BtnPressRight = new GUIButton[4];

    static GUIButton pPlayerCreationUI_BtnReset;
    static GUIButton pPlayerCreationUI_BtnOK;
    static GUIButton pPlayerCreationUI_BtnPlus;
    static GUIButton pPlayerCreationUI_BtnMinus;

    static Duration errorMessageExpireTime = new Duration(); // expiration time (anim timer) of error message

    /**
     * @return                              Whether every character in the party has exactly four skills.
     */
    public static boolean PlayerCreation_Choose4Skills() {
        for (OeCharacter character : pParty.pCharacters) {
            int skills_count = 0;
            for (Skill i : allVisibleSkills())
                if (character.pActiveSkills.get(i).exists())
                    ++skills_count;

            if (skills_count != 4)
                return false;
        }

        return true;
    }

    private static void CreateParty_EventLoop() {
        OeCharacter[] pPlayer = pParty.pCharacters;
        while (engine._messageQueue.haveMessages()) {
            GUIMessageQueue.GUIMessage message = engine._messageQueue.popMessage();
            int param = message.param();
            GUIWindow menu = pGUIWindow_CurrentMenu;

            switch (message.type()) {
                case UIMSG_PlayerCreation_SelectAttribute -> {
                    selectCharacter(param);
                    pAudioPlayer.playUISound(SOUND_SelectingANewCharacter);
                }
                case UIMSG_PlayerCreation_VoicePrev -> {
                    Sex sex = pPlayer[param].GetSexByVoice();
                    do {
                        if (pPlayer[param].uVoiceID == 0) {
                            pPlayer[param].uVoiceID = 19;
                        } else {
                            --pPlayer[param].uVoiceID;
                        }
                    } while (pPlayer[param].GetSexByVoice() != sex);
                    clickAndSpeak(pCreationUI_BtnPressLeft2[param], param);
                }
                case UIMSG_PlayerCreation_VoiceNext -> {
                    Sex sex = pPlayer[param].GetSexByVoice();
                    do {
                        pPlayer[param].uVoiceID = (pPlayer[param].uVoiceID + 1) % 20;
                    } while (pPlayer[param].GetSexByVoice() != sex);
                    clickAndSpeak(pCreationUI_BtnPressRight2[param], param);
                }
                case UIMSG_PlayerCreation_FacePrev -> {
                    if (pPlayer[param].uCurrentFace == 0) {
                        pPlayer[param].uCurrentFace = 19;
                    } else {
                        pPlayer[param].uCurrentFace -= 1;
                    }
                    pPlayer[param].uVoiceID = pPlayer[param].uCurrentFace;
                    pPlayer[param].SetInitialStats();
                    pPlayer[param].SetSexByVoice();
                    pPlayer[param].RandomizeName();
                    selectCharacter(param);
                    clickAndSpeak(pCreationUI_BtnPressLeft[param], param);
                }
                case UIMSG_PlayerCreation_FaceNext -> {
                    int v20 = (byte) (pPlayer[param].uCurrentFace + 1) % 20;
                    pPlayer[param].uCurrentFace = v20;
                    pPlayer[param].uVoiceID = v20;
                    pPlayer[param].SetInitialStats();
                    pPlayer[param].SetSexByVoice();
                    pPlayer[param].RandomizeName();
                    selectCharacter(param);
                    clickAndSpeak(pCreationUI_BtnPressRight[param], param);
                }
                case UIMSG_PlayerCreationClickPlus -> {
                    new OnButtonClick(new Vec2i(613, 393), new Sizei(0, 0), pPlayerCreationUI_BtnPlus, "", false);
                    pPlayer[uPlayerCreationUI_SelectedCharacter].IncreaseAttribute(
                            Attribute.of((menu.pCurrentPosActiveItem - menu.pStartingPosActiveItem) % 7));
                    pAudioPlayer.playUISound(SOUND_ClickMinus);
                }
                case UIMSG_PlayerCreationClickMinus -> {
                    new OnButtonClick(new Vec2i(523, 393), new Sizei(0, 0), pPlayerCreationUI_BtnMinus, "", false);
                    pPlayer[uPlayerCreationUI_SelectedCharacter].DecreaseAttribute(
                            Attribute.of((menu.pCurrentPosActiveItem - menu.pStartingPosActiveItem) % 7));
                    pAudioPlayer.playUISound(SOUND_ClickPlus);
                }
                case UIMSG_PlayerCreationSelectActiveSkill -> {
                    OeCharacter selected = pPlayer[uPlayerCreationUI_SelectedCharacter];
                    if (selected.GetSkillIdxByOrder(3) == Skill.SKILL_INVALID)
                        selected.pActiveSkills.set(selected.GetSkillIdxByOrder(param + 4), CombinedSkillValue.novice());
                    pAudioPlayer.playUISound(SOUND_ClickSkill);
                }
                case UIMSG_PlayerCreationSelectClass -> {
                    pPlayer[uPlayerCreationUI_SelectedCharacter].ChangeClass(CharacterClass.of(param));
                    pAudioPlayer.playUISound(SOUND_SelectingANewCharacter);
                }
                case UIMSG_PlayerCreationClickOK -> {
                    new OnButtonClick(new Vec2i(580, 431), new Sizei(0, 0), pPlayerCreationUI_BtnOK);
                    if (OeCharacter.CharacterCreation_GetUnspentAttributePointCount() != 0
                            || !PlayerCreation_Choose4Skills()) {
                        // show message for 4 seconds
                        errorMessageExpireTime = animTimer.time().plus(Duration.fromRealtimeSeconds(4));
                    } else {
                        uGameState = GameState.GAME_STATE_STARTING_NEW_GAME;
                    }
                }
                case UIMSG_PlayerCreationClickReset -> {
                    new OnButtonClick(new Vec2i(527, 431), new Sizei(0, 0), pPlayerCreationUI_BtnReset);
                    pParty.Reset();
                }
                case UIMSG_PlayerCreationRemoveUpSkill -> {
                    selectAttributeColumn(param);
                    if (pPlayer[param].GetSkillIdxByOrder(2) != Skill.SKILL_INVALID)
                        pPlayer[param].pActiveSkills.set(pPlayer[param].GetSkillIdxByOrder(2),
                                CombinedSkillValue.none());
                }
                case UIMSG_PlayerCreationRemoveDownSkill -> {
                    selectAttributeColumn(param);
                    if (pPlayer[param].GetSkillIdxByOrder(3) != Skill.SKILL_INVALID)
                        pPlayer[param].pActiveSkills.set(pPlayer[param].GetSkillIdxByOrder(3),
                                CombinedSkillValue.none());
                }
                case UIMSG_PlayerCreationChangeName -> {
                    pAudioPlayer.playUISound(SOUND_ClickSkill);
                    uPlayerCreationUI_NameEditCharacter = param;
                    deps.StartTextInput(TextInputType.TEXT_INPUT_TEXT, 15, pGUIWindow_CurrentMenu);
                }
                case UIMSG_Escape -> {
                    if (!EngineGlobals.engineFlags.has(EngineFlag.ENGINE_ESCAPE_ENABLED))
                        break;
                    if (GetCurrentMenuID() == MenuType.MENU_MAIN
                            || GetCurrentMenuID() == MenuType.MENU_MMT_MAIN_MENU
                            || GetCurrentMenuID() == MenuType.MENU_CREATEPARTY
                            || GetCurrentMenuID() == MenuType.MENU_NAMEPANELESC) {
                        engine._messageQueue.addMessageCurrentFrame(UIMSG_ChangeGameState, 0, 0);
                    }
                }
                case UIMSG_ChangeGameState -> uGameState = GameState.GAME_FINISHED;
                default -> {}
            }
        }
    }

    // Moves the active item to the same attribute row of the given character's column.
    private static void selectAttributeColumn(int characterIndex) {
        GUIWindow menu = pGUIWindow_CurrentMenu;
        menu.pCurrentPosActiveItem = (menu.pCurrentPosActiveItem - menu.pStartingPosActiveItem) % 7
                + menu.pStartingPosActiveItem + 7 * characterIndex;
    }

    private static void selectCharacter(int characterIndex) {
        selectAttributeColumn(characterIndex);
        uPlayerCreationUI_SelectedCharacter = characterIndex;
    }

    private static void clickAndSpeak(GUIButton pButton, int characterIndex) {
        new OnButtonClick(pButton.rect.topLeft(), new Sizei(0, 0), pButton, "", false);
        pAudioPlayer.playUISound(SOUND_SelectingANewCharacter);
        pAudioPlayer.stopVoiceSounds();
        pParty.pCharacters[characterIndex].playReaction(SpeechId.SPEECH_PICK_ME);
    }

    /**
     * Runs the party creation screen until the player accepts the party or leaves the screen.
     *
     * @return                              Whether a party was created, {@code false} if the player left.
     */
    public static boolean PartyCreationUI_Loop() {
        pAudioPlayer.MusicStop();
        gameTimer.setPaused(true);

        // This call is here b/c otherwise Character::timeToRecovery will be overwritten in the main loop from the
        // turn-based queue if we're currently in turn-based combat.
        deps.TurnEngine_End(false);

        pParty.Reset();
        pParty.createDefaultParty();

        for (int i = 0; i < pNPCStats.pNPCData.length; i++)
            pNPCStats.pNPCData[i] = pNPCStats.pOriginalNPCData[i].copy();
        pNPCStats.pGroups = pNPCStats.pOriginalGroups.clone();
        pNPCStats.pNPCData[3].flags = pNPCStats.pNPCData[3].flags.with(NpcFlag.NPC_HIRED); // Lady Margaret.

        pGUIWindow_CurrentMenu = GUIWindow.replace(pGUIWindow_CurrentMenu, new GUIWindow_PartyCreation());
        return !PartyCreationUI_LoopInternal();
    }

    //----- (00497526) --------------------------------------------------------
    private static boolean PartyCreationUI_LoopInternal() {
        Item item = new Item();
        boolean party_not_creation_flag;

        party_not_creation_flag = false;

        pGUIWindow_CurrentMenu.keyboard_input_status = WindowInputStatus.WINDOW_INPUT_NONE;
        SetCurrentMenuID(MenuType.MENU_CREATEPARTY);
        while (GetCurrentMenuID() == MenuType.MENU_CREATEPARTY) {
            if (EngineGlobals.messageLoopWithWait())
                continue;

            animTimer.tick(); // This one is used for animations.

            CreateParty_EventLoop();
            render.BeginScene2D();
            GUI_UpdateWindows();
            render.Present();
            if (uGameState == GameState.GAME_FINISHED) { // if click Esc in PlayerCreation Window
                party_not_creation_flag = true;
                SetCurrentMenuID(MenuType.MENU_MAIN);
                continue;
            }
            if (uGameState == GameState.GAME_STATE_STARTING_NEW_GAME) { // if click OK in PlayerCreation Window
                uGameState = GameState.GAME_STATE_PLAYING;
                SetCurrentMenuID(MenuType.MENU_NEWGAME);
            }
        }

        pGUIWindow_CurrentMenu = GUIWindow.release(pGUIWindow_CurrentMenu);

        item.Reset();
        for (int i = 0; i < 4; ++i) {
            OeCharacter character = pParty.pCharacters[i];
            if (character.classType == CharacterClass.CLASS_KNIGHT)
                character.sResMagicBase = 10;
            // TODO(pskelton): why just CHARACTER_BUFF_RESIST_WATER?
            character.pCharacterBuffs.get(CharacterBuff.CHARACTER_BUFF_RESIST_WATER).Reset();
            for (MagicSchool page : allMagicSchools()) {
                if (character.pActiveSkills.get(skillForMagicSchool(page)).exists()) {
                    character.lastOpenedSpellbookPage = page;
                    break;
                }
            }
            pItemTable.generateItem(ItemTreasureLevel.ITEM_TREASURE_LEVEL_2, RandomItemType.RANDOM_ITEM_RING, item);
            character.inventory.add(item);

            character.health = character.GetMaxHealth();
            character.mana = character.GetMaxMana();
            for (Skill j : allSkills()) {
                if (!character.pActiveSkills.get(j).exists())
                    continue;

                addStartingEquipment(character, j);

                for (InventoryEntry entry : character.inventory.entries())
                    entry.get().SetIdentified();
            }
        }

        pAudioPlayer.stopSounds();
        return party_not_creation_flag;
    }

    private static void addStartingEquipment(OeCharacter character, Skill skill) {
        switch (skill) {
            case SKILL_STAFF -> addItem(character, ItemId.ITEM_STAFF);
            case SKILL_SWORD -> addItem(character, ItemId.ITEM_CRUDE_LONGSWORD);
            case SKILL_DAGGER -> addItem(character, ItemId.ITEM_DAGGER);
            case SKILL_AXE -> addItem(character, ItemId.ITEM_CRUDE_AXE);
            case SKILL_SPEAR -> addItem(character, ItemId.ITEM_CRUDE_SPEAR);
            case SKILL_BOW -> addItem(character, ItemId.ITEM_CROSSBOW);
            case SKILL_MACE -> addItem(character, ItemId.ITEM_MACE);
            case SKILL_BLASTER -> MM_ERROR("No blasters at startup :p");
            case SKILL_SHIELD -> addItem(character, ItemId.ITEM_WOODEN_BUCKLER);
            case SKILL_LEATHER -> addItem(character, ItemId.ITEM_LEATHER_ARMOR);
            case SKILL_CHAIN -> addItem(character, ItemId.ITEM_CHAIN_MAIL);
            case SKILL_PLATE -> addItem(character, ItemId.ITEM_PLATE_ARMOR);
            case SKILL_FIRE -> {
                addItem(character, ItemId.ITEM_SPELLBOOK_FIRE_BOLT);
                character.bHaveSpell.set(SpellId.SPELL_FIRE_TORCH_LIGHT, true);
            }
            case SKILL_AIR -> {
                addItem(character, ItemId.ITEM_SPELLBOOK_FEATHER_FALL);
                character.bHaveSpell.set(SpellId.SPELL_AIR_WIZARD_EYE, true);
            }
            case SKILL_WATER -> {
                addItem(character, ItemId.ITEM_SPELLBOOK_POISON_SPRAY);
                character.bHaveSpell.set(SpellId.SPELL_WATER_AWAKEN, true);
            }
            case SKILL_EARTH -> {
                addItem(character, ItemId.ITEM_SPELLBOOK_SLOW);
                character.bHaveSpell.set(SpellId.SPELL_EARTH_STUN, true);
            }
            case SKILL_SPIRIT -> {
                addItem(character, ItemId.ITEM_SPELLBOOK_BLESS);
                character.bHaveSpell.set(SpellId.SPELL_SPIRIT_DETECT_LIFE, true);
            }
            case SKILL_MIND -> {
                addItem(character, ItemId.ITEM_SPELLBOOK_MIND_BLAST);
                character.bHaveSpell.set(SpellId.SPELL_MIND_REMOVE_FEAR, true);
            }
            case SKILL_BODY -> {
                addItem(character, ItemId.ITEM_SPELLBOOK_HEAL);
                character.bHaveSpell.set(SpellId.SPELL_BODY_CURE_WEAKNESS, true);
            }
            case SKILL_LIGHT, SKILL_DARK -> MM_ERROR("No light/dark magic at startup");
            case SKILL_DIPLOMACY -> MM_ERROR("No diplomacy in mm7 (yet)");
            case SKILL_ITEM_ID, SKILL_REPAIR, SKILL_MEDITATION, SKILL_PERCEPTION, SKILL_TRAP_DISARM,
                    SKILL_LEARNING -> {
                addItem(character, ItemId.ITEM_POTION_BOTTLE);
                addItem(character, grng.randomSample(allLevel1Reagents()));
            }
            case SKILL_DODGE -> addItem(character, ItemId.ITEM_LEATHER_BOOTS);
            case SKILL_UNARMED -> addItem(character, ItemId.ITEM_GAUNTLETS);
            case SKILL_CLUB -> {
                // addItem(character, ItemId.ITEM_CLUB);
            }
            default -> {}
        }
    }

    private static void addItem(OeCharacter character, ItemId itemId) {
        character.inventory.add(new Item(itemId));
    }
}
