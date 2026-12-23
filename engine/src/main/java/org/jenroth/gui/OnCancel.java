package org.jenroth.gui;

import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.engine.data.SoundId;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

public class OnCancel extends GUIWindow {
    private final GUIButton button;

    public OnCancel(Vec2i position, Sizei dimensions, GUIButton button) {
        this(position, dimensions, button, "");
    }

    public OnCancel(Vec2i position, Sizei dimensions, GUIButton button, String hint) {
        super(WindowType.WINDOW_GENERIC_CANCEL, position, dimensions, hint);
        this.button = button;
    }

    @Override
    public void update() {
        if (sHint.isEmpty())
            pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);
        render.drawQuad2D(button.vTextures.get(0), frameRect.topLeft());
        engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
        close();
    }
}
