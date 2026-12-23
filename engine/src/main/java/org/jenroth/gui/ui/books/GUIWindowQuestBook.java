package org.jenroth.gui.ui.books;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.tables.QuestTable.pQuestTable;
import static org.jenroth.gui.GUIButton.pBtn_Quests;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jenroth.engine.LstrId;
import org.jenroth.engine.QuestBit;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.gui.ButtonType;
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

public class GUIWindowQuestBook extends GUIWindowBook {
    private static GraphicsImage ui_book_quests_background;

    private int startingQuestIdx = 0;
    private int currentPage = 0;
    private int currentPageQuests = 0;
    private final List<QuestBit> activeQuestsIdx = new ArrayList<>();
    private final Map<Integer, Integer> questsPerPage = new HashMap<>();

    public GUIWindowQuestBook() {
        super();
        this.eWindowType = WindowType.WINDOW_QUEST_BOOK;

        pChildBooksOverlay = new GUIWindowBooksButtonOverlay(new Vec2i(493, 355), new Sizei(0, 0), pBtn_Quests);
        UIGame.bFlashQuestBook = false;

        ui_book_quests_background = assets.getIcon("sbquiknot");
        ui_book_quest_div_bar = assets.getIcon("divbar");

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

        for (QuestBit i : pQuestTable.indices())
            if (pParty._questBits.test(i) && !pQuestTable.get(i).isEmpty())
                activeQuestsIdx.add(i);
    }

    @Override
    public void update() {
        render.drawQuad2D(ui_exit_cancel_button_background, new Vec2i(471, 445));

        render.drawQuad2D(ui_book_quests_background, pViewport.topLeft());

        if ((_bookButtonClicked != 0 && _bookButtonAction == BookButtonAction.BOOK_PREV_PAGE)
                || startingQuestIdx == 0) {
            render.drawQuad2D(ui_book_button1_off, pViewport.topLeft().plus(new Vec2i(407, 2)));
        } else {
            render.drawQuad2D(ui_book_button1_on, pViewport.topLeft().plus(new Vec2i(398, 1)));
        }

        if ((_bookButtonClicked != 0 && _bookButtonAction == BookButtonAction.BOOK_NEXT_PAGE)
                || (startingQuestIdx + currentPageQuests) >= activeQuestsIdx.size()) {
            render.drawQuad2D(ui_book_button2_off, pViewport.topLeft().plus(new Vec2i(407, 38)));
        } else {
            render.drawQuad2D(ui_book_button2_on, pViewport.topLeft().plus(new Vec2i(398, 38)));
        }

        // for title
        drawTitleText(assets.pFontBookTitle, 0, 22, ui_book_quests_title_color,
                localization.str(LstrId.LSTR_CURRENT_QUESTS), 3, pViewport);

        // for other text
        Recti questbook_window = new Recti(48, 70, 360, 264);

        if (_bookButtonClicked == BOOK_BUTTON_PRESSED_FRAMES && _bookButtonAction == BookButtonAction.BOOK_NEXT_PAGE
                && (startingQuestIdx + currentPageQuests) < activeQuestsIdx.size()) {
            pAudioPlayer.playUISound(SoundId.SOUND_openbook);
            startingQuestIdx += currentPageQuests;
            questsPerPage.put(currentPage, currentPageQuests);
            currentPage++;
        }

        if (_bookButtonClicked == BOOK_BUTTON_PRESSED_FRAMES && _bookButtonAction == BookButtonAction.BOOK_PREV_PAGE
                && startingQuestIdx != 0) {
            pAudioPlayer.playUISound(SoundId.SOUND_openbook);
            currentPage--;
            startingQuestIdx -= questsPerPage.get(currentPage);
        }

        if (_bookButtonClicked != 0)
            _bookButtonClicked--;

        currentPageQuests = 0;

        for (int i = startingQuestIdx; i < activeQuestsIdx.size(); ++i) {
            currentPageQuests++;

            String text = pQuestTable.get(activeQuestsIdx.get(i));
            drawText(assets.pFontBookOnlyShadow, new Vec2i(1, 0), ui_book_quests_text_color, text, questbook_window);
            int pTextHeight = assets.pFontBookOnlyShadow.calcTextHeight(text, questbook_window.w(), 1);
            if ((questbook_window.y() + pTextHeight) > questbook_window.h())
                break;

            render.drawQuad2D(ui_book_quest_div_bar, new Vec2i(100, (questbook_window.y() + pTextHeight) + 12));
            questbook_window = questbook_window.withY(questbook_window.y() + pTextHeight + 24);
        }
    }
}
