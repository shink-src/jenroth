package org.jenroth.gui;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.io.InputAction;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.library.color.ColorTable.colorTable;

public class GUIButton {
    public static GUIButton pBtn_CloseBook;
    public static GUIButton pBtn_InstallRemoveSpell;
    public static GUIButton pBtn_Autonotes_Instructors;
    public static GUIButton pBtn_Autonotes_Misc;
    public static GUIButton pBtn_Book_6;
    public static GUIButton pBtn_Book_5;
    public static GUIButton pBtn_Book_4;
    public static GUIButton pBtn_Book_3;
    public static GUIButton pBtn_Book_2;
    public static GUIButton pBtn_Book_1;

    public static GUIButton pBtn_ExitCancel;
    public static GUIButton pBtn_YES;

    public static GUIButton pButton_RestUI_Main;
    public static GUIButton pButton_RestUI_Exit;
    public static GUIButton pButton_RestUI_Wait5Minutes;
    public static GUIButton pButton_RestUI_WaitUntilDawn;
    public static GUIButton pButton_RestUI_Wait1Hour;

    public static GUIButton pCharacterScreen_ExitBtn;
    public static GUIButton pCharacterScreen_AwardsBtn;
    public static GUIButton pCharacterScreen_InventoryBtn;
    public static GUIButton pCharacterScreen_SkillsBtn;
    public static GUIButton pCharacterScreen_StatsBtn;
    public static GUIButton pCharacterScreen_DollBtn;
    public static GUIButton pCharacterScreen_DetalizBtn;

    public static GUIButton pBtn_NPCRight;
    public static GUIButton pBtn_NPCLeft;
    public static GUIButton pBtn_GameSettings;
    public static GUIButton pBtn_QuickReference;
    public static GUIButton pBtn_CastSpell;
    public static GUIButton pBtn_Rest;
    public static GUIButton pBtn_History;
    public static GUIButton pBtn_Calendar;
    public static GUIButton pBtn_Maps;
    public static GUIButton pBtn_Autonotes;
    public static GUIButton pBtn_Quests;

    public static GUIButton pMMT_MainMenu_BtnMM6;
    public static GUIButton pMMT_MainMenu_BtnMM7;
    public static GUIButton pMMT_MainMenu_BtnMM8;
    public static GUIButton pMMT_MainMenu_BtnContinue;
    public static GUIButton pMMT_MainMenu_BtnExit;

    public static GUIButton pBtn_Up;
    public static GUIButton pBtn_Down;
    public static GUIButton pBtn_Scroll;

    public static GUIButton pBtn_Resume;
    public static GUIButton pBtn_QuitGame;
    public static GUIButton pBtn_GameControls;
    public static GUIButton pBtn_LoadGame;
    public static GUIButton pBtn_SaveGame;
    public static GUIButton pBtn_NewGame;

    public static GUIButton pBtn_SliderRight;
    public static GUIButton pBtn_SliderLeft;

    public static GUIButton pBtnDownArrow;
    public static GUIButton pBtnArrowUp;
    public static GUIButton pBtnCancel;
    public static GUIButton pBtnLoadSlot;

    public static GUIButton pBtn_ZoomOut;
    public static GUIButton pBtn_ZoomIn;

    public String id = ""; // Button id, so that buttons can be referenced from tests.
    public Recti rect = new Recti();
    public ButtonType uButtonType = ButtonType.BUTTON_TYPE_NORMAL;
    public int uData = 0; // may be pMessageType
    public UIMessageType msg = UIMessageType.UIMSG_0;
    public int msg_param = 0;
    public int field_28 = 0;
    public boolean field_2C_is_pushed = false;
    public GUIWindow pParent = null;
    public final List<GraphicsImage> vTextures = new ArrayList<>();
    public InputAction action = InputAction.INPUT_ACTION_INVALID;
    public String label = ""; // Shown in the status bar on hover. Dialogue options draw it as the option text.
    public String field_75 = "";

    public void release() {
        pParent.vButtons.remove(this);
    }

    public void drawLabel(String text, GUIFont font, Color color) {
        drawLabel(text, font, color, colorTable.Black);
    }

    public void drawLabel(String text, GUIFont font, Color color, Color shadowColor) {
        Vec2i position = new Vec2i(rect.x() + (rect.w() - font.getLineWidth(text)) / 2,
                rect.y() + (rect.h() - font.getHeight()) / 2);
        GUIWindow.drawText(font, position, color, text, pParent.frameRect, 0, shadowColor);
    }

    public boolean contains(int x, int y) {
        return rect.contains(new Vec2i(x, y));
    }

    public boolean contains(Vec2i position) {
        return rect.contains(position);
    }

    /**
     * Hit test against the oval inscribed in {@code rect}, which is the shape of a {@code BUTTON_TYPE_CHARACTER}
     * button.
     *
     * @param position                      Point to test.
     * @return                              Whether the point is inside the oval.
     */
    public boolean containsOval(Vec2i position) {
        assert uButtonType == ButtonType.BUTTON_TYPE_CHARACTER;

        if (rect.isEmpty())
            return false;

        Vec2i center = rect.center();
        int dx = position.x() - center.x();
        int dy = position.y() - center.y();
        int semiW = rect.w() / 2;
        int semiH = rect.h() / 2;
        return 1.0 * dx * dx / (semiW * semiW) + 1.0 * dy * dy / (semiH * semiH) < 1.0;
    }
}
