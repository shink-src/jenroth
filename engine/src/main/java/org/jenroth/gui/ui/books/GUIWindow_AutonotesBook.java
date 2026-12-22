package org.jenroth.gui.ui.books;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.tables.AutonoteTable.pAutonoteTxt;
import static org.jenroth.gui.GUIButton.pBtn_Autonotes;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jenroth.engine.LstrId;
import org.jenroth.engine.data.AutonoteType;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.gui.ui.BookButtonAction;
import org.jenroth.gui.ui.GUIWindow_Book;
import org.jenroth.gui.ui.GUIWindow_BooksButtonOverlay;
import org.jenroth.gui.ui.UIGame;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

public class GUIWindow_AutonotesBook extends GUIWindow_Book {
    public static AutonoteType autonoteBookDisplayType = AutonoteType.AUTONOTE_POTION_RECIPE;

    private static GraphicsImage ui_book_autonotes_background;

    private int _startingNotesIdx = 0;
    private int _currentPage = 0;
    private int _currentPageNotes = 0;
    private final List<Integer> _activeNotesIdx = new ArrayList<>();
    private final Map<Integer, Integer> _notesPerPage = new HashMap<>();

    public GUIWindow_AutonotesBook() {
        super();
        this.eWindowType = WindowType.WINDOW_AUTONOTES_BOOK;

        pChildBooksOverlay = new GUIWindow_BooksButtonOverlay(new Vec2i(527, 353), new Sizei(0, 0), pBtn_Autonotes);
        UIGame.bFlashAutonotesBook = false;

        ui_book_autonotes_background = assets.getIcon("sbautnot");
        ui_book_quest_div_bar = assets.getIcon("divbar");

        ui_book_button1_on = assets.getIcon("tab-an-6b");
        ui_book_button2_on = assets.getIcon("tab-an-7b");
        ui_book_button3_on = assets.getIcon("tab-an-1b");
        ui_book_button4_on = assets.getIcon("tab-an-2b");
        ui_book_button5_on = assets.getIcon("tab-an-3b");
        ui_book_button6_on = assets.getIcon("tab-an-5b");
        ui_book_button7_on = assets.getIcon("tab-an-4b");
        ui_book_button8_on = assets.getIcon("tab-an-8b");
        ui_book_button1_off = assets.getIcon("tab-an-6a");
        ui_book_button2_off = assets.getIcon("tab-an-7a");
        ui_book_button3_off = assets.getIcon("tab-an-1a");
        ui_book_button4_off = assets.getIcon("tab-an-2a");
        ui_book_button5_off = assets.getIcon("tab-an-3a");
        ui_book_button6_off = assets.getIcon("tab-an-5a");
        ui_book_button7_off = assets.getIcon("tab-an-4a");
        ui_book_button8_off = assets.getIcon("tab-an-8a");

        createBookButton(new Vec2i(398, 1), BookButtonAction.BOOK_PREV_PAGE, InputAction.INPUT_ACTION_DIALOG_LEFT,
                LstrId.LSTR_SCROLL_DOWN, ui_book_button1_on);
        createBookButton(new Vec2i(398, 38), BookButtonAction.BOOK_NEXT_PAGE, InputAction.INPUT_ACTION_DIALOG_RIGHT,
                LstrId.LSTR_SCROLL_UP, ui_book_button2_on);
        createBookButton(new Vec2i(398, 113), BookButtonAction.BOOK_NOTES_POTION, InputAction.INPUT_ACTION_INVALID,
                LstrId.LSTR_POTION_NOTES, ui_book_button3_on);
        createBookButton(new Vec2i(399, 150), BookButtonAction.BOOK_NOTES_FOUNTAIN, InputAction.INPUT_ACTION_INVALID,
                LstrId.LSTR_FOUNTAIN_NOTES, ui_book_button4_on);
        createBookButton(new Vec2i(397, 188), BookButtonAction.BOOK_NOTES_OBELISK, InputAction.INPUT_ACTION_INVALID,
                LstrId.LSTR_OBELISK_NOTES, ui_book_button5_on);
        createBookButton(new Vec2i(397, 226), BookButtonAction.BOOK_NOTES_SEER, InputAction.INPUT_ACTION_INVALID,
                LstrId.LSTR_SEER_NOTES, ui_book_button6_on);
        createBookButton(new Vec2i(397, 264), BookButtonAction.BOOK_NOTES_MISC, InputAction.INPUT_ACTION_INVALID,
                LstrId.LSTR_MISCELLANEOUS_NOTES, ui_book_button7_on);
        createBookButton(new Vec2i(397, 302), BookButtonAction.BOOK_NOTES_INSTRUCTORS, InputAction.INPUT_ACTION_INVALID,
                LstrId.LSTR_INSTRUCTORS, ui_book_button8_on);

        recalculateCurrentNotesTypePages();
    }

    private GUIButton createBookButton(Vec2i offset, BookButtonAction action, InputAction inputAction, LstrId label,
                                       GraphicsImage texture) {
        return CreateButton(pViewport.topLeft().plus(offset), new Sizei(50, 34), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_ClickBooksBtn, action.ordinal(), inputAction, localization.str(label), texture);
    }

    protected void recalculateCurrentNotesTypePages() {
        _startingNotesIdx = 0;
        _currentPage = 0;
        _currentPageNotes = 0;
        _activeNotesIdx.clear();
        for (int i : pParty._autonoteBits.indices()) {
            if (pParty._autonoteBits.test(i) && autonoteBookDisplayType == pAutonoteTxt[i].eType
                    && !pAutonoteTxt[i].pText.isEmpty()) {
                _activeNotesIdx.add(i);
            }
        }
    }

    private void drawBookQuad(GraphicsImage texture, int x, int y) {
        render.DrawQuad2D(texture, pViewport.topLeft().plus(new Vec2i(x, y)));
    }

    /**
     * Draws a notes type tab and switches to its notes if it was clicked.
     *
     * @return                              Whether the displayed note type has changed.
     */
    private boolean updateNotesTab(BookButtonAction action, AutonoteType type, GraphicsImage on, Vec2i onPos,
                                   GraphicsImage off, Vec2i offPos) {
        boolean changed = false;
        if (_bookButtonClicked != 0 && _bookButtonAction == action && autonoteBookDisplayType != type) {
            pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);
            autonoteBookDisplayType = type;
            changed = true;
        }

        if (autonoteBookDisplayType == type) {
            drawBookQuad(on, onPos.x(), onPos.y());
        } else {
            drawBookQuad(off, offPos.x(), offPos.y());
        }
        return changed;
    }

    @Override
    public void Update() {
        render.DrawQuad2D(ui_exit_cancel_button_background, new Vec2i(471, 445));

        render.DrawQuad2D(ui_book_autonotes_background, pViewport.topLeft());
        if ((_bookButtonClicked != 0 && _bookButtonAction == BookButtonAction.BOOK_PREV_PAGE) || _startingNotesIdx == 0) {
            drawBookQuad(ui_book_button1_off, 407, 2);
        } else {
            drawBookQuad(ui_book_button1_on, 398, 1);
        }

        if ((_bookButtonClicked != 0 && _bookButtonAction == BookButtonAction.BOOK_NEXT_PAGE)
                || _startingNotesIdx + _currentPageNotes >= _activeNotesIdx.size()) {
            drawBookQuad(ui_book_button2_off, 407, 38);
        } else {
            drawBookQuad(ui_book_button2_on, 398, 38);
        }

        boolean noteTypeChanged = updateNotesTab(BookButtonAction.BOOK_NOTES_POTION, AutonoteType.AUTONOTE_POTION_RECIPE,
                ui_book_button3_on, new Vec2i(398, 113), ui_book_button3_off, new Vec2i(408, 113));
        noteTypeChanged |= updateNotesTab(BookButtonAction.BOOK_NOTES_FOUNTAIN, AutonoteType.AUTONOTE_STAT_HINT,
                ui_book_button4_on, new Vec2i(399, 150), ui_book_button4_off, new Vec2i(408, 150));
        noteTypeChanged |= updateNotesTab(BookButtonAction.BOOK_NOTES_OBELISK, AutonoteType.AUTONOTE_OBELISK,
                ui_book_button5_on, new Vec2i(397, 188), ui_book_button5_off, new Vec2i(408, 188));
        noteTypeChanged |= updateNotesTab(BookButtonAction.BOOK_NOTES_SEER, AutonoteType.AUTONOTE_SEER,
                ui_book_button6_on, new Vec2i(397, 226), ui_book_button6_off, new Vec2i(408, 226));
        noteTypeChanged |= updateNotesTab(BookButtonAction.BOOK_NOTES_MISC, AutonoteType.AUTONOTE_MISC,
                ui_book_button7_on, new Vec2i(397, 264), ui_book_button7_off, new Vec2i(408, 263));
        noteTypeChanged |= updateNotesTab(BookButtonAction.BOOK_NOTES_INSTRUCTORS, AutonoteType.AUTONOTE_TEACHER,
                ui_book_button8_on, new Vec2i(397, 302), ui_book_button8_off, new Vec2i(408, 302));

        // for title
        DrawTitleText(assets.pFontBookTitle, 0, 22, ui_book_autonotes_title_color, localization.str(LstrId.LSTR_AUTO_NOTES),
                3, pViewport);

        if (_bookButtonClicked == BOOK_BUTTON_PRESSED_FRAMES) {
            if (_bookButtonAction.compareTo(BookButtonAction.BOOK_NOTES_POTION) >= 0
                    && _bookButtonAction.compareTo(BookButtonAction.BOOK_NOTES_INSTRUCTORS) <= 0) {
                if (noteTypeChanged) {
                    recalculateCurrentNotesTypePages();
                }
            } else {
                if (_bookButtonAction == BookButtonAction.BOOK_NEXT_PAGE
                        && _startingNotesIdx + _currentPageNotes < _activeNotesIdx.size()) {
                    pAudioPlayer.playUISound(SoundId.SOUND_openbook);
                    _startingNotesIdx += _currentPageNotes;
                    _notesPerPage.put(_currentPage, _currentPageNotes);
                    _currentPage++;
                }
                if (_bookButtonAction == BookButtonAction.BOOK_PREV_PAGE && _startingNotesIdx != 0) {
                    pAudioPlayer.playUISound(SoundId.SOUND_openbook);
                    _currentPage--;
                    _startingNotesIdx -= _notesPerPage.get(_currentPage);
                }
            }
        }

        if (_bookButtonClicked != 0) {
            _bookButtonClicked--;
        }

        _currentPageNotes = 0;

        // for other text
        Recti autonotes_frameRect = new Recti(48, 70, 360, 264);
        for (int i = _startingNotesIdx; i < _activeNotesIdx.size(); ++i) {
            _currentPageNotes++;

            String text = pAutonoteTxt[_activeNotesIdx.get(i)].pText;
            DrawText(assets.pFontBookOnlyShadow, new Vec2i(1, 0), ui_book_autonotes_text_color, text, autonotes_frameRect);
            int pTextHeight = assets.pFontBookOnlyShadow.CalcTextHeight(text, autonotes_frameRect.w(), 1);
            if (autonotes_frameRect.y() + pTextHeight > autonotes_frameRect.h()) {
                break;
            }

            render.DrawQuad2D(ui_book_quest_div_bar, new Vec2i(100, autonotes_frameRect.y() + pTextHeight + 12));
            autonotes_frameRect = autonotes_frameRect.withY(autonotes_frameRect.y() + pTextHeight + 24);
        }
    }
}
