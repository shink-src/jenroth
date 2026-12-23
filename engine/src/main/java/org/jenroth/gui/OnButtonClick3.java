package org.jenroth.gui;

import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.engine.data.SoundId;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

public class OnButtonClick3 extends GUIWindow {
    private final GUIButton button;

    public OnButtonClick3(WindowType windowType, Vec2i position, Sizei dimensions, GUIButton button) {
        this(windowType, position, dimensions, button, "");
    }

    public OnButtonClick3(WindowType windowType, Vec2i position, Sizei dimensions, GUIButton button, String hint) {
        super(windowType, position, dimensions, hint);
        this.button = button;
    }

    @Override
    public void update() {
        pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);
        render.drawQuad2D(button.vTextures.get(1), frameRect.topLeft());
        if (!sHint.isEmpty())
            button.drawLabel(sHint, assets.pFontCreate, colorTable.White);
        close();
    }
}
