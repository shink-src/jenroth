package org.jenroth.engine;

import org.jenroth.application.GameConfig;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.Overlays;
import org.jenroth.engine.graphics.Overlays.ActiveOverlayList;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.spells.CastSpellInfoHelpers;
import org.jenroth.engine.turnengine.TurnEngine;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.WindowType;
import org.jenroth.gui.ui.UIGame;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.media.audio.AudioPlayer;
import org.jenroth.utility.Flags;

/**
 * The parts of the engine, audio and GUI that {@link SaveLoad} calls into.
 */
interface SaveLoadDeps {
    default MapId currentLoadedMapId() {
        return Engine.engine._currentLoadedMapId;
    }

    default void setCurrentLoadedMapId(MapId map) {
        Engine.engine._currentLoadedMapId = map;
    }

    default void setLastLoadedSaveFileName(String fileName) {
        Engine.engine._lastLoadedSaveFileName = fileName;
    }

    default void setPendingTransition(MapDestination destination) {
        Engine.engine._pendingTransition = destination;
    }

    default PersistentVariables persistentVariables() {
        return Engine.engine._persistentVariables;
    }

    default GameConfig config() {
        return Engine.engine.config;
    }

    default void addEngineFlags(Flags<EngineFlag> flags) {
        EngineGlobals.engineFlags = EngineGlobals.engineFlags.with(flags);
    }

    default void setGameStateLoading() {
        Engine.uGameState = GameState.GAME_STATE_LOADING_GAME;
    }

    default void statusBarSetEvent(LstrId event) {
        Engine.engine._statusBar.setEvent(event);
    }

    default void playUISound(SoundId sound) {
        AudioPlayer.pAudioPlayer.playUISound(sound);
    }

    default void cancelSpellCastInProgress() {
        CastSpellInfoHelpers.cancelSpellCastInProgress();
    }

    default void endTurnBased() {
        TurnEngine.pTurnEngine.End(false);
    }

    default ActiveOverlayList activeOverlayList() {
        return Overlays.pActiveOverlayList;
    }

    default void setActiveOverlayList(ActiveOverlayList overlays) {
        Overlays.pActiveOverlayList = overlays;
    }

    default void setCurrentScreenType(ScreenType screen) {
        GUIWindow.current_screen_type = screen;
    }

    default void setCurrentCharacterScreenWindow(WindowType window) {
        GUIWindow.current_character_screen_window = window;
    }

    default void SetUserInterface(PartyAlignment alignment) {
        GUIWindow.SetUserInterface(alignment);
    }

    default void disableBookFlashing() {
        UIGame.bFlashQuestBook = false;
        UIGame.bFlashAutonotesBook = false;
        UIGame.bFlashHistoryBook = false;
    }

    default void GUI_UpdateWindows() {
        GUIWindow.GUI_UpdateWindows();
    }

    default void closeCurrentMenu() {
        GUIWindow.pGUIWindow_CurrentMenu = GUIWindow.release(GUIWindow.pGUIWindow_CurrentMenu);
    }

    default RgbaImage makeViewportScreenshot(int width, int height) {
        return Renderer.render.MakeViewportScreenshot(width, height);
    }
}
