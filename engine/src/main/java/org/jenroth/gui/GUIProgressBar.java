package org.jenroth.gui;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.PartyAlignment;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.string.Format;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.tables.IconFrameTable.pIconsFrameTable;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.library.color.ColorTable.colorTable;

public class GUIProgressBar {
    public static GUIProgressBar pGameLoadingUI_ProgressBar = new GUIProgressBar();

    public enum Type {
        TYPE_None,
        TYPE_Fullscreen,
        TYPE_Box
    }

    protected int uX = 0;
    protected int uY = 0;
    protected int uWidth = 0;
    protected int uHeight = 0;

    protected int uProgressMax = 0;
    protected int uProgressCurrent = 0;
    protected Type uType = Type.TYPE_None;

    protected GraphicsImage progressbar_dungeon; // struct Texture_MM7 pBardata;
    protected GraphicsImage progressbar_loading; // struct Texture_MM7 pLoadingProgress;
    protected GraphicsImage loading_bg;
    protected int turnHourIconId = 0;

    public boolean initialize(Type type) {
        if (loading_bg != null)
            return false;

        release();

        if (type == Type.TYPE_None)
            return true;
        uType = type;

        turnHourIconId = pIconsFrameTable.animationId("turnhour");

        if (uType == Type.TYPE_Fullscreen) {
            loading_bg = assets.getIcon(Format.format("loading{}.pcx", vrng.random(5) + 1));

            uProgressCurrent = 0;
            uX = 122;
            uY = 151;
            uWidth = 449;
            uHeight = 56;
            uProgressMax = 8;

            progressbar_loading = assets.getIcon("loadprog");
            draw();
            return true;
        } else {
            progressbar_dungeon = assets.getIcon(progressBarResource(pParty.alignment));
        }

        uProgressCurrent = 0;
        uProgressMax = 8;
        draw();
        return true;
    }

    public void reset(int maxProgress) {
        uProgressCurrent = 0;
        uProgressMax = maxProgress;
    }

    public void progress() {
        uProgressCurrent = Math.min(uProgressCurrent + 1, uProgressMax);
        draw();
    }

    public void release() {
        if (loading_bg != null) {
            assets.evict(loading_bg);
            loading_bg = null;
        }

        uType = Type.TYPE_None;
    }

    public void draw() {
        if (uType == Type.TYPE_Fullscreen)
            render.clearTarget();
        render.beginScene2D();

        if (uType != Type.TYPE_Fullscreen) {
            deps.drawGUI();
            GUIWindow.guiUpdateWindows();
            pParty.updateCharactersAndHirelingsEmotions();

            int boxX = boxOriginX(progressbar_dungeon);
            int boxY = boxOriginY(progressbar_dungeon);
            render.drawQuad2D(progressbar_dungeon, new Vec2i(boxX, boxY));
            render.drawQuad2D(pIconsFrameTable.animationFrame(turnHourIconId, Duration.fromTicks(0)),
                    new Vec2i(boxX + 20, boxY + 24));
            render.fillRect(new Recti(boxX + 94, boxY + 42,
                    (int) Math.floor((double) (113 * uProgressCurrent) / uProgressMax + 0.5f), 16), colorTable.Red);
        } else {
            if (loading_bg != null)
                render.drawQuad2D(loading_bg, new Vec2i(0, 0));
            render.setUIClipRect(new Recti(172, 459,
                    (int) ((double) (300 * uProgressCurrent) / uProgressMax), 12));
            render.drawQuad2D(progressbar_loading, new Vec2i(172, 459));
            render.resetUIClipRect();
        }

        render.present();
    }

    /**
     * Renders an MM7-styled progress indicator (alignment-themed stone/parchment bar, animated hourglass,
     * crimson fill bar, and bitmap-font status text) while {@code jscyl} upscales uncached textures.
     */
    public void drawUpscalingProgress(int completed, int total) {
        if (render == null || total <= 0)
            return;

        PartyAlignment alignment = pParty != null ? pParty.alignment : PartyAlignment.PartyAlignment_Neutral;
        GraphicsImage barBg = assets.getIcon(progressBarResource(alignment));
        int hourId = pIconsFrameTable != null ? pIconsFrameTable.animationId("turnhour") : -1;

        render.clearTarget();
        render.beginScene2D();
        render.resetUIClipRect();

        Sizei ui = render.getUiDimensions();
        int boxW = barBg != null ? barBg.width() : 300;
        int boxH = barBg != null ? barBg.height() : 84;
        int boxX = Math.max(0, (ui.w() - boxW) / 2);
        int boxY = Math.max(0, (ui.h() - boxH) / 2);

        if (barBg != null)
            render.drawQuad2D(barBg, new Vec2i(boxX, boxY));

        if (hourId >= 0) {
            long ticks = (System.currentTimeMillis() / 16L) & 0x7FFFFFFFL;
            GraphicsImage hourFrame = pIconsFrameTable.animationFrame(hourId, Duration.fromTicks((int) ticks));
            if (hourFrame != null)
                render.drawQuad2D(hourFrame, new Vec2i(boxX + 20, boxY + 24));
        }

        int clamped = Math.clamp(completed, 0, total);
        int fillW = (int) Math.floor((113.0 * clamped) / total + 0.5);
        if (fillW > 0)
            render.fillRect(new Recti(boxX + 94, boxY + 42, fillW, 16), colorTable.Red);

        GUIFont font = assets.pFontArrus != null ? assets.pFontArrus : assets.pFontLucida;
        if (font != null) {
            String label = Format.format("Upscaling textures... {} / {}", clamped, total);
            int textW = font.getLineWidth(label);
            int textX = Math.max(0, (ui.w() - textW) / 2);
            int textY = boxY + boxH + 10;
            font.drawText(new Recti(0, 0, ui.w(), ui.h()), new Vec2i(textX, textY),
                    colorTable.Jonquil, label, 0, colorTable.Black);
        }

        render.present();
    }

    private static int boxOriginX(GraphicsImage barBg) {
        if (pViewport != null && pViewport.w() > 0 && barBg != null)
            return pViewport.x() + Math.max(0, (pViewport.w() - barBg.width()) / 2);
        return 80;
    }

    private static int boxOriginY(GraphicsImage barBg) {
        if (pViewport != null && pViewport.h() > 0 && barBg != null)
            return pViewport.y() + Math.max(0, (pViewport.h() - barBg.height()) / 2);
        return 122;
    }

    public boolean isActive() {
        return uType != Type.TYPE_None;
    }

    public boolean isFullscreenActive() {
        return uType == Type.TYPE_Fullscreen;
    }

    public int percent() {
        return 100 * uProgressCurrent / uProgressMax;
    }

    private static String progressBarResource(PartyAlignment alignment) {
        return switch (alignment) {
            case PartyAlignment_Good -> "bardata-b";
            case PartyAlignment_Neutral -> "bardata";
            case PartyAlignment_Evil -> "bardata-c";
        };
    }
}
