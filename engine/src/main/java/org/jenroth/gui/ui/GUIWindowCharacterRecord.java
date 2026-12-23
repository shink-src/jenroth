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
import static org.jenroth.engine.Localization.nameAndTitle;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.LstrId.*;
import static org.jenroth.engine.Mm7Data.dword_507CC0_activ_ch;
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
import static org.jenroth.gui.ui.UIGame.getConditionDrawColor;
import static org.jenroth.gui.ui.UIGame.uiGetHealthManaAndOtherQualitiesStringColor;
import static org.jenroth.library.color.ColorTable.colorTable;

public class GUIWindowCharacterRecord extends GUIWindow {
    private boolean awardsScrollBarCreated = false;
    private int awardsCharacterId = -1;
    private int startAwardElem = 0;
    private int scrollableAwardSteps = 0;
    private boolean awardLimitReached = false;
    private final List<AwardId> achievedAwardsList = new ArrayList<>();

    public GUIWindowCharacterRecord(ScreenType screen) {
        super(WindowType.WINDOW_CHARACTER_RECORD, new Vec2i(0, 0), render.getRenderDimensions());
        gameTimer.setPaused(true);
        bRingsShownInCharScreen = 0;
        characterUILoadPaperdollTextures();
        current_screen_type = screen;

        pCharacterScreen_StatsBtn = createButton(pViewport.topLeft().plus(new Vec2i(12, 308)),
                paperdoll_dbrds[9].size(), ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickStatsBtn, 0,
                InputAction.INPUT_ACTION_OPEN_STATS, localization.str(LSTR_STATS),
                paperdoll_dbrds[10], paperdoll_dbrds[9]);
        pCharacterScreen_SkillsBtn = createButton(pViewport.topLeft().plus(new Vec2i(102, 308)),
                paperdoll_dbrds[7].size(), ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickSkillsBtn, 0,
                InputAction.INPUT_ACTION_OPEN_SKILLS, localization.str(LSTR_SKILLS),
                paperdoll_dbrds[8], paperdoll_dbrds[7]);
        pCharacterScreen_InventoryBtn = createButton(pViewport.topLeft().plus(new Vec2i(192, 308)),
                paperdoll_dbrds[5].size(), ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickInventoryBtn, 0,
                InputAction.INPUT_ACTION_OPEN_INVENTORY, localization.str(LSTR_INVENTORY),
                paperdoll_dbrds[6], paperdoll_dbrds[5]);
        pCharacterScreen_AwardsBtn = createButton(pViewport.topLeft().plus(new Vec2i(282, 308)),
                paperdoll_dbrds[3].size(), ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickAwardsBtn, 0,
                InputAction.INPUT_ACTION_OPEN_AWARDS, localization.str(LSTR_AWARDS),
                paperdoll_dbrds[4], paperdoll_dbrds[3]);
        pCharacterScreen_ExitBtn = createButton(pViewport.topLeft().plus(new Vec2i(371, 308)),
                paperdoll_dbrds[1].size(), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_ClickExitCharacterWindowBtn, 0, InputAction.INPUT_ACTION_INVALID,
                localization.str(LSTR_EXIT_DIALOGUE), paperdoll_dbrds[2], paperdoll_dbrds[1]);
        createButton(new Vec2i(0, 0), new Sizei(476, 345), ButtonType.BUTTON_TYPE_NORMAL, 122,
                UIMessageType.UIMSG_InventoryLeftClick, 0);
        pCharacterScreen_DetalizBtn = createButton(new Vec2i(600, 300), new Sizei(30, 30),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ChangeDetaliz, 0,
                InputAction.INPUT_ACTION_INVALID, localization.str(LSTR_DETAIL_TOGGLE));
        pCharacterScreen_DollBtn = createButton(new Vec2i(476, 0), new Sizei(164, 345),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickPaperdoll, 0);

        createCharacterButtons();

        fillAwardsData();

        ui_character_skills_background = assets.getIcon("fr_skill");
        ui_character_awards_background = assets.getIcon("fr_award");
        ui_character_stats_background = assets.getIcon("fr_stats");
        ui_character_inventory_background_strip = assets.getIcon("fr_strip");

        scrollstop = assets.getIcon("con_x");
    }

    public void releaseAwardsScrollBar() {
        if (awardsScrollBarCreated) {
            awardsScrollBarCreated = false;
            pBtn_Scroll.release();
            pBtn_Up.release();
            pBtn_Down.release();
            pBtn_Down = null;
            pBtn_Up = null;
            for (GUIButton pButton : pGUIWindow_CurrentMenu.vButtons)
                if (pButton.msg == UIMessageType.UIMSG_InventoryLeftClick)
                    pButton.rect = savedInventoryLeftClickButtonRect;
        }
    }

    public void createAwardsScrollBar() {
        if (!awardsScrollBarCreated) {
            awardsScrollBarCreated = true;
            for (GUIButton pButton : pGUIWindow_CurrentMenu.vButtons) {
                if (pButton.msg == UIMessageType.UIMSG_InventoryLeftClick) {
                    savedInventoryLeftClickButtonRect = pButton.rect;
                    pButton.rect = new Recti();
                }
            }
            pBtn_Up = pGUIWindow_CurrentMenu.createButton(new Vec2i(438, 46), ui_ar_up_up.size(),
                    ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickAwardsUpBtn, 0,
                    InputAction.INPUT_ACTION_INVALID, "", ui_ar_up_up, ui_ar_up_dn);
            pBtn_Down = pGUIWindow_CurrentMenu.createButton(new Vec2i(438, 292), ui_ar_dn_up.size(),
                    ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickAwardsDownBtn, 0,
                    InputAction.INPUT_ACTION_INVALID, "", ui_ar_dn_up, ui_ar_dn_dn);
            pBtn_Scroll = pGUIWindow_CurrentMenu.createButton(new Vec2i(440, 62), new Sizei(16, 232),
                    ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickAwardScrollBar, 0,
                    InputAction.INPUT_ACTION_INVALID, "");
        }
    }

    @Override
    public void update() {
        if (!pParty.hasActiveCharacter())
            return;
        OeCharacter player = pParty.activeCharacter();

        switch (current_character_screen_window) {
            case WINDOW_CHARACTER_STATS: {
                characterUIReleaseButtons();
                releaseAwardsScrollBar();
                characterUIStatsTabDraw(player);
                render.drawQuad2D(assets.getIcon("ib-cd1-d"), pCharacterScreen_StatsBtn.rect.topLeft());
                break;
            }
            case WINDOW_CHARACTER_SKILLS: {
                if (dword_507CC0_activ_ch != pParty.activeCharacterIndex()) {
                    characterUIReleaseButtons();
                    characterUISkillsTabCreateButtons();
                }
                releaseAwardsScrollBar();
                characterUISkillsTabDraw(player);
                render.drawQuad2D(assets.getIcon("ib-cd2-d"), pCharacterScreen_SkillsBtn.rect.topLeft());
                break;
            }
            case WINDOW_CHARACTER_AWARDS: {
                characterUIReleaseButtons();
                createAwardsScrollBar();
                characterUIAwardsTabDraw(player);
                render.drawQuad2D(assets.getIcon("ib-cd4-d"), pCharacterScreen_AwardsBtn.rect.topLeft());
                break;
            }
            case WINDOW_CHARACTER_INVENTORY: {
                characterUIReleaseButtons();
                releaseAwardsScrollBar();
                characterUIInventoryTabDraw(player, false);
                render.drawQuad2D(assets.getIcon("ib-cd3-d"), pCharacterScreen_InventoryBtn.rect.topLeft());
                break;
            }
            default:
                assert false;
                break;
        }

        if (bRingsShownInCharScreen != 0) {
            characterUIDrawPaperdollWithRingOverlay(player);
        } else {
            characterUIDrawPaperdoll(player);
        }
    }

    public void showStatsTab() {
        current_character_screen_window = WindowType.WINDOW_CHARACTER_STATS;
        characterUIReleaseButtons();
        releaseAwardsScrollBar();
        new OnButtonClick3(WindowType.WINDOW_CHARACTER_STATS,
                pCharacterScreen_StatsBtn.rect.topLeft(), new Sizei(0, 0), pCharacterScreen_StatsBtn);
    }

    public void showSkillsTab() {
        current_character_screen_window = WindowType.WINDOW_CHARACTER_SKILLS;
        characterUIReleaseButtons();
        releaseAwardsScrollBar();
        characterUISkillsTabCreateButtons();
        new OnButtonClick3(WindowType.WINDOW_CHARACTER_SKILLS,
                pCharacterScreen_SkillsBtn.rect.topLeft(), new Sizei(0, 0), pCharacterScreen_SkillsBtn);
    }

    public void showInventoryTab() {
        current_character_screen_window = WindowType.WINDOW_CHARACTER_INVENTORY;
        releaseAwardsScrollBar();
        characterUIReleaseButtons();
        new OnButtonClick3(WindowType.WINDOW_CHARACTER_INVENTORY,
                pCharacterScreen_InventoryBtn.rect.topLeft(), new Sizei(0, 0), pCharacterScreen_InventoryBtn);
    }

    public void showAwardsTab() {
        releaseAwardsScrollBar();
        characterUIReleaseButtons();
        createAwardsScrollBar();
        current_character_screen_window = WindowType.WINDOW_CHARACTER_AWARDS;
        new OnButtonClick3(WindowType.WINDOW_CHARACTER_AWARDS,
                pCharacterScreen_AwardsBtn.rect.topLeft(), new Sizei(0, 0), pCharacterScreen_AwardsBtn);
        fillAwardsData();
    }

    public void toggleRingsOverlay() {
        int x, y, w, h;

        bRingsShownInCharScreen ^= 1;
        pCharacterScreen_DetalizBtn.release();
        pCharacterScreen_DollBtn.release();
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
        pCharacterScreen_DetalizBtn = pGUIWindow_CurrentMenu.createButton(new Vec2i(x, y), new Sizei(w, h),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ChangeDetaliz, 0,
                InputAction.INPUT_ACTION_INVALID, localization.str(LSTR_DETAIL_TOGGLE));
        pCharacterScreen_DollBtn = pGUIWindow_CurrentMenu.createButton(new Vec2i(476, 0), new Sizei(164, 345),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickPaperdoll, 0);
    }

    //----- (00419719) --------------------------------------------------------
    protected void characterUISkillsTabDraw(OeCharacter player) {
        render.drawQuad2D(ui_character_skills_background, new Vec2i(8, 8));

        String str = Format.format(
                "{} {::}{}\f00000\r177{}: {::}{}\f00000", // ^Pv[]
                localization.str(LSTR_SKILLS_FOR),
                ui_character_header_text_color.tag(), player.name,
                localization.str(LSTR_SKILL_POINTS),
                player.uSkillPoints != 0 ? ui_character_bonus_text_color.tag()
                        : ui_character_default_text_color.tag(),
                player.uSkillPoints);
        drawText(assets.pFontArrus, new Vec2i(24, 18), colorTable.White, str, pGUIWindow_CurrentMenu.frameRect);

        int y = 2 * assets.pFontLucida.getHeight() + 13;
        y = drawSkillTable(player, 24, y, allWeaponSkills(), 400, localization.str(LSTR_WEAPONS));

        y += 2 * assets.pFontLucida.getHeight() - 10;
        drawSkillTable(player, 24, y, allMagicSkills(), 400, localization.str(LSTR_MAGIC));

        y = 2 * assets.pFontLucida.getHeight() + 13;
        y = drawSkillTable(player, 248, y, allArmorSkills(), 177, localization.str(LSTR_ARMOR));

        y += 2 * assets.pFontLucida.getHeight() - 10;
        drawSkillTable(player, 248, y, allMiscSkills(), 177, localization.str(LSTR_MISC));
    }

    protected String getAchievedAwardsString(int idx) {
        AwardId awardId = achievedAwardsList.get(idx);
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
        if (startAwardElem != 0)
            startAwardElem--;
    }

    public void clickAwardsDown() {
        if (!awardLimitReached)
            startAwardElem++;
    }

    public void clickAwardsScroll(int yPos) {
        if (scrollableAwardSteps == 0)
            return;

        int segmentHeight = pBtn_Scroll.rect.h() / scrollableAwardSteps;

        startAwardElem = Math.clamp(
                (int) MathUtils.round((float) (yPos - pBtn_Scroll.rect.y()) / segmentHeight), 0,
                scrollableAwardSteps);
    }

    /**
     * @offset 0x41A000
     */
    protected void characterUIAwardsTabDraw(OeCharacter player) {
        Recti window = new Recti(12, 48, 424, 290);
        int stopPos = 0;

        render.drawQuad2D(ui_character_awards_background, new Vec2i(8, 8));

        String title = Format.format("{} {::}{}\f00000", localization.str(LSTR_AWARDS_FOR),
                ui_character_header_text_color.tag(), nameAndTitle(player.name, player.classType));

        drawText(assets.pFontArrus, new Vec2i(24, 18), colorTable.White, title, pGUIWindow_CurrentMenu.frameRect);

        if (awardsCharacterId != pParty.activeCharacterIndex())
            fillAwardsData();

        int currentlyDisplayedElems = 0;
        for (int i = startAwardElem; i < achievedAwardsList.size(); ++i) {
            String str = getAchievedAwardsString(i);

            Color color = ui_character_award_color[(int) (pAwards.get(achievedAwardsList.get(i)).uPriority % 6)];
            drawText(assets.pFontArrus, new Vec2i(0, 0), color, str, window);
            window = new Recti(window.x(), assets.pFontArrus.calcTextHeight(str, window.w(), 0) + window.y() + 8,
                    window.w(), window.h());
            currentlyDisplayedElems++;
            if (window.y() > window.h())
                break;
        }

        awardLimitReached = (startAwardElem + currentlyDisplayedElems) == achievedAwardsList.size();

        if (startAwardElem != 0) {
            if (!awardLimitReached) {
                stopPos = (int) (((float) startAwardElem / scrollableAwardSteps) * 211.0f);
            } else {
                stopPos = 211;
            }
        }
        render.drawQuad2D(scrollstop, new Vec2i(439, 65 + stopPos));
    }

    private void createSkillButton(Skill skill, int x, int y, int width, int fontHeight) {
        int skill_id = skill.value();
        pGUIWindow_CurrentMenu.createButton(new Vec2i(x, y), new Sizei(width, fontHeight - 3),
                ButtonType.BUTTON_TYPE_SKILLS, skill_id | 0x8000, UIMessageType.UIMSG_SkillUp, skill_id);
    }

    protected void characterUISkillsTabCreateButtons() {
        if (dword_507CC0_activ_ch != -1)
            characterUIReleaseButtons();
        dword_507CC0_activ_ch = pParty.activeCharacterIndex();
        for (GUIButton pButton : pGUIWindow_CurrentMenu.vButtons) {
            if (pButton.msg == UIMessageType.UIMSG_InventoryLeftClick) {
                savedInventoryLeftClickButtonRect = pButton.rect;
                pButton.rect = new Recti();
            }
        }
        int first_rows = 0;
        OeCharacter curr_player = pParty.activeCharacter();

        int uCurrFontHeght = assets.pFontLucida.getHeight();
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
        Color color16 = uiGetHealthManaAndOtherQualitiesStringColor(current, max);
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
        Color color16 = uiGetHealthManaAndOtherQualitiesStringColor(current, max);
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
        return formatRightCol(lstr, player.getActualResistance(resistance), player.getBaseResistance(resistance),
                player.isImmuneTo(damageType));
    }

    private void drawStat(int x, int y, String text) {
        drawText(assets.pFontArrus, new Vec2i(x, y), colorTable.White, text, pGUIWindow_CurrentMenu.frameRect);
    }

    protected void characterUIStatsTabDraw(OeCharacter player) {
        render.drawQuad2D(ui_character_stats_background, new Vec2i(8, 8));

        String str1 = Format.format("{::}{}\f00000\r180{}: {::}{}\f00000\n\n\n",
                ui_character_header_text_color.tag(),
                nameAndTitle(player.name, player.classType),
                localization.str(LSTR_SKILL_POINTS),
                player.uSkillPoints != 0 ? ui_character_bonus_text_color.tag()
                        : ui_character_default_text_color.tag(),
                player.uSkillPoints);
        drawStat(26, 18, str1);

        // Left column
        int pY = 53;
        drawStat(26, pY, formatLeftCol(LSTR_MIGHT, player.getActualMight(), player.getBaseMight()));

        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(26, pY, formatLeftCol(LSTR_INTELLECT, player.getActualIntelligence(), player.getBaseIntelligence()));
        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(26, pY, formatLeftCol(LSTR_PERSONALITY, player.getActualPersonality(), player.getBasePersonality()));

        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(26, pY, formatLeftCol(LSTR_ENDURANCE, player.getActualEndurance(), player.getBaseEndurance()));
        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(26, pY, formatLeftCol(LSTR_ACCURACY, player.getActualAccuracy(), player.getBaseAccuracy()));

        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(26, pY, formatLeftCol(LSTR_SPEED, player.getActualSpeed(), player.getBaseSpeed()));
        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(26, pY, formatLeftCol(LSTR_LUCK, player.getActualLuck(), player.getBaseLuck()));

        pY += 2 * assets.pFontArrus.getHeight() + 5;
        drawStat(26, pY, formatLeftCol(LSTR_HIT_POINTS, player.health, player.getMaxHealth()));
        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(26, pY, formatLeftCol(LSTR_SPELL_POINTS, player.mana, player.getMaxMana()));

        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(26, pY, formatLeftCol(LSTR_ARMOR_CLASS, player.getActualAC(), player.getBaseAC()));
        pY += 2 * assets.pFontArrus.getHeight() - 2;
        String str12 = Format.format("{}: {::}{}\n",
                localization.str(LSTR_CONDITION),
                getConditionDrawColor(player.getMajorConditionIdx()).tag(),
                localization.characterConditionName(player.getMajorConditionIdx()));
        pGUIWindow_CurrentMenu.drawTextInRect(assets.pFontArrus, new Vec2i(26, pY), colorTable.White, str12, 226, 0);

        pY += assets.pFontArrus.getHeight() + -1;
        String spellName = localization.str(LSTR_NONE);
        if (player.uQuickSpell != SpellId.SPELL_NONE)
            spellName = deps.spellShortName(player.uQuickSpell);
        String str13 = Format.format("{}: {}", localization.str(LSTR_QUICK_SPELL), spellName);
        pGUIWindow_CurrentMenu.drawTextInRect(assets.pFontArrus, new Vec2i(26, pY), colorTable.White, str13, 226, 0);

        // Right column
        pY = 50;
        drawStat(266, pY, formatRightCol(LSTR_AGE, player.getActualAge(), player.getBaseAge()));

        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(266, pY, formatRightCol(LSTR_LEVEL, player.getActualLevel(), player.getBaseLevel()));

        pY += assets.pFontArrus.getHeight() - 2;
        String str16 = Format.format("{}\r180{::}{}\f00000\n\n",
                localization.str(player.experience <= 9999999 ? LSTR_EXPERIENCE : LSTR_EXP),
                player.getExperienceDisplayColor().tag(), player.experience);
        drawStat(266, pY, str16);

        pY += 2 * assets.pFontArrus.getHeight();
        drawStat(266, pY, Format.format("{}\t100{:+}\n", localization.str(LSTR_ATTACK),
                player.getActualAttack(false)));
        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(266, pY, Format.format("{}\t100 {}\n", localization.str(LSTR_DAMAGE),
                player.getMeleeDamageString()));

        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(266, pY, Format.format("{}\t100{:+}\n", localization.str(LSTR_SHOOT), player.getRangedAttack()));
        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(266, pY, Format.format("{}\t100 {}\n\n", localization.str(LSTR_DAMAGE),
                player.getRangedDamageString()));

        pY += 2 * assets.pFontArrus.getHeight() - 4;
        drawStat(266, pY, formatResistance(player, LSTR_FIRE, DamageType.DAMAGE_FIRE));

        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(266, pY, formatResistance(player, LSTR_AIR, DamageType.DAMAGE_AIR));

        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(266, pY, formatResistance(player, LSTR_WATER, DamageType.DAMAGE_WATER));

        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(266, pY, formatResistance(player, LSTR_EARTH, DamageType.DAMAGE_EARTH));

        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(266, pY, formatResistance(player, LSTR_MIND, DamageType.DAMAGE_MIND));

        pY += assets.pFontArrus.getHeight() - 2;
        drawStat(266, pY, formatResistance(player, LSTR_BODY, DamageType.DAMAGE_BODY));
    }

    /**
     * @offset 0x419100
     */
    protected void fillAwardsData() {
        OeCharacter pPlayer = pParty.activeCharacter();

        awardsCharacterId = pParty.activeCharacterIndex();
        startAwardElem = 0;
        scrollableAwardSteps = 0;
        awardLimitReached = false;

        achievedAwardsList.clear();
        for (AwardId awardId : allAwards())
            if (pPlayer._achievedAwardsBits.test(awardId) && !pAwards.get(awardId).pText.isEmpty())
                achievedAwardsList.add(awardId);

        achievedAwardsList.sort(Comparator.comparingLong(a -> pAwards.get(a).uPriority));

        Recti window = new Recti(12, 48, 424, 290);
        int y = 0;

        for (int i = achievedAwardsList.size() - 1; i >= 0; --i) {
            String str = getAchievedAwardsString(i);

            y += assets.pFontArrus.calcTextHeight(str, window.w(), 0) + 8;
            if (y > window.h()) {
                scrollableAwardSteps = i + 2;
                break;
            }
        }
    }
}
