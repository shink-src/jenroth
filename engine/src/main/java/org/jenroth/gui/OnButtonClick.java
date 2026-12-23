package org.jenroth.gui;

import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.engine.data.SoundId;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

public class OnButtonClick extends GUIWindow {
    protected final GUIButton _button;
    protected final boolean _playSound;

    public OnButtonClick(Vec2i position, Sizei dimensions, GUIButton button) {
        this(position, dimensions, button, "", true);
    }

    public OnButtonClick(Vec2i position, Sizei dimensions, GUIButton button, String hint) {
        this(position, dimensions, button, hint, true);
    }

    public OnButtonClick(Vec2i position, Sizei dimensions, GUIButton button, String hint, boolean playSound) {
        super(WindowType.WINDOW_PRESSED_BUTTON, position, dimensions, hint);
        _button = button;
        _playSound = playSound;
    }

    @Override
    public void update() {
        if (_playSound)
            pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);
        render.drawQuad2D(_button.vTextures.get(0), frameRect.topLeft());
        if (!sHint.isEmpty())
            _button.drawLabel(sHint, assets.pFontCreate, colorTable.White);
        close();
    }
}
