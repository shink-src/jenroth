package org.jenroth.gui.ui;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.jenroth.engine.Mm7Data;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;

public class UICharacterTest {
    private GUIWindow window;

    @AfterEach
    public void closeWindow() {
        if (window != null)
            window.close();
        GUIWindow.pGUIWindow_CurrentMenu = null;
        Mm7Data.dword_507CC0_activ_ch = -1;
        UICharacter.savedInventoryLeftClickButtonRect = new Recti();
    }

    @Test
    public void inventorySlotsCoverThePixelSize() {
        assertEquals(1, UICharacter.getSizeInInventorySlots(1));
        assertEquals(1, UICharacter.getSizeInInventorySlots(45));
        assertEquals(2, UICharacter.getSizeInInventorySlots(46));
        assertEquals(3, UICharacter.getSizeInInventorySlots(78));
    }

    @Test
    public void releasingSkillButtonsRestoresTheInventoryClickArea() {
        window = new GUIWindow(WindowType.WINDOW_CHARACTER_RECORD, new Vec2i(0, 0), new Sizei(640, 480));
        GUIWindow.pGUIWindow_CurrentMenu = window;
        GUIButton inventoryArea = window.createButton(new Vec2i(0, 0), new Sizei(476, 345),
                ButtonType.BUTTON_TYPE_NORMAL, 122, UIMessageType.UIMSG_InventoryLeftClick, 0);
        window.createButton(new Vec2i(24, 40), new Sizei(204, 10), ButtonType.BUTTON_TYPE_SKILLS, 0x8001,
                UIMessageType.UIMSG_SkillUp, 1);
        Recti area = inventoryArea.rect;
        UICharacter.savedInventoryLeftClickButtonRect = area;
        inventoryArea.rect = new Recti();
        Mm7Data.dword_507CC0_activ_ch = 0;

        UICharacter.characterUIReleaseButtons();

        assertIterableEquals(List.of(inventoryArea), window.vButtons);
        assertEquals(area, inventoryArea.rect);
        assertEquals(-1, Mm7Data.dword_507CC0_activ_ch);
    }
}
