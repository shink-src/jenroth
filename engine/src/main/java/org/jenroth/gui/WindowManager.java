package org.jenroth.gui;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.media.MPlayer.pMediaPlayer;

public class WindowManager {
    public void deleteAllVisibleWindows() {
        GUIWindow.pDialogueWindow = GUIWindow.release(GUIWindow.pDialogueWindow);
        GUIWindow.pGUIWindow_ScrollWindow = GUIWindow.release(GUIWindow.pGUIWindow_ScrollWindow);
        GUIWindow.pGUIWindow_CastTargetedSpell = GUIWindow.release(GUIWindow.pGUIWindow_CastTargetedSpell);
        GUIWindow.pGameOverWindow = GUIWindow.release(GUIWindow.pGameOverWindow);
        GUIWindow.pGUIWindow_BranchlessDialogue = GUIWindow.release(GUIWindow.pGUIWindow_BranchlessDialogue);
        GUIWindow.window_SpeakInHouse = GUIWindow.release(GUIWindow.window_SpeakInHouse);
        GUIWindow.pGUIWindow_CurrentChest = GUIWindow.release(GUIWindow.pGUIWindow_CurrentChest);
        GUIWindow.pGUIWindow_CurrentMenu = GUIWindow.release(GUIWindow.pGUIWindow_CurrentMenu);

        // Only primary window should be left now
        assert GUIWindow.lWindowList.size() == 1 : "Leaking GUIWindows";

        // reset screen state after deleting all windows
        GUIWindow.current_screen_type = ScreenType.SCREEN_GAME;
        engine._messageQueue.clearAll();

        // TODO(captainurist): Unload() un-pauses the game timer, which is not always the right thing to do.
        //                     So we hack. Find a better way.
        boolean wasPaused = gameTimer.isPaused();
        pMediaPlayer.unload();
        gameTimer.setPaused(wasPaused);
    }
}
