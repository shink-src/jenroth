package org.jenroth.application;

import org.jenroth.gui.GUIFont;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.WindowType;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

/**
 * The GUI that {@link GameOver} draws with and that tests replace.
 */
interface GameOverDeps {
    default void closeHouseAndDialogue() {
        GUIWindow.window_SpeakInHouse = GUIWindow.release(GUIWindow.window_SpeakInHouse);
        GUIWindow.pDialogueWindow = GUIWindow.release(GUIWindow.pDialogueWindow);
    }

    default Window openWinnerCertificateWindow(Sizei size) {
        GUIWindow window = new GUIWindow(WindowType.WINDOW_WINNER_CERTIFICATE, new Vec2i(0, 0), size);
        return window::close;
    }

    default Font loadFont(String name) {
        GUIFont font = GUIFont.LoadFont(name);
        return new Font() {
            @Override
            public int GetHeight() {
                return font.GetHeight();
            }

            @Override
            public String WrapText(String inString, int width, int uX) {
                return font.WrapText(inString, width, uX);
            }

            @Override
            public void DrawTitleText(int horizontalMargin, int verticalMargin, Color color, String text,
                                      int lineSpacing, Recti frameRect) {
                GUIWindow.DrawTitleText(font, horizontalMargin, verticalMargin, color, text, lineSpacing, frameRect);
            }
        };
    }

    interface Window extends AutoCloseable {
        @Override
        void close();
    }

    /**
     * {@code GUIFont}, plus {@code GUIWindow::DrawTitleText} drawing with it.
     */
    interface Font {
        int GetHeight();

        String WrapText(String inString, int width, int uX);

        void DrawTitleText(int horizontalMargin, int verticalMargin, Color color, String text, int lineSpacing,
                           Recti frameRect);
    }
}
