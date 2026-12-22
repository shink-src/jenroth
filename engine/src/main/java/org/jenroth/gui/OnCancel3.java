package org.jenroth.gui;

import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.engine.data.SoundId;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

public class OnCancel3 extends GUIWindow {
    private final GUIButton _button;

    public OnCancel3(Vec2i position, Sizei dimensions, GUIButton button) {
        this(position, dimensions, button, "");
    }

    public OnCancel3(Vec2i position, Sizei dimensions, GUIButton button, String hint) {
        super(WindowType.WINDOW_LOAD_GAME_CANCEL_BUTTON, position, dimensions, hint);
        _button = button;
    }

    @Override
    public void Update() {
        if (!sHint.isEmpty())
            pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);
        render.DrawQuad2D(_button.vTextures.get(0), frameRect.topLeft());
        engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
        close();
    }
}
