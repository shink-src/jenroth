package org.jenroth.gui.ui;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.CharacterEnumFunctions.skillForMagicSchool;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.spells.SpellEnumFunctions.allMagicSchools;
import static org.jenroth.engine.spells.SpellEnumFunctions.magicSchoolForSpell;
import static org.jenroth.engine.spells.SpellEnumFunctions.spellIndexInMagicSchool;
import static org.jenroth.engine.spells.SpellEnumFunctions.spellsForMagicSchool;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.Arrays;

import org.jenroth.engine.LstrId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.spells.MagicSchool;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.GuiDeps;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.string.Format;

public class GUIWindow_Spellbook extends GUIWindow {
    public static SpellId spellbookSelectedSpell = SpellId.SPELL_NONE;

    // The tables below are indexed by magic school.
    private static final String[] spellbook_texture_filename_suffices = {"f", "a", "w", "e", "s", "m", "b", "l", "d"};

    private static final int[][] pSpellbookSpellIndices = {
        {0, 3, 1, 8, 11, 7, 4, 10, 6, 2, 5, 9},
        {0, 11, 2, 9, 6, 8, 5, 10, 3, 7, 1, 4},
        {0, 4, 8, 9, 1, 10, 3, 11, 7, 6, 2, 5},
        {0, 7, 10, 8, 2, 11, 1, 5, 3, 6, 4, 9},
        {0, 5, 10, 11, 7, 2, 8, 1, 4, 9, 3, 6},
        {0, 5, 9, 8, 3, 7, 6, 4, 1, 11, 2, 10},
        {0, 1, 6, 9, 3, 5, 8, 11, 7, 10, 4, 2},
        {0, 1, 10, 11, 9, 4, 3, 6, 5, 7, 8, 2},
        {0, 9, 3, 7, 1, 5, 2, 10, 11, 8, 6, 4}
    };

    /** Spell icon positions in the viewport, pairs of x and y. */
    private static final int[][][] pIconPos = {
        {{0, 0}, {17, 13}, {115, 2}, {217, 15}, {299, 6}, {28, 125},
            {130, 133}, {294, 114}, {11, 232}, {134, 233}, {237, 171}, {296, 231}},
        {{0, 0}, {19, 9}, {117, 3}, {206, 13}, {285, 7}, {16, 123},
            {113, 101}, {201, 118}, {317, 110}, {11, 230}, {149, 236}, {296, 234}},
        {{0, 0}, {17, 9}, {140, 0}, {210, 34}, {293, 5}, {15, 98},
            {78, 121}, {175, 136}, {301, 115}, {15, 226}, {154, 225}, {272, 220}},
        {{0, 0}, {7, 9}, {156, 2}, {277, 9}, {11, 117}, {111, 82},
            {180, 102}, {303, 108}, {10, 229}, {120, 221}, {201, 217}, {296, 225}},
        {{0, 0}, {18, 8}, {89, 15}, {192, 14}, {292, 7}, {22, 129},
            {125, 146}, {217, 136}, {305, 115}, {22, 226}, {174, 237}, {290, 231}},
        {{0, 0}, {18, 12}, {148, 9}, {292, 7}, {17, 122}, {121, 99},
            {220, 87}, {293, 112}, {13, 236}, {128, 213}, {220, 223}, {315, 223}},
        {{0, 0}, {23, 14}, {127, 8}, {204, 0}, {306, 8}, {14, 115},
            {122, 132}, {200, 116}, {293, 122}, {20, 228}, {154, 228}, {294, 239}},
        {{0, 0}, {19, 14}, {124, 10}, {283, 12}, {8, 105}, {113, 89},
            {190, 82}, {298, 108}, {18, 181}, {101, 204}, {204, 203}, {285, 218}},
        {{0, 0}, {18, 17}, {110, 16}, {201, 15}, {307, 15}, {18, 148},
            {125, 166}, {201, 123}, {275, 120}, {28, 235}, {217, 222}, {324, 216}}
    };

    private static final String[] texNames = {
        "SBFB00", "SBAB00", "SBWB00", "SBEB00", "SBSB00", "SBMB00", "SBBB00", "SBLB00", "SBDB00"};

    private static final Vec2i[] texture_tab_coord1 = {
        new Vec2i(406, 9), new Vec2i(406, 46), new Vec2i(406, 84), new Vec2i(406, 121), new Vec2i(407, 158),
        new Vec2i(405, 196), new Vec2i(405, 234), new Vec2i(405, 272), new Vec2i(405, 309)};

    private static final Vec2i[] texture_tab_coord0 = {
        new Vec2i(415, 10), new Vec2i(415, 46), new Vec2i(415, 83), new Vec2i(415, 121), new Vec2i(415, 158),
        new Vec2i(416, 196), new Vec2i(416, 234), new Vec2i(416, 271), new Vec2i(416, 307)};

    private static final Vec2i[] buttonPositions = {
        new Vec2i(399, 10), new Vec2i(399, 46), new Vec2i(399, 83), new Vec2i(399, 121), new Vec2i(399, 158),
        new Vec2i(400, 196), new Vec2i(400, 234), new Vec2i(400, 271), new Vec2i(400, 307)};

    protected GraphicsImage ui_spellbook_btn_quckspell;
    protected GraphicsImage ui_spellbook_btn_quckspell_click;
    protected GraphicsImage ui_spellbook_btn_close;
    protected GraphicsImage ui_spellbook_btn_close_click;

    protected final GraphicsImage[] ui_spellbook_school_backgrounds = new GraphicsImage[texNames.length];
    protected final GraphicsImage[][] ui_spellbook_school_tabs = new GraphicsImage[texNames.length][2];

    protected final GraphicsImage[] SBPageCSpellsTextureList = new GraphicsImage[12];
    protected final GraphicsImage[] SBPageSSpellsTextureList = new GraphicsImage[12];

    public GUIWindow_Spellbook() {
        super(WindowType.WINDOW_SPELL_BOOK, new Vec2i(0, 0), render.GetRenderDimensions());
        current_screen_type = ScreenType.SCREEN_SPELL_BOOK;
        gameTimer.setPaused(true);

        initializeTextures();
        openSpellbook();

        // Sound 48 is absent in MM7
        pAudioPlayer.playUISound(SoundId.SOUND_48);
    }

    public void openSpellbookPage(MagicSchool page) {
        onCloseSpellBookPage();
        pParty.activeCharacter().lastOpenedSpellbookPage = page;
        openSpellbook();
        pAudioPlayer.playUISound(vrng.randomBool() ? SoundId.SOUND_TurnPage2 : SoundId.SOUND_TurnPage1);
    }

    protected void openSpellbook() {
        int pageSpells = 0;
        OeCharacter player = pParty.activeCharacter();

        loadSpellbook();

        MagicSchool chapter = player.lastOpenedSpellbookPage;
        for (SpellId spell : spellsForMagicSchool(chapter)) {
            if (!knowsSpell(player, spell))
                continue;

            int index = spellIndexInMagicSchool(spell);
            CreateButton(Format.format("SpellBook_Spell{}", index), iconPosition(chapter, index),
                    SBPageSSpellsTextureList[index + 1].size(), ButtonType.BUTTON_TYPE_NORMAL,
                    UIMessageType.UIMSG_Spellbook_ShowHightlightedSpellInfo.value(), UIMessageType.UIMSG_SelectSpell,
                    spell.value());
            pageSpells++;
        }

        CreateButton(new Vec2i(0, 0), new Sizei(0, 0), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_SpellBook_PressTab, 0, InputAction.INPUT_ACTION_NEXT_CHAR);
        if (pageSpells != 0)
            setKeyboardControlGroup(pageSpells, true, 0, 0);

        for (MagicSchool school : allMagicSchools()) {
            if (hasSchool(player, school)) {
                CreateButton(Format.format("SpellBook_School{}", school.value()), buttonPositions[school.value()],
                        new Sizei(50, 36), ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_OpenSpellbookPage,
                        school.value(), InputAction.INPUT_ACTION_INVALID, localization.spellSchoolName(school));
            }
        }

        GUIButton.pBtn_InstallRemoveSpell = CreateButton(new Vec2i(476, 450), ui_spellbook_btn_quckspell.size(),
                ButtonType.BUTTON_TYPE_NORMAL, UIMessageType.UIMSG_HintSelectRemoveQuickSpellBtn.value(),
                UIMessageType.UIMSG_ClickInstallRemoveQuickSpellBtn, 0, InputAction.INPUT_ACTION_INVALID, "",
                ui_spellbook_btn_quckspell_click);
        GUIButton.pBtn_CloseBook = CreateButton(new Vec2i(561, 450), ui_spellbook_btn_close.size(),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_Escape, 0, InputAction.INPUT_ACTION_INVALID,
                localization.str(LstrId.LSTR_EXIT_DIALOGUE), ui_spellbook_btn_close_click);
    }

    @Override
    public void Update() {
        OeCharacter player = pParty.activeCharacter();

        drawCurrentSchoolBackground();

        for (MagicSchool page : allMagicSchools()) {
            if (!hasSchool(player, page))
                continue;

            if (player.lastOpenedSpellbookPage == page) {
                render.DrawQuad2D(ui_spellbook_school_tabs[page.value()][1], texture_tab_coord1[page.value()]);
            } else {
                render.DrawQuad2D(ui_spellbook_school_tabs[page.value()][0], texture_tab_coord0[page.value()]);
            }

            Vec2i mousePos = GuiDeps.deps.mousePosition();

            for (SpellId spell : spellsForMagicSchool(player.lastOpenedSpellbookPage)) {
                int index = spellIndexInMagicSchool(spell);
                if (!knowsSpell(player, spell) || SBPageSSpellsTextureList[index + 1] == null)
                    continue;

                GraphicsImage pTexture = spellbookSelectedSpell == spell
                        ? SBPageCSpellsTextureList[index + 1]
                        : SBPageSSpellsTextureList[index + 1];
                if (pTexture == null)
                    continue;

                Vec2i iconPos = iconPosition(player.lastOpenedSpellbookPage, index);
                if (new Recti(iconPos, pTexture.size()).contains(mousePos)) { // mouseover highlight
                    if (SBPageCSpellsTextureList[index + 1] != null)
                        render.DrawQuad2D(SBPageCSpellsTextureList[index + 1], iconPos);
                } else {
                    render.DrawQuad2D(pTexture, iconPos);
                }
            }
        }
    }

    @Override
    public void close() {
        onCloseSpellBookPage();
        onCloseSpellBook();
        super.close();
    }

    protected void loadSpellbook() {
        OeCharacter player = pParty.activeCharacter();
        MagicSchool page = player.lastOpenedSpellbookPage;
        if (player.uQuickSpell != SpellId.SPELL_NONE && magicSchoolForSpell(player.uQuickSpell) == page) {
            spellbookSelectedSpell = player.uQuickSpell;
        } else {
            spellbookSelectedSpell = SpellId.SPELL_NONE;
        }

        for (SpellId spell : spellsForMagicSchool(page)) {
            if (!knowsSpell(player, spell))
                continue;

            int index = spellIndexInMagicSchool(spell);
            String suffix = spellbook_texture_filename_suffices[page.value()];
            int iconIndex = pSpellbookSpellIndices[page.value()][index + 1];
            SBPageSSpellsTextureList[index + 1] = assets.getIcon(Format.format("SB{}S{:02}", suffix, iconIndex));
            SBPageCSpellsTextureList[index + 1] = assets.getIcon(Format.format("SB{}C{:02}", suffix, iconIndex));
        }
    }

    protected void drawCurrentSchoolBackground() {
        MagicSchool page = MagicSchool.MAGIC_SCHOOL_FIRE;
        if (pParty.hasActiveCharacter())
            page = pParty.activeCharacter().lastOpenedSpellbookPage;
        render.DrawQuad2D(ui_spellbook_school_backgrounds[page.value()], new Vec2i(8, 8));

        render.DrawQuad2D(ui_spellbook_btn_quckspell, new Vec2i(476, 450));
        render.DrawQuad2D(ui_spellbook_btn_close, new Vec2i(561, 450));
    }

    protected void initializeTextures() {
        pAudioPlayer.playUISound(SoundId.SOUND_openbook);

        ui_spellbook_btn_close = assets.getIcon("ib-m5-u");
        ui_spellbook_btn_close_click = assets.getIcon("ib-m5-d");
        ui_spellbook_btn_quckspell = assets.getIcon("ib-m6-u");
        ui_spellbook_btn_quckspell_click = assets.getIcon("ib-m6-d");

        for (MagicSchool page : allMagicSchools()) {
            int i = page.value();
            ui_spellbook_school_backgrounds[i] = assets.getIcon(texNames[i]);
            ui_spellbook_school_tabs[i][0] = assets.getIcon(Format.format("tab{}a", i + 1));
            ui_spellbook_school_tabs[i][1] = assets.getIcon(Format.format("tab{}b", i + 1));
        }
    }

    protected void onCloseSpellBook() {
        pAudioPlayer.playUISound(SoundId.SOUND_closebook);
    }

    protected void onCloseSpellBookPage() {
        Arrays.fill(SBPageCSpellsTextureList, null);
        Arrays.fill(SBPageSSpellsTextureList, null);

        DeleteButtons();
    }

    private static boolean knowsSpell(OeCharacter player, SpellId spell) {
        return player.bHaveSpell.get(spell) || engine.config.debug.AllMagic.value();
    }

    private static boolean hasSchool(OeCharacter player, MagicSchool school) {
        return player.pActiveSkills.get(skillForMagicSchool(school)).exists()
                || engine.config.debug.AllMagic.value();
    }

    private static Vec2i iconPosition(MagicSchool page, int spellIndex) {
        int[] pos = pIconPos[page.value()][pSpellbookSpellIndices[page.value()][spellIndex + 1]];
        return new Vec2i(pViewport.x() + pos[0], pViewport.y() + pos[1]);
    }
}
