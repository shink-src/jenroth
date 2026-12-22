package org.jenroth.application.gamestates;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.LstrId.LSTR_1999_THE_3DO_COMPANY_ALL_RIGHTS_RESERVED;
import static org.jenroth.media.MPlayer.pMediaPlayer;

import org.jenroth.engine.Engine;
import org.jenroth.engine.SaveLoad;
import org.jenroth.gui.GUIMessageQueue;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.ui.GUICredits;
import org.jenroth.gui.ui.GUIWindow_Load;
import org.jenroth.gui.ui.GUIWindow_MainMenu;
import org.jenroth.io.Mouse;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.media.IMovie;

/**
 * The parts of the engine that the game states call into and that tests replace.
 */
public interface GameStateDeps {
    /** A message from the GUI message queue. */
    record Message(UIMessageType type, int param, int param2) {}

    /** A GUI window owned by a state, closing it destroys it. */
    interface Window extends AutoCloseable {
        @Override
        void close();
    }

    interface MainMenuWindow extends Window {
        void processMessage(UIMessageType message);
    }

    interface LoadWindow extends Window {
        boolean hasSelectedSlot();

        String selectedSlotFileName();

        void slotClicked(int param, int param2);

        void loadButtonPressed();

        void downArrowPressed();

        void upArrowPressed();

        void cancelButtonPressed();

        void scrollWithMouse(Vec2i position);

        void quickLoad();
    }

    default IMovie loadFullScreenMovie(String movieFileName) {
        return pMediaPlayer.loadFullScreenMovie(movieFileName);
    }

    default void secondaryInitialization() {
        engine.SecondaryInitialization();
    }

    default void FinalInitialization() {
        Engine.FinalInitialization();
    }

    default ScreenType currentScreenType() {
        return GUIWindow.current_screen_type;
    }

    default void setCurrentScreenType(ScreenType screenType) {
        GUIWindow.current_screen_type = screenType;
    }

    default void setCurrentMenuId(MenuType menu) {
        GUIWindow.SetCurrentMenuID(menu);
    }

    default boolean haveMessages() {
        return engine._messageQueue.haveMessages();
    }

    default Message popMessage() {
        GUIMessageQueue.GUIMessage message = engine._messageQueue.popMessage();
        return new Message(message.type(), message.param(), message.param2());
    }

    default void clearMessages() {
        engine._messageQueue.clear();
    }

    default void closeBranchlessDialogue() {
        GUIWindow.pGUIWindow_BranchlessDialogue = GUIWindow.release(GUIWindow.pGUIWindow_BranchlessDialogue);
    }

    default MainMenuWindow createMainMenuWindow() {
        GUIWindow_MainMenu window = new GUIWindow_MainMenu();
        return new MainMenuWindow() {
            @Override
            public void processMessage(UIMessageType message) {
                window.processMessage(message);
            }

            @Override
            public void close() {
                window.close();
            }
        };
    }

    /**
     * @param isInGame                      Whether the game is running, as opposed to the main menu.
     * @return                              Load window, which is also the current menu window.
     */
    default LoadWindow createLoadWindow(boolean isInGame) {
        GUIWindow_Load window = new GUIWindow_Load(isInGame);
        GUIWindow.pGUIWindow_CurrentMenu = GUIWindow.replace(GUIWindow.pGUIWindow_CurrentMenu, window);
        return new LoadWindow() {
            @Override
            public boolean hasSelectedSlot() {
                return window.hasSelectedSlot();
            }

            @Override
            public String selectedSlotFileName() {
                return window.selectedSlot().fileName;
            }

            @Override
            public void slotClicked(int param, int param2) {
                window.slotClicked(param, param2 != 0);
            }

            @Override
            public void loadButtonPressed() {
                window.loadButtonPressed();
            }

            @Override
            public void downArrowPressed() {
                window.downArrowPressed();
            }

            @Override
            public void upArrowPressed() {
                window.upArrowPressed();
            }

            @Override
            public void cancelButtonPressed() {
                window.cancelButtonPressed();
            }

            @Override
            public void scrollWithMouse(Vec2i position) {
                window.scrollWithMouse(position);
            }

            @Override
            public void quickLoad() {
                window.quickLoad();
            }

            @Override
            public void close() {
                GUIWindow.pGUIWindow_CurrentMenu = GUIWindow.release(GUIWindow.pGUIWindow_CurrentMenu);
            }
        };
    }

    default Window createCredits() {
        GUICredits credits = new GUICredits();
        return credits::close;
    }

    default void GUI_UpdateWindows() {
        GUIWindow.GUI_UpdateWindows();
    }

    default void drawMM7CopyrightWindow() {
        String text = localization.str(LSTR_1999_THE_3DO_COMPANY_ALL_RIGHTS_RESERVED);
        int height = assets.pFontSmallnum.CalcTextHeight(text, 624, 24) + 2 * assets.pFontSmallnum.GetHeight() + 24;
        Recti window = GUIWindow.DrawMessageBox(new Recti(8, 470 - height, 624, height), "");
        Recti textRect = new Recti(window.x() + 12, window.y() + 12, window.w() - 28, window.h() - 12);
        GUIWindow.DrawTitleText(assets.pFontSmallnum, 0, 12, GUIWindow.ui_mainmenu_copyright_color, text, 3, textRect);
    }

    default String getCurrentQuickSave() {
        return SaveLoad.getCurrentQuickSave();
    }

    default Vec2i mousePosition() {
        return Mouse.mouse.position();
    }
}
