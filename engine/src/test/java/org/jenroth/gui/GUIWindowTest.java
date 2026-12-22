package org.jenroth.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

class GUIWindowTest {
    // Buttons are placed relative to their window and cover one pixel more than their size, like in vanilla.

    @Test
    void buttonsBelongToTheirWindow() {
        GUIWindow window = new GUIWindow(WindowType.WINDOW_GAME_MENU, new Vec2i(10, 20), new Sizei(100, 100));
        try {
            GUIButton first = window.CreateButton(new Vec2i(5, 5), new Sizei(10, 8), ButtonType.BUTTON_TYPE_NORMAL, 0,
                    UIMessageType.UIMSG_Escape, 0);
            GUIButton second = window.CreateButton("Second", new Vec2i(30, 5), new Sizei(10, 8),
                    ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_Escape, 0);

            assertEquals(new Recti(15, 25, 11, 9), first.rect);
            assertTrue(first.Contains(25, 33));
            assertFalse(first.Contains(26, 33));
            assertEquals("Second", window.GetControl(1).id);

            first.Release();
            assertEquals(List.of(second), window.vButtons);
            assertEquals(null, window.GetControl(1));
        } finally {
            GUIWindow.release(window);
        }
        assertTrue(window.vButtons.isEmpty());
        assertFalse(GUIWindow.lWindowList.contains(window));
    }

    @Test
    void characterButtonsAreOvals() {
        GUIWindow window = new GUIWindow(WindowType.WINDOW_GAME_MENU, new Vec2i(0, 0), new Sizei(100, 100));
        try {
            GUIButton button = window.CreateButton(new Vec2i(0, 0), new Sizei(20, 40),
                    ButtonType.BUTTON_TYPE_CHARACTER, 0, UIMessageType.UIMSG_Escape, 0);

            assertTrue(button.containsOval(button.rect.center()));
            assertTrue(button.containsOval(new Vec2i(2, 20)));
            assertFalse(button.containsOval(new Vec2i(2, 2)));
        } finally {
            GUIWindow.release(window);
        }
    }

    @Test
    void messagesPostedForTheNextFrameWaitForIt() {
        GUIMessageQueue queue = new GUIMessageQueue();
        queue.addMessageNextFrame(UIMessageType.UIMSG_Escape, 1);
        assertFalse(queue.haveMessages());
        assertEquals(UIMessageType.UIMSG_Invalid, queue.popMessage().type());

        queue.swapFrames();
        queue.addMessageCurrentFrame(UIMessageType.UIMSG_SelectSpell, 2);
        assertEquals(UIMessageType.UIMSG_Escape, queue.peekMessage().type());
        assertEquals(1, queue.popMessage().param());
        assertEquals(2, queue.popMessage().param());
        assertFalse(queue.haveMessages());
    }
}
