package org.jenroth.gui.ui;

import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIFont;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.LstrId.LSTR_EXIT_DIALOGUE;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

public class GUIWindow_Book extends GUIWindow {
    protected GUIWindow pChildBooksOverlay;

    protected GraphicsImage ui_book_button8_off;
    protected GraphicsImage ui_book_button8_on;
    protected GraphicsImage ui_book_button7_off;
    protected GraphicsImage ui_book_button7_on;
    protected GraphicsImage ui_book_button6_off;
    protected GraphicsImage ui_book_button6_on;
    protected GraphicsImage ui_book_button5_off;
    protected GraphicsImage ui_book_button5_on;
    protected GraphicsImage ui_book_button4_off;
    protected GraphicsImage ui_book_button4_on;
    protected GraphicsImage ui_book_button3_off;
    protected GraphicsImage ui_book_button3_on;
    protected GraphicsImage ui_book_button2_off;
    protected GraphicsImage ui_book_button2_on;
    protected GraphicsImage ui_book_button1_off;
    protected GraphicsImage ui_book_button1_on;

    protected GraphicsImage ui_book_map_frame;
    protected GraphicsImage ui_book_quest_div_bar;

    protected static final int BOOK_BUTTON_PRESSED_FRAMES = 10; // How long a clicked book button stays drawn pressed.

    protected int _bookButtonClicked = 0; // Frames left to draw the pressed button, counts down from BOOK_BUTTON_PRESSED_FRAMES.
    protected BookButtonAction _bookButtonAction = BookButtonAction.BOOK_ZOOM_IN;

    public GUIWindow_Book() {
        super(WindowType.WINDOW_BOOK, new Vec2i(0, 0), render.GetRenderDimensions());
        initializeFonts();
        CreateButton(new Vec2i(475, 445), new Sizei(158, 34), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_Escape, 0, InputAction.INPUT_ACTION_INVALID, localization.str(LSTR_EXIT_DIALOGUE));
        current_screen_type = ScreenType.SCREEN_BOOKS;
        gameTimer.setPaused(true);
    }

    @Override
    public void close() {
        pAudioPlayer.playUISound(SoundId.SOUND_closebook);

        pChildBooksOverlay = release(pChildBooksOverlay);
        super.close();
    }

    public void bookButtonClicked(BookButtonAction action) {
        _bookButtonClicked = BOOK_BUTTON_PRESSED_FRAMES;
        _bookButtonAction = action;
    }

    /**
     * @offset 0x411AAA
     */
    private void initializeFonts() {
        pAudioPlayer.playUISound(SoundId.SOUND_openbook);

        ui_book_map_frame = assets.getIcon("mapbordr");

        if (assets.pFontBookCalendar == null)
            assets.pFontBookCalendar = GUIFont.LoadFont("book.fnt");
        if (assets.pFontBookTitle == null)
            assets.pFontBookTitle = GUIFont.LoadFont("book2.fnt");
        if (assets.pFontBookOnlyShadow == null)
            assets.pFontBookOnlyShadow = GUIFont.LoadFont("autonote.fnt");
        if (assets.pFontBookLloyds == null)
            assets.pFontBookLloyds = GUIFont.LoadFont("spell.fnt");
    }
}
