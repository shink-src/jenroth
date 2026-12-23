package org.jenroth.gui.ui;

import java.nio.charset.StandardCharsets;

import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.gui.GUIFont;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.WindowType;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.RgbaImage;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.UIMessageType.UIMSG_CreditsFinished;
import static org.jenroth.library.color.ColorTable.colorTable;

public class GUICredits extends GUIWindow {
    private static final Recti creditsRect = new Recti(389, 19, 250, 440);

    private final GUIFont fontQuick;
    private final GUIFont fontCChar;

    private final GraphicsImage mm6TitleTexture;
    private final GraphicsImage creditsTexture;
    private float moveY = 0;

    public GUICredits() {
        super(WindowType.WINDOW_CREDITS, new Vec2i(0, 0), render.getRenderDimensions());
        fontQuick = GUIFont.loadFont("quick.fnt");
        fontCChar = GUIFont.loadFont("cchar.fnt");

        mm6TitleTexture = assets.getIcon("mm6title.pcx");

        String text = new String(engine.resources().eventsText("credits.txt").toByteArray(), StandardCharsets.ISO_8859_1);

        int height = fontQuick.getStringHeightWithSecondFont(fontCChar, text, creditsRect.w(), 0) + 2 * creditsRect.h();

        RgbaImage credits = RgbaImage.solid(new Color(), creditsRect.w(), height);
        fontQuick.drawCreditsEntry(fontCChar, 0, creditsRect.h(), creditsRect.w(), height, colorTable.CornFlowerBlue,
                colorTable.Primrose, colorTable.Black, text, credits);
        creditsTexture = GraphicsImage.create(credits);
    }

    @Override
    public void close() {
        assets.evict(mm6TitleTexture);
        creditsTexture.close();
        fontCChar.close();
        fontQuick.close();
        super.close();
    }

    @Override
    public void update() {
        render.drawQuad2D(mm6TitleTexture, new Vec2i(0, 0));
        render.setUIClipRect(creditsRect);
        render.drawQuad2D(creditsTexture, new Vec2i(creditsRect.x(), (int) (creditsRect.y() - moveY)));
        render.resetUIClipRect();

        moveY += 0.25f; // TODO(captainurist): #time gotta be dt-based.

        if (moveY >= creditsTexture.height())
            engine._messageQueue.addMessageCurrentFrame(UIMSG_CreditsFinished);
    }
}
