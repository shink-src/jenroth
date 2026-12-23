package org.jenroth.gui;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.PartyAlignment;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.string.Format;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Party.pParty;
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
        render.beginScene2D();

        if (uType != Type.TYPE_Fullscreen) {
            deps.drawGUI();
            GUIWindow.guiUpdateWindows();
            pParty.updateCharactersAndHirelingsEmotions();

            render.drawQuad2D(progressbar_dungeon, new Vec2i(80, 122));
            render.drawQuad2D(pIconsFrameTable.animationFrame(turnHourIconId, Duration.fromTicks(0)), new Vec2i(100, 146));
            render.fillRect(new Recti(174, 164,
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

    public boolean isActive() {
        return uType != Type.TYPE_None;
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
