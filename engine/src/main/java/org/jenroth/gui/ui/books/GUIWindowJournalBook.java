package org.jenroth.gui.ui.books;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.tables.HistoryTable.pHistoryTable;
import static org.jenroth.gui.GUIButton.pBtn_History;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.ShopScreen;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.gui.ui.BookButtonAction;
import org.jenroth.gui.ui.GUIWindowBook;
import org.jenroth.gui.ui.GUIWindowBooksButtonOverlay;
import org.jenroth.gui.ui.UIGame;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

public class GUIWindowJournalBook extends GUIWindowBook {
    private static GraphicsImage ui_book_journal_background;

    private int currentIdx = 0;
    private final List<Integer> journalIdx = new ArrayList<>();
    private final List<Integer> journalEntryPage = new ArrayList<>();

    public GUIWindowJournalBook() {
        super();
        eWindowType = WindowType.WINDOW_JOURNAL_BOOK;

        pChildBooksOverlay = new GUIWindowBooksButtonOverlay(new Vec2i(600, 361), new Sizei(0, 0), pBtn_History);
        UIGame.bFlashHistoryBook = false;

        ui_book_journal_background = assets.getIcon("sbplayrnot");

        ui_book_button1_on = assets.getIcon("tab-an-6b");
        ui_book_button2_on = assets.getIcon("tab-an-7b");
        ui_book_button1_off = assets.getIcon("tab-an-6a");
        ui_book_button2_off = assets.getIcon("tab-an-7a");

        createButton(pViewport.topLeft().plus(new Vec2i(398, 1)), ui_book_button1_on.size(),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickBooksBtn,
                BookButtonAction.BOOK_PREV_PAGE.ordinal(), InputAction.INPUT_ACTION_DIALOG_LEFT,
                localization.str(LstrId.LSTR_SCROLL_UP), ui_book_button1_on);
        createButton(pViewport.topLeft().plus(new Vec2i(398, 38)), ui_book_button2_on.size(),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickBooksBtn,
                BookButtonAction.BOOK_NEXT_PAGE.ordinal(), InputAction.INPUT_ACTION_DIALOG_RIGHT,
                localization.str(LstrId.LSTR_SCROLL_DOWN), ui_book_button2_on);

        int fontHeight = assets.pFontBookOnlyShadow.getHeight();
        int journalWidth = 360;
        int journalHeight = (fontHeight - 3) * 264 / fontHeight - 3;

        for (int i = 0; i < pParty.PartyTimes.HistoryEventTimes.length; i++) {
            if (pParty.PartyTimes.HistoryEventTimes[i].isValid()) {
                if (!pHistoryTable.historyLines[i + 1].pText.isEmpty()) {
                    String str = buildEntry(i + 1);
                    int pTextHeight = assets.pFontBookOnlyShadow.calcTextHeight(str, journalWidth, 1);
                    int pages = ((pTextHeight - (fontHeight - 3)) / journalHeight) + 1;
                    for (int j = 0; j < pages; ++j) {
                        journalIdx.add(i + 1);
                        journalEntryPage.add(j);
                    }
                }
            }
        }
    }

    private static String buildEntry(int historyIndex) {
        return buildDialogueString(pHistoryTable.historyLines[historyIndex].pText, 0, new NPCData(), null,
                HouseId.HOUSE_INVALID, ShopScreen.SHOP_SCREEN_INVALID,
                pParty.PartyTimes.HistoryEventTimes[historyIndex - 1]);
    }

    @Override
    public void update() {
        render.drawQuad2D(ui_exit_cancel_button_background, new Vec2i(471, 445));

        render.drawQuad2D(ui_book_journal_background, pViewport.topLeft());
        if ((_bookButtonClicked != 0 && _bookButtonAction == BookButtonAction.BOOK_PREV_PAGE) || currentIdx == 0) {
            render.drawQuad2D(ui_book_button1_off, pViewport.topLeft().plus(new Vec2i(407, 2)));
        } else {
            render.drawQuad2D(ui_book_button1_on, pViewport.topLeft().plus(new Vec2i(398, 1)));
        }

        if ((_bookButtonClicked != 0 && _bookButtonAction == BookButtonAction.BOOK_NEXT_PAGE)
                || (currentIdx + 1) >= journalIdx.size()) {
            render.drawQuad2D(ui_book_button2_off, pViewport.topLeft().plus(new Vec2i(407, 38)));
        } else {
            render.drawQuad2D(ui_book_button2_on, pViewport.topLeft().plus(new Vec2i(398, 38)));
        }

        // for title
        if (!journalIdx.isEmpty() && journalEntryPage.get(currentIdx) == 0
                && !pHistoryTable.historyLines[journalIdx.get(currentIdx)].pPageTitle.isEmpty()) {
            drawTitleText(assets.pFontBookTitle, 0, 22, ui_book_journal_title_color,
                    pHistoryTable.historyLines[journalIdx.get(currentIdx)].pPageTitle, 3, pViewport);
        }

        // for other text
        Recti journal_window = new Recti(48, 70, 360, 264);

        if (_bookButtonClicked == BOOK_BUTTON_PRESSED_FRAMES && _bookButtonAction == BookButtonAction.BOOK_NEXT_PAGE
                && (currentIdx + 1) < journalIdx.size()) {
            pAudioPlayer.playUISound(SoundId.SOUND_openbook);
            currentIdx++;
        }
        if (_bookButtonClicked == BOOK_BUTTON_PRESSED_FRAMES && _bookButtonAction == BookButtonAction.BOOK_PREV_PAGE
                && currentIdx != 0) {
            pAudioPlayer.playUISound(SoundId.SOUND_openbook);
            currentIdx--;
        }

        if (_bookButtonClicked != 0)
            _bookButtonClicked--;

        if (!journalIdx.isEmpty()) {
            String str = buildEntry(journalIdx.get(currentIdx));
            String pStringOnPage = assets.pFontBookOnlyShadow.getPageText(str,
                    new Sizei(journal_window.w(), journal_window.h()), 1, journalEntryPage.get(currentIdx));
            drawText(assets.pFontBookOnlyShadow, new Vec2i(1, 0), ui_book_journal_text_color, pStringOnPage,
                    journal_window, journal_window.y() + journal_window.h(), ui_book_journal_text_shadow);
        }
    }
}
