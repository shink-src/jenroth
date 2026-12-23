package org.jenroth.gui;

import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.engine.data.SoundId;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

public class OnSaveLoad extends GUIWindow {
    private final GUIButton button;

    public OnSaveLoad(Vec2i position, Sizei dimensions, GUIButton button) {
        this(position, dimensions, button, "");
    }

    public OnSaveLoad(Vec2i position, Sizei dimensions, GUIButton button, String hint) {
        super(WindowType.WINDOW_SAVE_LOAD_BUTTON, position, dimensions, hint);
        this.button = button;
    }

    @Override
    public void update() {
        if (!sHint.isEmpty())
            pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);
        render.drawQuad2D(button.vTextures.get(0), frameRect.topLeft());

        if (current_screen_type == ScreenType.SCREEN_SAVEGAME) {
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_SaveGame, 0, 0);
        } else {
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_LoadGame, 0, 0);
        }

        close();
    }
}
