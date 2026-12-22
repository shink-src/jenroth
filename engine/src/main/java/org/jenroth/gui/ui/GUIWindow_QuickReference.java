package org.jenroth.gui.ui;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.GUIButton.pBtn_ExitCancel;
import static org.jenroth.gui.ui.UIGame.GetConditionDrawColor;
import static org.jenroth.gui.ui.UIGame.GetReputationString;
import static org.jenroth.gui.ui.UIGame.UI_GetHealthManaAndOtherQualitiesStringColor;
import static org.jenroth.library.color.ColorTable.colorTable;

import org.jenroth.engine.LstrId;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.GuiDeps;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.string.Format;

public class GUIWindow_QuickReference extends GUIWindow {
    private static GraphicsImage ui_game_quickref_background;

    public GUIWindow_QuickReference() {
        super(WindowType.WINDOW_QUICK_REFERENCE, new Vec2i(0, 0), render.GetRenderDimensions());

        // 004304E7 Game_EventLoop --- part
        gameTimer.setPaused(true);
        current_screen_type = ScreenType.SCREEN_QUICK_REFERENCE;

        if (ui_game_quickref_background == null)
            ui_game_quickref_background = assets.getIcon("quikref");

        pBtn_ExitCancel = CreateButton(new Vec2i(0x187, 0x13C), new Sizei(0x4B, 0x21), ButtonType.BUTTON_TYPE_NORMAL,
                0, UIMessageType.UIMSG_Escape, 0, InputAction.INPUT_ACTION_INVALID,
                localization.str(LstrId.LSTR_EXIT_DIALOGUE), ui_buttdesc2);
    }

    // 004156F0 GUI_UpdateWindows --- part
    //----- (0041A57E) --------------------------------------------------------
    @Override
    public void Update() {
        int pFontHeight = assets.pFontArrus.GetHeight() + 1;

        render.DrawQuad2D(ui_game_quickref_background, new Vec2i(8, 8));

        drawCell(22, 18, colorTable.White, localization.str(LstrId.LSTR_NAME), 60);
        drawCell(22, 47, colorTable.White, localization.str(LstrId.LSTR_LEVEL), 60);
        LstrId[] rowNames = {
            LstrId.LSTR_CLASS, LstrId.LSTR_HP, LstrId.LSTR_SP, LstrId.LSTR_AC, LstrId.LSTR_ATTACK, LstrId.LSTR_DMG,
            LstrId.LSTR_SHOOT, LstrId.LSTR_DMG, LstrId.LSTR_SKILLS, LstrId.LSTR_POINTS, LstrId.LSTR_COND,
            LstrId.LSTR_QSPELL};
        int pY = pFontHeight + 47;
        for (LstrId rowName : rowNames) {
            drawCell(22, pY, colorTable.White, localization.str(rowName), 60);
            pY += pFontHeight;
        }

        int pX = 89;
        for (OeCharacter player : pParty.pCharacters) {
            drawCell(pX, 18, ui_character_header_text_color, player.name, 84);

            Color pTextColor = player.GetActualLevel() <= player.GetBaseLevel()
                    ? player.GetExperienceDisplayColor()
                    : ui_character_bonus_text_color;
            drawCell(pX, 47, pTextColor, Format.format("{}", player.GetActualLevel()), 84);

            pY = pFontHeight + 47;
            drawCell(pX, pY, colorTable.White, localization.expand(localization.className(player.classType)), 84);
            pY += pFontHeight;

            pTextColor = UI_GetHealthManaAndOtherQualitiesStringColor(player.health, player.GetMaxHealth());
            drawCell(pX, pY, pTextColor, Format.format("{}", player.health), 84);
            pY += pFontHeight;

            pTextColor = UI_GetHealthManaAndOtherQualitiesStringColor(player.mana, player.GetMaxMana());
            drawCell(pX, pY, pTextColor, Format.format("{}", player.mana), 84);
            pY += pFontHeight;

            pTextColor = UI_GetHealthManaAndOtherQualitiesStringColor(player.GetActualAC(), player.GetBaseAC());
            drawCell(pX, pY, pTextColor, Format.format("{}", player.GetActualAC()), 84);
            pY += pFontHeight;

            drawCell(pX, pY, colorTable.White, Format.format("{:+}", player.GetActualAttack(false)), 84);
            pY += pFontHeight;

            drawCell(pX, pY, colorTable.White, player.GetMeleeDamageString(), 84);
            pY += pFontHeight;

            drawCell(pX, pY, colorTable.White, Format.format("{:+}", player.GetRangedAttack()), 84);
            pY += pFontHeight;

            drawCell(pX, pY, colorTable.White, player.GetRangedDamageString(), 84);
            pY += pFontHeight;

            drawCell(pX, pY, colorTable.White, Format.format("{}", player.visibleSkillCount()), 84);
            pY += pFontHeight;

            pTextColor = player.uSkillPoints != 0 ? ui_character_bonus_text_color : ui_character_default_text_color;
            drawCell(pX, pY, pTextColor, Format.format("{}", player.uSkillPoints), 84);
            pY += pFontHeight;

            pTextColor = GetConditionDrawColor(player.GetMajorConditionIdx());
            drawCell(pX, pY, pTextColor, localization.characterConditionName(player.GetMajorConditionIdx()), 84);
            pY += pFontHeight;

            String pText = player.uQuickSpell != SpellId.SPELL_NONE
                    ? GuiDeps.deps.spellShortName(player.uQuickSpell)
                    : localization.str(LstrId.LSTR_NONE);
            drawCell(pX, pY, colorTable.White, pText, 84);

            pX += 94;
        }

        Color pTextColor;
        if (pParty.GetPartyReputation() >= 0) {
            pTextColor = pParty.GetPartyReputation() <= 5
                    ? ui_character_default_text_color
                    : ui_character_bonus_text_color_neg;
        } else {
            pTextColor = ui_character_bonus_text_color;
        }

        String rep = Format.format("{}: {::}{}\f00000", localization.str(LstrId.LSTR_REPUTATION), pTextColor.tag(),
                GetReputationString(pParty.GetPartyReputation()));
        DrawText(assets.pFontArrus, new Vec2i(22, 323), colorTable.White, rep, pGUIWindow_CurrentMenu.frameRect);
        String fame = Format.format("\r261{}: {}", localization.str(LstrId.LSTR_FAME), pParty.fame());
        DrawText(assets.pFontArrus, new Vec2i(0, 323), colorTable.White, fame, pGUIWindow_CurrentMenu.frameRect);
    }

    private static void drawCell(int x, int y, Color color, String text, int width) {
        pGUIWindow_CurrentMenu.DrawTextInRect(assets.pFontArrus, new Vec2i(x, y), color, text, width, 0);
    }
}
