package org.jenroth.gui.ui;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Skill;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIFont;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.io.WindowInputStatus;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.string.Format;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.LstrId.*;
import static org.jenroth.engine.Mm7_data.pPlayerPortraitsNames;
import static org.jenroth.engine.Mm7_data.uPlayerCreationUI_NameEditCharacter;
import static org.jenroth.engine.Mm7_data.uPlayerCreationUI_SelectedCharacter;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.Attribute.*;
import static org.jenroth.engine.objects.CharacterClass.*;
import static org.jenroth.gui.ButtonType.BUTTON_TYPE_NORMAL;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.gui.UIMessageType.*;
import static org.jenroth.gui.ui.UIPartyCreation.*;
import static org.jenroth.library.color.ColorTable.colorTable;

public class GUIWindow_PartyCreation extends GUIWindow {
    private static final int ARROW_SPIN_PERIOD_MS = 475;

    protected final GraphicsImage main_menu_background;
    protected final GUIFont ui_partycreation_font;

    //----- (0049695A) --------------------------------------------------------
    public GUIWindow_PartyCreation() {
        super(WindowType.WINDOW_PARTY_CREATION, new Vec2i(0, 0), render.GetRenderDimensions());
        engine._messageQueue.clear();
        errorMessageExpireTime = new Duration(); // Clear any lingering error popup from previous session.

        main_menu_background = assets.getIcon("makeme.pcx");

        current_screen_type = ScreenType.SCREEN_PARTY_CREATION;
        uPlayerCreationUI_SelectedCharacter = 0;
        int v0 = assets.pFontCreate.GetHeight() - 2;

        ui_partycreation_class_icons[0] = assets.getIcon("IC_KNIGHT");
        ui_partycreation_class_icons[1] = assets.getIcon("IC_THIEF");
        ui_partycreation_class_icons[2] = assets.getIcon("IC_MONK");
        ui_partycreation_class_icons[3] = assets.getIcon("IC_PALAD");
        ui_partycreation_class_icons[4] = assets.getIcon("IC_ARCH");
        ui_partycreation_class_icons[5] = assets.getIcon("IC_RANGER");
        ui_partycreation_class_icons[6] = assets.getIcon("IC_CLER");
        ui_partycreation_class_icons[7] = assets.getIcon("IC_DRUID");
        ui_partycreation_class_icons[8] = assets.getIcon("IC_SORC");

        ui_partycreation_top = assets.getIcon("MAKETOP");
        ui_partycreation_sky_scroller = assets.getIcon("MAKESKY");

        ui_partycreation_character_frame = assets.getIcon("aframe1");

        for (int uX = 0; uX < 22; ++uX)
            ui_partycreation_portraits[uX] = assets.getIcon(Format.format("{}01", pPlayerPortraitsNames[uX]));

        ui_partycreation_minus = assets.getIcon("buttminu");
        ui_partycreation_plus = assets.getIcon("buttplus");
        ui_partycreation_right = assets.getIcon("presrigh");
        ui_partycreation_left = assets.getIcon("presleft");

        // sprites number go from (1 to 19)
        assert ui_partycreation_arrow_l.length == 19;
        assert ui_partycreation_arrow_r.length == 19;
        for (int i = 0; i < ui_partycreation_arrow_l.length; ++i) {
            ui_partycreation_arrow_l[i] = assets.getIcon(Format.format("arrowl{}", i + 1));
            ui_partycreation_arrow_r[i] = assets.getIcon(Format.format("arrowr{}", i + 1));
        }

        int uX = 8;
        for (int characterIndex = 0; characterIndex < 4; characterIndex++) {
            CreateButton(new Vec2i(uX, 120), new Sizei(145, 25), BUTTON_TYPE_NORMAL, 0,
                    UIMSG_PlayerCreationChangeName, characterIndex);
            uX += 158;
        }

        Sizei arrowSize = new Sizei(11, 13);
        int[] leftX = {10, 169, 327, 486};
        int[] rightX = {74, 233, 391, 549};
        for (int i = 0; i < 4; i++)
            pCreationUI_BtnPressLeft[i] = CreateButton(new Vec2i(leftX[i], 32), arrowSize, BUTTON_TYPE_NORMAL, 0,
                    UIMSG_PlayerCreation_FacePrev, i, InputAction.INPUT_ACTION_INVALID, "", ui_partycreation_left);
        for (int i = 0; i < 4; i++)
            pCreationUI_BtnPressRight[i] = CreateButton(new Vec2i(rightX[i], 32), arrowSize, BUTTON_TYPE_NORMAL, 0,
                    UIMSG_PlayerCreation_FaceNext, i, InputAction.INPUT_ACTION_INVALID, "", ui_partycreation_right);
        for (int i = 0; i < 4; i++)
            pCreationUI_BtnPressLeft2[i] = CreateButton(new Vec2i(leftX[i], 103), arrowSize, BUTTON_TYPE_NORMAL, 0,
                    UIMSG_PlayerCreation_VoicePrev, i, InputAction.INPUT_ACTION_INVALID, "", ui_partycreation_left);
        for (int i = 0; i < 4; i++)
            pCreationUI_BtnPressRight2[i] = CreateButton(new Vec2i(rightX[i], 103), arrowSize, BUTTON_TYPE_NORMAL, 0,
                    UIMSG_PlayerCreation_VoiceNext, i, InputAction.INPUT_ACTION_INVALID, "", ui_partycreation_right);

        uX = 8;
        for (int characterIndex = 0; characterIndex < 4; characterIndex++) {
            CreateButton(new Vec2i(uX, 308), new Sizei(150, v0), BUTTON_TYPE_NORMAL, 0, UIMSG_48, characterIndex);
            CreateButton(new Vec2i(uX, v0 + 308), new Sizei(150, v0), BUTTON_TYPE_NORMAL, 0, UIMSG_49, characterIndex);
            CreateButton(Format.format("PartyCreation_RemoveSkill3_{}", characterIndex), new Vec2i(uX, 2 * v0 + 308),
                    new Sizei(150, v0), BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreationRemoveUpSkill, characterIndex);
            CreateButton(Format.format("PartyCreation_RemoveSkill4_{}", characterIndex), new Vec2i(uX, 3 * v0 + 308),
                    new Sizei(150, v0), BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreationRemoveDownSkill, characterIndex);
            uX += 158;
        }

        Sizei attributeAreaSize = new Sizei(153, 365);
        CreateButton(new Vec2i(5, 21), attributeAreaSize, BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreation_SelectAttribute,
                0, InputAction.INPUT_ACTION_SELECT_CHAR_1);
        CreateButton(new Vec2i(163, 21), attributeAreaSize, BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreation_SelectAttribute,
                1, InputAction.INPUT_ACTION_SELECT_CHAR_2);
        CreateButton(new Vec2i(321, 21), attributeAreaSize, BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreation_SelectAttribute,
                2, InputAction.INPUT_ACTION_SELECT_CHAR_3);
        CreateButton(new Vec2i(479, 21), attributeAreaSize, BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreation_SelectAttribute,
                3, InputAction.INPUT_ACTION_SELECT_CHAR_4);

        uX = 23;
        int uControlParam = 2;
        do {
            for (int row = 0; row < 7; row++)
                CreateButton(new Vec2i(uX, row * v0 + 169), new Sizei(120, 20), BUTTON_TYPE_NORMAL, 0, UIMSG_0,
                        uControlParam - 2 + row);

            uControlParam += 7;
            uX += 158;
        } while (uControlParam < 30);

        setKeyboardControlGroup(28, true, 7, 40);

        Sizei classSize = new Sizei(65, v0);
        CreateButton(new Vec2i(323, 417), classSize, BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreationSelectClass, 0);
        CreateButton(new Vec2i(323, v0 + 417), classSize, BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreationSelectClass, 0xC);
        CreateButton(new Vec2i(323, 2 * v0 + 417), classSize, BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreationSelectClass,
                0x14);
        CreateButton(new Vec2i(388, 417), classSize, BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreationSelectClass, 0x18);
        CreateButton(new Vec2i(388, v0 + 417), classSize, BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreationSelectClass, 0x1C);
        CreateButton(new Vec2i(388, 2 * v0 + 417), classSize, BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreationSelectClass,
                0x20);
        CreateButton(new Vec2i(453, 417), classSize, BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreationSelectClass, 0x10);
        CreateButton(new Vec2i(453, v0 + 417), classSize, BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreationSelectClass, 8);
        CreateButton(new Vec2i(453, 2 * v0 + 417), classSize, BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreationSelectClass,
                4);

        uControlParam = 0;
        do {
            uX = -5;
            if (uControlParam <= 3)
                uX = 0;
            CreateButton(new Vec2i(100 * (uControlParam / 3) + uX + 17, v0 * (uControlParam % 3) + 417),
                    new Sizei(100, v0), BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreationSelectActiveSkill, uControlParam);
            ++uControlParam;
        } while (uControlParam < 9);

        ui_partycreation_buttmake = assets.getIcon("BUTTMAKE");
        ui_partycreation_buttmake2 = assets.getIcon("BUTTMAKE2");

        pPlayerCreationUI_BtnOK = CreateButton("PartyCreation_OK", new Vec2i(580, 431), new Sizei(51, 39),
                BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreationClickOK, 0, InputAction.INPUT_ACTION_PARTY_CREATION_DONE,
                "", ui_partycreation_buttmake);
        pPlayerCreationUI_BtnReset = CreateButton("PartyCreation_Clear", new Vec2i(527, 431), new Sizei(51, 39),
                BUTTON_TYPE_NORMAL, 0, UIMSG_PlayerCreationClickReset, 0,
                InputAction.INPUT_ACTION_PARTY_CREATION_CLEAR, "", ui_partycreation_buttmake2);
        pPlayerCreationUI_BtnMinus = CreateButton(new Vec2i(523, 393), new Sizei(20, 35), BUTTON_TYPE_NORMAL, 0,
                UIMSG_PlayerCreationClickMinus, 0, InputAction.INPUT_ACTION_PARTY_CREATION_DEC, "",
                ui_partycreation_minus);
        pPlayerCreationUI_BtnPlus = CreateButton(new Vec2i(613, 393), new Sizei(20, 35), BUTTON_TYPE_NORMAL, 0,
                UIMSG_PlayerCreationClickPlus, 1, InputAction.INPUT_ACTION_PARTY_CREATION_INC, "",
                ui_partycreation_plus);

        ui_partycreation_font = GUIFont.LoadFont("cchar.fnt");
    }

    @Override
    public void close() {
        assets.evict(main_menu_background);
        ui_partycreation_font.close();
        super.close();
    }

    //----- (00495B39) --------------------------------------------------------
    // void PlayerCreationUI_Draw()
    @Override
    public void Update() {
        // move sky
        render.BeginScene2D();
        render.DrawQuad2D(main_menu_background, new Vec2i(0, 0));
        int sky_slider_anim_timer = (int) ((animTimer.time().realtimeSecondsFloat() * 640.0 / 20) % 640.0);
        render.DrawQuad2D(ui_partycreation_sky_scroller, new Vec2i(sky_slider_anim_timer, 2));
        render.DrawQuad2D(ui_partycreation_sky_scroller, new Vec2i(sky_slider_anim_timer - 640, 2));
        render.DrawQuad2D(ui_partycreation_top, new Vec2i(0, 0));

        GUIWindow menu = pGUIWindow_CurrentMenu;
        uPlayerCreationUI_SelectedCharacter = (menu.pCurrentPosActiveItem - menu.pStartingPosActiveItem) / 7;
        int pX = switch (uPlayerCreationUI_SelectedCharacter) {
            case 0 -> 12;
            case 1 -> 171;
            case 2 -> 329;
            case 3 -> 488;
            default -> {
                assert false;
                yield 0;
            }
        };

        int pTextCenter = ui_partycreation_font.AlignText_Center(640, localization.str(LSTR_C_R_E_A_T_E_P_A_R_T_Y));
        DrawText(ui_partycreation_font, new Vec2i(pTextCenter + 1, 0), colorTable.White,
                localization.str(LSTR_C_R_E_A_T_E_P_A_R_T_Y), menu.frameRect);

        render.DrawQuad2D(ui_partycreation_portraits[pParty.pCharacters[0].uCurrentFace], new Vec2i(17, 35));
        render.DrawQuad2D(ui_partycreation_portraits[pParty.pCharacters[1].uCurrentFace], new Vec2i(176, 35));
        render.DrawQuad2D(ui_partycreation_portraits[pParty.pCharacters[2].uCurrentFace], new Vec2i(335, 35));
        render.DrawQuad2D(ui_partycreation_portraits[pParty.pCharacters[3].uCurrentFace], new Vec2i(494, 35));

        // arrows
        render.DrawQuad2D(ui_partycreation_character_frame, new Vec2i(pX, 29));
        GUIButton uPosActiveItem = menu.GetControl(menu.pCurrentPosActiveItem);
        // cycle arrows backwards
        int arrowAnimTextureNum = (int) (ui_partycreation_arrow_l.length - 1
                - (animTimer.time().realtimeMilliseconds() % ARROW_SPIN_PERIOD_MS)
                / (ARROW_SPIN_PERIOD_MS / ui_partycreation_arrow_l.length));
        Recti activeRect = uPosActiveItem.rect;
        render.DrawQuad2D(ui_partycreation_arrow_l[arrowAnimTextureNum],
                new Vec2i(activeRect.x() + activeRect.w() - 4, activeRect.y()));
        render.DrawQuad2D(ui_partycreation_arrow_r[arrowAnimTextureNum],
                new Vec2i(activeRect.x() - 12, activeRect.y()));

        // TODO(captainurist): #unicode this won't work with a Russian localization.
        String pText = Ascii.toUpper(localization.str(LSTR_SKILLS));

        int pIntervalX = 18;
        int pIntervalY = assets.pFontCreate.GetHeight() - 2;
        int uX = 32;
        int pX_Numbers = 640 - 147; // 493

        for (int i = 0; i < 4; ++i) {
            OeCharacter character = pParty.pCharacters[i];
            DrawText(assets.pFontCreate, new Vec2i(pIntervalX + 73, 100), colorTable.White,
                    localization.expand(localization.className(character.classType)), menu.frameRect);
            render.DrawQuad2D(ui_partycreation_class_icons[character.classType.value() / 4],
                    new Vec2i(pIntervalX + 77, 50));

            if (menu.keyboard_input_status != WindowInputStatus.WINDOW_INPUT_NONE
                    && uPlayerCreationUI_NameEditCharacter == i) {
                switch (menu.keyboard_input_status) {
                    case WINDOW_INPUT_IN_PROGRESS -> { // press name panel
                        int v17 = menu.DrawTextInRect(assets.pFontCreate,
                                new Vec2i(159 * uPlayerCreationUI_NameEditCharacter + 18, 124), colorTable.White,
                                deps.GetTextInput(), 120, 1);
                        DrawFlashingInputCursor(159 * uPlayerCreationUI_NameEditCharacter + v17 + 20, 124,
                                assets.pFontCreate, menu.frameRect);
                    }
                    case WINDOW_INPUT_CONFIRMED -> { // press enter
                        menu.keyboard_input_status = WindowInputStatus.WINDOW_INPUT_NONE;
                        String input = deps.GetTextInput();
                        int v126 = 0;
                        for (int j = 0; j < input.length(); ++j) // edit name
                            if (input.charAt(j) == ' ')
                                ++v126;
                        if (!input.isEmpty() && v126 != input.length())
                            character.name = input;
                        menu.DrawTextInRect(assets.pFontCreate, new Vec2i(pIntervalX, 124), colorTable.White,
                                character.name, 130, 0);
                    }
                    default -> {}
                }
            } else {
                menu.DrawTextInRect(assets.pFontCreate, new Vec2i(pIntervalX, 124), colorTable.White, character.name,
                        130, 0);
            }

            String pRaceName = character.GetRaceName();
            menu.DrawTextInRect(assets.pFontCreate, new Vec2i(pIntervalX + 72, pIntervalY + 12), colorTable.White,
                    pRaceName, 130, 0);

            pTextCenter = assets.pFontCreate.AlignText_Center(150, pText);
            DrawText(assets.pFontCreate, new Vec2i(pTextCenter + uX - 24, 291), colorTable.Tacha, pText,
                    menu.frameRect); // Skills

            int posY = 169;

            String str1 = Format.format("{}\r{:03}{}", localization.str(LSTR_MIGHT), pX_Numbers,
                    character.GetActualMight());
            Color pStatColor = character.GetStatColor(ATTRIBUTE_MIGHT);
            DrawText(assets.pFontCreate, new Vec2i(uX, posY), pStatColor, str1, menu.frameRect);

            String str2 = Format.format("{}\r{:03}{}", localization.str(LSTR_INTELLECT), pX_Numbers,
                    character.GetActualIntelligence());
            pStatColor = character.GetStatColor(ATTRIBUTE_INTELLIGENCE);
            DrawText(assets.pFontCreate, new Vec2i(uX, pIntervalY + posY), pStatColor, str2, menu.frameRect);

            String str3 = Format.format("{}\r{:03}{}", localization.str(LSTR_PERSONALITY), pX_Numbers,
                    character.GetActualPersonality());
            pStatColor = character.GetStatColor(ATTRIBUTE_PERSONALITY);
            DrawText(assets.pFontCreate, new Vec2i(uX, 2 * pIntervalY + posY), pStatColor, str3, menu.frameRect);

            String str4 = Format.format("{}\r{:03}{}", localization.str(LSTR_ENDURANCE), pX_Numbers,
                    character.GetActualEndurance());
            pStatColor = character.GetStatColor(ATTRIBUTE_ENDURANCE);
            DrawText(assets.pFontCreate, new Vec2i(uX, 3 * pIntervalY + posY), pStatColor, str4, menu.frameRect);

            String str5 = Format.format("{}\r{:03}{}", localization.str(LSTR_ACCURACY), pX_Numbers,
                    character.GetActualAccuracy());
            pStatColor = character.GetStatColor(ATTRIBUTE_ACCURACY);
            DrawText(assets.pFontCreate, new Vec2i(uX, 4 * pIntervalY + posY), pStatColor, str5, menu.frameRect);

            String str6 = Format.format("{}\r{:03}{}", localization.str(LSTR_SPEED), pX_Numbers,
                    character.GetActualSpeed());
            pStatColor = character.GetStatColor(ATTRIBUTE_SPEED);
            DrawText(assets.pFontCreate, new Vec2i(uX, 5 * pIntervalY + posY), pStatColor, str6, menu.frameRect);

            String str7 = Format.format("{}\r{:03}{}", localization.str(LSTR_LUCK), pX_Numbers,
                    character.GetActualLuck());
            pStatColor = character.GetStatColor(ATTRIBUTE_LUCK);
            DrawText(assets.pFontCreate, new Vec2i(uX, 6 * pIntervalY + posY), pStatColor, str7, menu.frameRect);

            posY = 311;

            for (int order = 0; order < 4; order++) {
                Skill pSkillsType = character.GetSkillIdxByOrder(order);
                pTextCenter = assets.pFontCreate.AlignText_Center(150, localization.skillName(pSkillsType));
                String str = Format.format("\t{:03}{}", pTextCenter, localization.skillName(pSkillsType));
                Color pColorText = colorTable.White;
                if (order >= 2) {
                    pColorText = colorTable.Green;
                    if (pSkillsType == Skill.SKILL_INVALID)
                        pColorText = colorTable.Aqua;
                }
                DrawText(assets.pFontCreate, new Vec2i(uX - 24, order * pIntervalY + posY), pColorText, str,
                        menu.frameRect);
            }

            pIntervalX += 159;
            pX_Numbers -= 158;
            uX += 158;
        }

        // TODO(captainurist): #unicode this won't work for Russian localization.
        pText = Ascii.toUpper(localization.str(LSTR_CLASS));

        CharacterClass uClassType = pParty.pCharacters[uPlayerCreationUI_SelectedCharacter].classType;
        pTextCenter = assets.pFontCreate.AlignText_Center(193, pText);
        DrawText(assets.pFontCreate, new Vec2i(pTextCenter + 324, 395), colorTable.Tacha, pText,
                menu.frameRect); // Classes

        drawClassName(uClassType, CLASS_KNIGHT, 323, 417);
        drawClassName(uClassType, CLASS_PALADIN, 323, pIntervalY + 417);
        drawClassName(uClassType, CLASS_RANGER, 323, 2 * pIntervalY + 417);
        drawClassName(uClassType, CLASS_CLERIC, 388, 417);
        drawClassName(uClassType, CLASS_DRUID, 388, pIntervalY + 417);
        drawClassName(uClassType, CLASS_SORCERER, 388, 2 * pIntervalY + 417);
        drawClassName(uClassType, CLASS_ARCHER, 453, 417);
        drawClassName(uClassType, CLASS_MONK, 453, pIntervalY + 417);
        drawClassName(uClassType, CLASS_THIEF, 453, 2 * pIntervalY + 417);

        pTextCenter = assets.pFontCreate.AlignText_Center(236, localization.str(LSTR_AVAILABLE_SKILLS));
        DrawText(assets.pFontCreate, new Vec2i(pTextCenter + 37, 395), colorTable.Tacha,
                localization.str(LSTR_AVAILABLE_SKILLS), menu.frameRect);
        for (int i = 0; i < 9; ++i) {
            OeCharacter character = pParty.pCharacters[uPlayerCreationUI_SelectedCharacter];
            Skill pSkillId = character.GetSkillIdxByOrder(i + 4);
            pText = trimSkillName(localization.skillName(pSkillId));

            int pCorrective = -10; // -5
            Color pColorText = colorTable.Aqua;
            if (!character.pActiveSkills.get(pSkillId).exists())
                pColorText = colorTable.White;

            pTextCenter = assets.pFontCreate.AlignText_Center(100, pText);
            DrawText(assets.pFontCreate,
                    new Vec2i(100 * (i / 3) + pTextCenter + pCorrective + 17, pIntervalY * (i % 3) + 417), pColorText,
                    pText, menu.frameRect);
        }

        pTextCenter = assets.pFontCreate.AlignText_Center(0x5C, localization.str(LSTR_BONUS_1));
        DrawText(assets.pFontCreate, new Vec2i(pTextCenter + 533, 394), colorTable.Tacha,
                localization.str(LSTR_BONUS_1), menu.frameRect);

        // force draw so overlays dont get muddled
        render.DrawTwodVerts();
        render.EndTextNew();

        int pBonusNum = OeCharacter.CharacterCreation_GetUnspentAttributePointCount();

        String unspent_attribute_bonus_label = Format.format("{}", pBonusNum);
        pTextCenter = assets.pFontCreate.AlignText_Center(84, unspent_attribute_bonus_label);
        DrawText(assets.pFontCreate, new Vec2i(pTextCenter + 530, 410), colorTable.White,
                unspent_attribute_bonus_label, menu.frameRect);

        if (errorMessageExpireTime.compareTo(animTimer.time()) > 0) {
            String sHint = pBonusNum < 0 ? localization.str(LSTR_YOU_CANT_SPEND_MORE_THAN_50_POINTS)
                    : localization.str(LSTR_CREATE_PARTY_CANNOT_BE_COMPLETED_UNLESS);
            Recti popupRect = new Recti(170, 140, 300, 100);
            DrawMessageBox(popupRect, sHint);
        }

        // force draw so overlays dont get muddled
        render.DrawTwodVerts();
        render.EndTextNew();
    }

    private static void drawClassName(CharacterClass selectedClass, CharacterClass classType, int x, int y) {
        Color pColorText = colorTable.Aqua;
        if (selectedClass != classType)
            pColorText = colorTable.White;
        int pTextCenter = assets.pFontCreate.AlignText_Center(65, localization.className(classType));
        DrawText(assets.pFontCreate, new Vec2i(pTextCenter + x, y), pColorText, localization.className(classType),
                pGUIWindow_CurrentMenu.frameRect);
    }

    private static String trimSkillName(String name) {
        // trim skills that are too long
        if (name.length() > 13)
            name = name.substring(0, 12);
        if (name.equals("Body Building"))
            name = "Body Build";
        if (name.startsWith(" "))
            name = "";
        return name;
    }
}
