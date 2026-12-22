package org.jenroth.gui.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.jenroth.engine.LstrId;
import org.jenroth.engine.data.AwardId;
import org.jenroth.engine.objects.Attribute;
import org.jenroth.engine.objects.DamageType;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.OnButtonClick3;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.math.MathUtils;
import org.jenroth.utility.string.Format;

import static org.jenroth.engine.ArenaLevel.ARENA_LEVEL_KNIGHT;
import static org.jenroth.engine.ArenaLevel.ARENA_LEVEL_LORD;
import static org.jenroth.engine.ArenaLevel.ARENA_LEVEL_PAGE;
import static org.jenroth.engine.ArenaLevel.ARENA_LEVEL_SQUIRE;
import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Localization.NameAndTitle;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.LstrId.*;
import static org.jenroth.engine.Mm7_data.dword_507CC0_activ_ch;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.data.AwardEnumFunctions.allAwards;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.CharacterEnumFunctions.allArmorSkills;
import static org.jenroth.engine.objects.CharacterEnumFunctions.allMagicSkills;
import static org.jenroth.engine.objects.CharacterEnumFunctions.allMiscSkills;
import static org.jenroth.engine.objects.CharacterEnumFunctions.allWeaponSkills;
import static org.jenroth.engine.objects.ItemEnumFunctions.resistanceForDamageType;
import static org.jenroth.engine.tables.AwardTable.pAwards;
import static org.jenroth.gui.GUIButton.*;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.gui.ui.UICharacter.*;
import static org.jenroth.gui.ui.UIGame.GetConditionDrawColor;
import static org.jenroth.gui.ui.UIGame.UI_GetHealthManaAndOtherQualitiesStringColor;
import static org.jenroth.library.color.ColorTable.colorTable;

public class GUIWindow_CharacterRecord extends GUIWindow {
    private boolean _awardsScrollBarCreated = false;
    private int _awardsCharacterId = -1;
    private int _startAwardElem = 0;
    private int _scrollableAwardSteps = 0;
    private boolean _awardLimitReached = false;
    private final List<AwardId> _achievedAwardsList = new ArrayList<>();

    public GUIWindow_CharacterRecord(ScreenType screen) {
        super(WindowType.WINDOW_CHARACTER_RECORD, new Vec2i(0, 0), render.GetRenderDimensions());
        gameTimer.setPaused(true);
        bRingsShownInCharScreen = 0;
        CharacterUI_LoadPaperdollTextures();
        current_screen_type = screen;

        pCharacterScreen_StatsBtn = CreateButton(pViewport.topLeft().plus(new Vec2i(12, 308)),
                paperdoll_dbrds[9].size(), ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickStatsBtn, 0,
                InputAction.INPUT_ACTION_OPEN_STATS, localization.str(LSTR_STATS),
                paperdoll_dbrds[10], paperdoll_dbrds[9]);
        pCharacterScreen_SkillsBtn = CreateButton(pViewport.topLeft().plus(new Vec2i(102, 308)),
                paperdoll_dbrds[7].size(), ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickSkillsBtn, 0,
                InputAction.INPUT_ACTION_OPEN_SKILLS, localization.str(LSTR_SKILLS),
                paperdoll_dbrds[8], paperdoll_dbrds[7]);
        pCharacterScreen_InventoryBtn = CreateButton(pViewport.topLeft().plus(new Vec2i(192, 308)),
                paperdoll_dbrds[5].size(), ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickInventoryBtn, 0,
                InputAction.INPUT_ACTION_OPEN_INVENTORY, localization.str(LSTR_INVENTORY),
                paperdoll_dbrds[6], paperdoll_dbrds[5]);
        pCharacterScreen_AwardsBtn = CreateButton(pViewport.topLeft().plus(new Vec2i(282, 308)),
                paperdoll_dbrds[3].size(), ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickAwardsBtn, 0,
                InputAction.INPUT_ACTION_OPEN_AWARDS, localization.str(LSTR_AWARDS),
                paperdoll_dbrds[4], paperdoll_dbrds[3]);
        pCharacterScreen_ExitBtn = CreateButton(pViewport.topLeft().plus(new Vec2i(371, 308)),
                paperdoll_dbrds[1].size(), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_ClickExitCharacterWindowBtn, 0, InputAction.INPUT_ACTION_INVALID,
                localization.str(LSTR_EXIT_DIALOGUE), paperdoll_dbrds[2], paperdoll_dbrds[1]);
        CreateButton(new Vec2i(0, 0), new Sizei(476, 345), ButtonType.BUTTON_TYPE_NORMAL, 122,
                UIMessageType.UIMSG_InventoryLeftClick, 0);
        pCharacterScreen_DetalizBtn = CreateButton(new Vec2i(600, 300), new Sizei(30, 30),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ChangeDetaliz, 0,
                InputAction.INPUT_ACTION_INVALID, localization.str(LSTR_DETAIL_TOGGLE));
        pCharacterScreen_DollBtn = CreateButton(new Vec2i(476, 0), new Sizei(164, 345),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickPaperdoll, 0);

        CreateCharacterButtons();

        fillAwardsData();

        ui_character_skills_background = assets.getIcon("fr_skill");
        ui_character_awards_background = assets.getIcon("fr_award");
        ui_character_stats_background = assets.getIcon("fr_stats");
        ui_character_inventory_background_strip = assets.getIcon("fr_strip");

        scrollstop = assets.getIcon("con_x");
    }

    public void releaseAwardsScrollBar() {
        if (_awardsScrollBarCreated) {
            _awardsScrollBarCreated = false;
            pBtn_Scroll.Release();
            pBtn_Up.Release();
            pBtn_Down.Release();
            pBtn_Down = null;
            pBtn_Up = null;
            for (GUIButton pButton : pGUIWindow_CurrentMenu.vButtons)
                if (pButton.msg == UIMessageType.UIMSG_InventoryLeftClick)
                    pButton.rect = savedInventoryLeftClickButtonRect;
        }
    }

    public void createAwardsScrollBar() {
        if (!_awardsScrollBarCreated) {
            _awardsScrollBarCreated = true;
            for (GUIButton pButton : pGUIWindow_CurrentMenu.vButtons) {
                if (pButton.msg == UIMessageType.UIMSG_InventoryLeftClick) {
                    savedInventoryLeftClickButtonRect = pButton.rect;
                    pButton.rect = new Recti();
                }
            }
            pBtn_Up = pGUIWindow_CurrentMenu.CreateButton(new Vec2i(438, 46), ui_ar_up_up.size(),
                    ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickAwardsUpBtn, 0,
                    InputAction.INPUT_ACTION_INVALID, "", ui_ar_up_up, ui_ar_up_dn);
            pBtn_Down = pGUIWindow_CurrentMenu.CreateButton(new Vec2i(438, 292), ui_ar_dn_up.size(),
                    ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickAwardsDownBtn, 0,
                    InputAction.INPUT_ACTION_INVALID, "", ui_ar_dn_up, ui_ar_dn_dn);
            pBtn_Scroll = pGUIWindow_CurrentMenu.CreateButton(new Vec2i(440, 62), new Sizei(16, 232),
                    ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickAwardScrollBar, 0,
                    InputAction.INPUT_ACTION_INVALID, "");
        }
    }

    @Override
    public void Update() {
        if (!pParty.hasActiveCharacter())
            return;
        OeCharacter player = pParty.activeCharacter();

        switch (current_character_screen_window) {
            case WINDOW_CHARACTER_STATS: {
                CharacterUI_ReleaseButtons();
                releaseAwardsScrollBar();
                CharacterUI_StatsTab_Draw(player);
                render.DrawQuad2D(assets.getIcon("ib-cd1-d"), pCharacterScreen_StatsBtn.rect.topLeft());
                break;
            }
            case WINDOW_CHARACTER_SKILLS: {
                if (dword_507CC0_activ_ch != pParty.activeCharacterIndex()) {
                    CharacterUI_ReleaseButtons();
                    CharacterUI_SkillsTab_CreateButtons();
                }
                releaseAwardsScrollBar();
                CharacterUI_SkillsTab_Draw(player);
                render.DrawQuad2D(assets.getIcon("ib-cd2-d"), pCharacterScreen_SkillsBtn.rect.topLeft());
                break;
            }
            case WINDOW_CHARACTER_AWARDS: {
                CharacterUI_ReleaseButtons();
                createAwardsScrollBar();
                CharacterUI_AwardsTab_Draw(player);
                render.DrawQuad2D(assets.getIcon("ib-cd4-d"), pCharacterScreen_AwardsBtn.rect.topLeft());
                break;
            }
            case WINDOW_CHARACTER_INVENTORY: {
                CharacterUI_ReleaseButtons();
                releaseAwardsScrollBar();
                CharacterUI_InventoryTab_Draw(player, false);
                render.DrawQuad2D(assets.getIcon("ib-cd3-d"), pCharacterScreen_InventoryBtn.rect.topLeft());
                break;
            }
            default:
                assert false;
                break;
        }

        if (bRingsShownInCharScreen != 0) {
            CharacterUI_DrawPaperdollWithRingOverlay(player);
        } else {
            CharacterUI_DrawPaperdoll(player);
        }
    }

    public void ShowStatsTab() {
        current_character_screen_window = WindowType.WINDOW_CHARACTER_STATS;
        CharacterUI_ReleaseButtons();
        releaseAwardsScrollBar();
        new OnButtonClick3(WindowType.WINDOW_CHARACTER_STATS,
                pCharacterScreen_StatsBtn.rect.topLeft(), new Sizei(0, 0), pCharacterScreen_StatsBtn);
    }

    public void ShowSkillsTab() {
        current_character_screen_window = WindowType.WINDOW_CHARACTER_SKILLS;
        CharacterUI_ReleaseButtons();
        releaseAwardsScrollBar();
        CharacterUI_SkillsTab_CreateButtons();
        new OnButtonClick3(WindowType.WINDOW_CHARACTER_SKILLS,
                pCharacterScreen_SkillsBtn.rect.topLeft(), new Sizei(0, 0), pCharacterScreen_SkillsBtn);
    }

    public void ShowInventoryTab() {
        current_character_screen_window = WindowType.WINDOW_CHARACTER_INVENTORY;
        releaseAwardsScrollBar();
        CharacterUI_ReleaseButtons();
        new OnButtonClick3(WindowType.WINDOW_CHARACTER_INVENTORY,
                pCharacterScreen_InventoryBtn.rect.topLeft(), new Sizei(0, 0), pCharacterScreen_InventoryBtn);
    }

    public void ShowAwardsTab() {
        releaseAwardsScrollBar();
        CharacterUI_ReleaseButtons();
        createAwardsScrollBar();
        current_character_screen_window = WindowType.WINDOW_CHARACTER_AWARDS;
        new OnButtonClick3(WindowType.WINDOW_CHARACTER_AWARDS,
                pCharacterScreen_AwardsBtn.rect.topLeft(), new Sizei(0, 0), pCharacterScreen_AwardsBtn);
        fillAwardsData();
    }

    public void ToggleRingsOverlay() {
        int x, y, w, h;

        bRingsShownInCharScreen ^= 1;
        pCharacterScreen_DetalizBtn.Release();
        pCharacterScreen_DollBtn.Release();
        if (bRingsShownInCharScreen != 0) {
            h = ui_exit_cancel_button_background.height();
            w = ui_exit_cancel_button_background.width();
            y = 445;
            x = 471;
        } else {
            h = 30;
            w = 30;
            y = 300;
            x = 600;
        }
        pCharacterScreen_DetalizBtn = pGUIWindow_CurrentMenu.CreateButton(new Vec2i(x, y), new Sizei(w, h),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ChangeDetaliz, 0,
                InputAction.INPUT_ACTION_INVALID, localization.str(LSTR_DETAIL_TOGGLE));
        pCharacterScreen_DollBtn = pGUIWindow_CurrentMenu.CreateButton(new Vec2i(476, 0), new Sizei(164, 345),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickPaperdoll, 0);
    }

    //----- (00419719) --------------------------------------------------------
    protected void CharacterUI_SkillsTab_Draw(OeCharacter player) {
        render.DrawQuad2D(ui_character_skills_background, new Vec2i(8, 8));

        String str = Format.format(
                "{} {::}{}\f00000\r177{}: {::}{}\f00000", // ^Pv[]
                localization.str(LSTR_SKILLS_FOR),
                ui_character_header_text_color.tag(), player.name,
                localization.str(LSTR_SKILL_POINTS),
                player.uSkillPoints != 0 ? ui_character_bonus_text_color.tag()
                        : ui_character_default_text_color.tag(),
                player.uSkillPoints);
        DrawText(assets.pFontArrus, new Vec2i(24, 18), colorTable.White, str, pGUIWindow_CurrentMenu.frameRect);

        int y = 2 * assets.pFontLucida.GetHeight() + 13;
        y = drawSkillTable(player, 24, y, allWeaponSkills(), 400, localization.str(LSTR_WEAPONS));

        y += 2 * assets.pFontLucida.GetHeight() - 10;
        drawSkillTable(player, 24, y, allMagicSkills(), 400, localization.str(LSTR_MAGIC));

        y = 2 * assets.pFontLucida.GetHeight() + 13;
        y = drawSkillTable(player, 248, y, allArmorSkills(), 177, localization.str(LSTR_ARMOR));

        y += 2 * assets.pFontLucida.GetHeight() - 10;
        drawSkillTable(player, 248, y, allMiscSkills(), 177, localization.str(LSTR_MISC));
    }

    protected String getAchievedAwardsString(int idx) {
        AwardId awardId = _achievedAwardsList.get(idx);
        String text = pAwards.get(awardId).pText;

        // TODO(captainurist): fmt can throw
        String str = switch (awardId.value()) {
            case AwardId.Values.AWARD_ARENA_PAGE_WINS ->
                    Format.sprintf(text, pParty.uNumArenaWins.get(ARENA_LEVEL_PAGE));
            case AwardId.Values.AWARD_ARENA_SQUIRE_WINS ->
                    Format.sprintf(text, pParty.uNumArenaWins.get(ARENA_LEVEL_SQUIRE));
            case AwardId.Values.AWARD_ARENA_KNIGHT_WINS ->
                    Format.sprintf(text, pParty.uNumArenaWins.get(ARENA_LEVEL_KNIGHT));
            case AwardId.Values.AWARD_ARENA_LORD_WINS ->
                    Format.sprintf(text, pParty.uNumArenaWins.get(ARENA_LEVEL_LORD));
            case AwardId.Values.AWARD_ARCOMAGE_WINS -> Format.sprintf(text, pParty.uNumArcomageWins);
            case AwardId.Values.AWARD_ARCOMAGE_LOSES -> Format.sprintf(text, pParty.uNumArcomageLoses);
            case AwardId.Values.AWARD_DEATHS -> Format.sprintf(text, pParty.uNumDeaths);
            case AwardId.Values.AWARD_BOUNTIES_COLLECTED -> Format.sprintf(text, pParty.uNumBountiesCollected);
            case AwardId.Values.AWARD_FINE -> Format.sprintf(text, pParty.uFine);
            case AwardId.Values.AWARD_PRISON_TERMS -> Format.sprintf(text, pParty.uNumPrisonTerms);
            default -> "";
        };

        if (str.isEmpty())
            str = text;

        return str;
    }

    public void clickAwardsUp() {
        if (_startAwardElem != 0)
            _startAwardElem--;
    }

    public void clickAwardsDown() {
        if (!_awardLimitReached)
            _startAwardElem++;
    }

    public void clickAwardsScroll(int yPos) {
        if (_scrollableAwardSteps == 0)
            return;

        int segmentHeight = pBtn_Scroll.rect.h() / _scrollableAwardSteps;

        _startAwardElem = Math.clamp(
                (int) MathUtils.round((float) (yPos - pBtn_Scroll.rect.y()) / segmentHeight), 0,
                _scrollableAwardSteps);
    }

    /**
     * @offset 0x41A000
     */
    protected void CharacterUI_AwardsTab_Draw(OeCharacter player) {
        Recti window = new Recti(12, 48, 424, 290);
        int stopPos = 0;

        render.DrawQuad2D(ui_character_awards_background, new Vec2i(8, 8));

        String title = Format.format("{} {::}{}\f00000", localization.str(LSTR_AWARDS_FOR),
                ui_character_header_text_color.tag(), NameAndTitle(player.name, player.classType));

        DrawText(assets.pFontArrus, new Vec2i(24, 18), colorTable.White, title, pGUIWindow_CurrentMenu.frameRect);

        if (_awardsCharacterId != pParty.activeCharacterIndex())
            fillAwardsData();

        int currentlyDisplayedElems = 0;
        for (int i = _startAwardElem; i < _achievedAwardsList.size(); ++i) {
            String str = getAchievedAwardsString(i);

            Color color = ui_character_award_color[(int) (pAwards.get(_achievedAwardsList.get(i)).uPriority % 6)];
            DrawText(assets.pFontArrus, new Vec2i(0, 0), color, str, window);
            window = new Recti(window.x(), assets.pFontArrus.CalcTextHeight(str, window.w(), 0) + window.y() + 8,
                    window.w(), window.h());
            currentlyDisplayedElems++;
            if (window.y() > window.h())
                break;
        }

        _awardLimitReached = (_startAwardElem + currentlyDisplayedElems) == _achievedAwardsList.size();

        if (_startAwardElem != 0) {
            if (!_awardLimitReached) {
                stopPos = (int) (((float) _startAwardElem / _scrollableAwardSteps) * 211.0f);
            } else {
                stopPos = 211;
            }
        }
        render.DrawQuad2D(scrollstop, new Vec2i(439, 65 + stopPos));
    }

    private void createSkillButton(Skill skill, int x, int y, int width, int fontHeight) {
        int skill_id = skill.value();
        pGUIWindow_CurrentMenu.CreateButton(new Vec2i(x, y), new Sizei(width, fontHeight - 3),
                ButtonType.BUTTON_TYPE_SKILLS, skill_id | 0x8000, UIMessageType.UIMSG_SkillUp, skill_id);
    }

    protected void CharacterUI_SkillsTab_CreateButtons() {
        if (dword_507CC0_activ_ch != -1)
            CharacterUI_ReleaseButtons();
        dword_507CC0_activ_ch = pParty.activeCharacterIndex();
        for (GUIButton pButton : pGUIWindow_CurrentMenu.vButtons) {
            if (pButton.msg == UIMessageType.UIMSG_InventoryLeftClick) {
                savedInventoryLeftClickButtonRect = pButton.rect;
                pButton.rect = new Recti();
            }
        }
        int first_rows = 0;
        OeCharacter curr_player = pParty.activeCharacter();

        int uCurrFontHeght = assets.pFontLucida.GetHeight();
        int current_Y = 2 * uCurrFontHeght + 13;
        int width = 204;
        for (Skill skill : allWeaponSkills()) {
            if (curr_player.getSkillValue(skill).level() != 0) {
                current_Y += uCurrFontHeght - 3;
                ++first_rows;
                createSkillButton(skill, 24, current_Y, width, uCurrFontHeght);
            }
        }
        if (first_rows == 0)
            current_Y += uCurrFontHeght - 3;
        current_Y += 2 * uCurrFontHeght - 6;
        for (Skill skill : allMagicSkills()) {
            if (curr_player.getSkillValue(skill).level() != 0) {
                current_Y += uCurrFontHeght - 3;
                createSkillButton(skill, 24, current_Y, width, uCurrFontHeght);
            }
        }
        first_rows = 0;
        current_Y = 2 * uCurrFontHeght + 13;
        for (Skill skill : allArmorSkills()) {
            if (curr_player.getSkillValue(skill).level() != 0) {
                current_Y += uCurrFontHeght - 3;
                ++first_rows;
                createSkillButton(skill, 246, current_Y, width, uCurrFontHeght);
            }
        }
        if (first_rows == 0)
            current_Y += uCurrFontHeght - 3;
        current_Y += 2 * uCurrFontHeght - 6;
        for (Skill skill : allMiscSkills()) {
            if (curr_player.getSkillValue(skill).level() != 0) {
                current_Y += uCurrFontHeght - 3;
                createSkillButton(skill, 246, current_Y, width, uCurrFontHeght);
            }
        }
    }

    private static String formatLeftCol(LstrId lstr, int current, int max) {
        Color color16 = UI_GetHealthManaAndOtherQualitiesStringColor(current, max);
        if (max < 1000) {
            return Format.format("{}{::}\r424{}\f00000 /\t185{}\n", localization.str(lstr), color16.tag(), current,
                    max);
        } else {
            return Format.format("{}{::}\r388{}\f00000 / {}\n", localization.str(lstr), color16.tag(), current, max);
        }
    }

    private static String formatRightCol(LstrId lstr, int current, int max) {
        return formatRightCol(lstr, current, max, false);
    }

    private static String formatRightCol(LstrId lstr, int current, int max, boolean immune) {
        Color color16 = UI_GetHealthManaAndOtherQualitiesStringColor(current, max);
        if (immune) {
            return Format.format("{}{::}\r180{}\n", localization.str(lstr), color16.tag(),
                    localization.str(LSTR_IMMUNE));
        } else if (current < 100 && max < 100) {
            return Format.format("{}{::}\t110{}\f00000 / {}\n", localization.str(lstr), color16.tag(), current, max);
        } else {
            return Format.format("{}{::}\r180{}\f00000 / {}\n", localization.str(lstr), color16.tag(), current, max);
        }
    }

    private static String formatResistance(OeCharacter player, LstrId lstr, DamageType damageType) {
        Attribute resistance = resistanceForDamageType(damageType).orElseThrow();
        return formatRightCol(lstr, player.GetActualResistance(resistance), player.GetBaseResistance(resistance),
                player.isImmuneTo(damageType));
    }

    private void drawStat(int x, int y, String text) {
        DrawText(assets.pFontArrus, new Vec2i(x, y), colorTable.White, text, pGUIWindow_CurrentMenu.frameRect);
    }

    protected void CharacterUI_StatsTab_Draw(OeCharacter player) {
        render.DrawQuad2D(ui_character_stats_background, new Vec2i(8, 8));

        String str1 = Format.format("{::}{}\f00000\r180{}: {::}{}\f00000\n\n\n",
                ui_character_header_text_color.tag(),
                NameAndTitle(player.name, player.classType),
                localization.str(LSTR_SKILL_POINTS),
                player.uSkillPoints != 0 ? ui_character_bonus_text_color.tag()
                        : ui_character_default_text_color.tag(),
                player.uSkillPoints);
        drawStat(26, 18, str1);

        // Left column
        int pY = 53;
        drawStat(26, pY, formatLeftCol(LSTR_MIGHT, player.GetActualMight(), player.GetBaseMight()));

        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(26, pY, formatLeftCol(LSTR_INTELLECT, player.GetActualIntelligence(), player.GetBaseIntelligence()));
        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(26, pY, formatLeftCol(LSTR_PERSONALITY, player.GetActualPersonality(), player.GetBasePersonality()));

        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(26, pY, formatLeftCol(LSTR_ENDURANCE, player.GetActualEndurance(), player.GetBaseEndurance()));
        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(26, pY, formatLeftCol(LSTR_ACCURACY, player.GetActualAccuracy(), player.GetBaseAccuracy()));

        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(26, pY, formatLeftCol(LSTR_SPEED, player.GetActualSpeed(), player.GetBaseSpeed()));
        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(26, pY, formatLeftCol(LSTR_LUCK, player.GetActualLuck(), player.GetBaseLuck()));

        pY += 2 * assets.pFontArrus.GetHeight() + 5;
        drawStat(26, pY, formatLeftCol(LSTR_HIT_POINTS, player.health, player.GetMaxHealth()));
        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(26, pY, formatLeftCol(LSTR_SPELL_POINTS, player.mana, player.GetMaxMana()));

        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(26, pY, formatLeftCol(LSTR_ARMOR_CLASS, player.GetActualAC(), player.GetBaseAC()));
        pY += 2 * assets.pFontArrus.GetHeight() - 2;
        String str12 = Format.format("{}: {::}{}\n",
                localization.str(LSTR_CONDITION),
                GetConditionDrawColor(player.GetMajorConditionIdx()).tag(),
                localization.characterConditionName(player.GetMajorConditionIdx()));
        pGUIWindow_CurrentMenu.DrawTextInRect(assets.pFontArrus, new Vec2i(26, pY), colorTable.White, str12, 226, 0);

        pY += assets.pFontArrus.GetHeight() + -1;
        String spellName = localization.str(LSTR_NONE);
        if (player.uQuickSpell != SpellId.SPELL_NONE)
            spellName = deps.spellShortName(player.uQuickSpell);
        String str13 = Format.format("{}: {}", localization.str(LSTR_QUICK_SPELL), spellName);
        pGUIWindow_CurrentMenu.DrawTextInRect(assets.pFontArrus, new Vec2i(26, pY), colorTable.White, str13, 226, 0);

        // Right column
        pY = 50;
        drawStat(266, pY, formatRightCol(LSTR_AGE, player.GetActualAge(), player.GetBaseAge()));

        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(266, pY, formatRightCol(LSTR_LEVEL, player.GetActualLevel(), player.GetBaseLevel()));

        pY += assets.pFontArrus.GetHeight() - 2;
        String str16 = Format.format("{}\r180{::}{}\f00000\n\n",
                localization.str(player.experience <= 9999999 ? LSTR_EXPERIENCE : LSTR_EXP),
                player.GetExperienceDisplayColor().tag(), player.experience);
        drawStat(266, pY, str16);

        pY += 2 * assets.pFontArrus.GetHeight();
        drawStat(266, pY, Format.format("{}\t100{:+}\n", localization.str(LSTR_ATTACK),
                player.GetActualAttack(false)));
        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(266, pY, Format.format("{}\t100 {}\n", localization.str(LSTR_DAMAGE),
                player.GetMeleeDamageString()));

        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(266, pY, Format.format("{}\t100{:+}\n", localization.str(LSTR_SHOOT), player.GetRangedAttack()));
        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(266, pY, Format.format("{}\t100 {}\n\n", localization.str(LSTR_DAMAGE),
                player.GetRangedDamageString()));

        pY += 2 * assets.pFontArrus.GetHeight() - 4;
        drawStat(266, pY, formatResistance(player, LSTR_FIRE, DamageType.DAMAGE_FIRE));

        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(266, pY, formatResistance(player, LSTR_AIR, DamageType.DAMAGE_AIR));

        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(266, pY, formatResistance(player, LSTR_WATER, DamageType.DAMAGE_WATER));

        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(266, pY, formatResistance(player, LSTR_EARTH, DamageType.DAMAGE_EARTH));

        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(266, pY, formatResistance(player, LSTR_MIND, DamageType.DAMAGE_MIND));

        pY += assets.pFontArrus.GetHeight() - 2;
        drawStat(266, pY, formatResistance(player, LSTR_BODY, DamageType.DAMAGE_BODY));
    }

    /**
     * @offset 0x419100
     */
    protected void fillAwardsData() {
        OeCharacter pPlayer = pParty.activeCharacter();

        _awardsCharacterId = pParty.activeCharacterIndex();
        _startAwardElem = 0;
        _scrollableAwardSteps = 0;
        _awardLimitReached = false;

        _achievedAwardsList.clear();
        for (AwardId awardId : allAwards())
            if (pPlayer._achievedAwardsBits.test(awardId) && !pAwards.get(awardId).pText.isEmpty())
                _achievedAwardsList.add(awardId);

        _achievedAwardsList.sort(Comparator.comparingLong(a -> pAwards.get(a).uPriority));

        Recti window = new Recti(12, 48, 424, 290);
        int y = 0;

        for (int i = _achievedAwardsList.size() - 1; i >= 0; --i) {
            String str = getAchievedAwardsString(i);

            y += assets.pFontArrus.CalcTextHeight(str, window.w(), 0) + 8;
            if (y > window.h()) {
                _scrollableAwardSteps = i + 2;
                break;
            }
        }
    }
}
