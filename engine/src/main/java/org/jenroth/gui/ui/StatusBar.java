package org.jenroth.gui.ui;

import org.jenroth.engine.LstrId;
import org.jenroth.engine.graphics.renderer.HudLayout;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7Data.uGameUIFontMain;
import static org.jenroth.engine.Mm7Data.uGameUIFontShadow;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.GUIWindow.drawText;
import static org.jenroth.gui.GUIWindow.pPrimaryWindow;
import static org.jenroth.gui.ui.UIGame.game_ui_statusbar;

public class StatusBar {
    public static final int EVENT_DURATION = 2000; // 2s
    public static final int EVENT_DURATION_SHORT = 500; // 0.5s

    private String statusString = "";
    private String eventStatusString = "";
    private long eventStatusExpireTime = 0;

    public String get() {
        if (eventStatusExpireTime != 0) {
            return eventStatusString;
        } else {
            return statusString;
        }
    }

    public void draw() {
        HudLayout hud = render.hudLayout();
        String status = get();
        if (!hud.floating() || !status.isEmpty())
            render.drawQuad2D(game_ui_statusbar, new Vec2i(hud.bottomShiftX(), 352));

        if (!status.isEmpty())
            drawText(assets.pFontLucida,
                    new Vec2i(assets.pFontLucida.alignTextCenter(450, status) + 11 + hud.bottomShiftX(), 357),
                    uGameUIFontMain, status, pPrimaryWindow.frameRect, 0, uGameUIFontShadow);
    }

    public void drawForced(String str, Color color) {
        HudLayout hud = render.hudLayout();
        render.drawQuad2D(game_ui_statusbar, new Vec2i(hud.bottomShiftX(), 352));
        drawText(assets.pFontLucida,
                new Vec2i(assets.pFontLucida.alignTextCenter(450, str) + 11 + hud.bottomShiftX(), 357), color, str,
                pPrimaryWindow.frameRect);
    }

    public void update() {
        // Was also checking that event timer is not stopped
        if (eventStatusExpireTime != 0 && platform.tickCount() >= eventStatusExpireTime)
            eventStatusExpireTime = 0;
    }

    public void setPermanent(String str) {
        if (!str.isEmpty() && eventStatusExpireTime == 0)
            statusString = str;
    }

    public void setPermanent(LstrId locId, Object... args) {
        setPermanent(localization.format(locId, args));
    }

    public void clearPermanent() {
        statusString = "";
    }

    public void clearAll() {
        statusString = "";
        clearEvent();
    }

    public void setEvent(String str) {
        eventStatusString = str;
        eventStatusExpireTime = platform.tickCount() + EVENT_DURATION;
    }

    public void setEvent(LstrId locId, Object... args) {
        setEvent(localization.format(locId, args));
    }

    public void setEventShort(String str) {
        eventStatusString = str;
        eventStatusExpireTime = platform.tickCount() + EVENT_DURATION_SHORT;
    }

    public void setEventShort(LstrId locId, Object... args) {
        setEventShort(localization.format(locId, args));
    }

    public void clearEvent() {
        eventStatusExpireTime = 0;
    }

    // TODO(captainurist): this only shows in some cases. Clicking the sky, terrain, a far away face or a building wall
    //                     is silent, and so is Space with nothing in reach. Make it consistent.
    public void nothingHere() {
        if (eventStatusExpireTime == 0)
            setEvent(LstrId.LSTR_NOTHING_HERE);
    }
}
