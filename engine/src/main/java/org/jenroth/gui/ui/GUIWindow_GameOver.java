package org.jenroth.gui.ui;

import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.string.Format;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7_data.GameOverNoSound;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.LstrId.*;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.GuiDeps.deps;

public class GUIWindow_GameOver extends GUIWindow {
    protected final UIMessageType _releaseEvent;
    protected boolean _showPopUp = false;
    protected final GraphicsImage _winnerCert;

    public GUIWindow_GameOver() {
        this(UIMessageType.UIMSG_OnGameOverWindowClose);
    }

    public GUIWindow_GameOver(UIMessageType releaseEvent) {
        super(WindowType.WINDOW_GAME_OVER, new Vec2i(0, 0), render.GetRenderDimensions());
        _releaseEvent = releaseEvent;
        gameTimer.setPaused(true);
        prev_screen_type = current_screen_type;
        current_screen_type = ScreenType.SCREEN_GAMEOVER_WINDOW;
        deps.GameOver_Setup();
        _winnerCert = deps.CreateWinnerCertificate();
        sHint = Format.format("{}\n \n{}\n \n{}",
                localization.str(LSTR_CONGRATULATIONS_ADVENTURER),
                localization.str(LSTR_WE_HOPE_THAT_YOUVE_ENJOYED_PLAYING_MIGHT),
                localization.str(LSTR_THE_MIGHT_AND_MAGIC_VII_DEVELOPMENT_TEAM));
    }

    @Override
    public void Update() {
        // draw winners certificate background
        assert _winnerCert != null;
        render.DrawQuad2D(_winnerCert, new Recti(new Vec2i(0, 0), _winnerCert.size()),
                new Recti(new Vec2i(0, 0), render.GetRenderDimensions()));

        // draw pop up box
        if (_showPopUp) {
            Recti popupRect = new Recti(120, 140, 400, 100);
            DrawMessageBox(popupRect, Format.format("{}\n \n{}", sHint, localization.str(LSTR_PRESS_ESCAPE)));
        }
    }

    @Override
    public void close() {
        engine._messageQueue.addMessageCurrentFrame(_releaseEvent, 0, 0);

        current_screen_type = prev_screen_type;
        GameOverNoSound = false;
        gameTimer.setPaused(false);

        _winnerCert.close();
        super.close();
    }

    public boolean toggleAndTestFinished() {
        if (_showPopUp)
            return true;

        _showPopUp = true;
        return false;
    }
}
