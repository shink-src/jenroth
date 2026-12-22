package org.jenroth.gui.ui;

import org.jenroth.engine.LstrId;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7_data.uGameUIFontMain;
import static org.jenroth.engine.Mm7_data.uGameUIFontShadow;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.GUIWindow.DrawText;
import static org.jenroth.gui.GUIWindow.pPrimaryWindow;
import static org.jenroth.gui.ui.UIGame.game_ui_statusbar;

public class StatusBar {
    public static final int EVENT_DURATION = 2000; // 2s
    public static final int EVENT_DURATION_SHORT = 500; // 0.5s

    private String _statusString = "";
    private String _eventStatusString = "";
    private long _eventStatusExpireTime = 0;

    public String get() {
        if (_eventStatusExpireTime != 0) {
            return _eventStatusString;
        } else {
            return _statusString;
        }
    }

    public void draw() {
        render.DrawQuad2D(game_ui_statusbar, new Vec2i(0, 352));

        String status = get();
        if (!status.isEmpty())
            DrawText(assets.pFontLucida, new Vec2i(assets.pFontLucida.AlignText_Center(450, status) + 11, 357),
                    uGameUIFontMain, status, pPrimaryWindow.frameRect, 0, uGameUIFontShadow);
    }

    public void drawForced(String str, Color color) {
        render.DrawQuad2D(game_ui_statusbar, new Vec2i(0, 352));
        DrawText(assets.pFontLucida, new Vec2i(assets.pFontLucida.AlignText_Center(450, str) + 11, 357), color, str,
                pPrimaryWindow.frameRect);
    }

    public void update() {
        // Was also checking that event timer is not stopped
        if (_eventStatusExpireTime != 0 && platform.tickCount() >= _eventStatusExpireTime)
            _eventStatusExpireTime = 0;
    }

    public void setPermanent(String str) {
        if (!str.isEmpty() && _eventStatusExpireTime == 0)
            _statusString = str;
    }

    public void setPermanent(LstrId locId, Object... args) {
        setPermanent(localization.format(locId, args));
    }

    public void clearPermanent() {
        _statusString = "";
    }

    public void clearAll() {
        _statusString = "";
        clearEvent();
    }

    public void setEvent(String str) {
        _eventStatusString = str;
        _eventStatusExpireTime = platform.tickCount() + EVENT_DURATION;
    }

    public void setEvent(LstrId locId, Object... args) {
        setEvent(localization.format(locId, args));
    }

    public void setEventShort(String str) {
        _eventStatusString = str;
        _eventStatusExpireTime = platform.tickCount() + EVENT_DURATION_SHORT;
    }

    public void setEventShort(LstrId locId, Object... args) {
        setEventShort(localization.format(locId, args));
    }

    public void clearEvent() {
        _eventStatusExpireTime = 0;
    }

    // TODO(captainurist): this only shows in some cases. Clicking the sky, terrain, a far away face or a building wall
    //                     is silent, and so is Space with nothing in reach. Make it consistent.
    public void nothingHere() {
        if (_eventStatusExpireTime == 0)
            setEvent(LstrId.LSTR_NOTHING_HERE);
    }
}
