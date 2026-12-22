package org.jenroth.engine.tables;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.data.FrameFlag.FRAME_FIRST;
import static org.jenroth.engine.data.FrameFlag.FRAME_HAS_MORE;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.data.TextureFrameData;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.utility.string.Ascii;

public final class TextureFrameTable {
    public static TextureFrameTable pTextureFrameTable = null;

    private List<TextureFrameData> _frames = new ArrayList<>();
    private GraphicsImage[] _textures = new GraphicsImage[0];

    public TextureFrameTable() {
    }

    public TextureFrameTable(List<TextureFrameData> frames) {
        setFrames(frames);
    }

    /**
     * @param frames                        Frames of all animations, the frames of one animation follow each other.
     */
    public void setFrames(List<TextureFrameData> frames) {
        _frames = new ArrayList<>(frames);
        _textures = new GraphicsImage[_frames.size()];
    }

    public int animationId(String textureName) {
        for (int i = 0; i < _frames.size(); i++)
            if (Ascii.noCaseEquals(textureName, _frames.get(i).textureName))
                return i;
        return -1;
    }

    /**
     * @param animationId                   Animation index in this table.
     * @return                              Total duration of the corresponding animation. Passed frame must be the
     *                                      first one in a sequence.
     */
    public Duration animationLength(int animationId) {
        TextureFrameData data = _frames.get(animationId);
        assert data.flags.has(FRAME_FIRST);
        return data.animationLength;
    }

    /**
     * @param frameId                       Frame index in this table.
     * @return                              Dwell time of the frame.
     */
    public Duration animationFrameLength(int frameId) {
        return _frames.get(frameId).frameLength;
    }

    public GraphicsImage animationFrame(int animationId, Duration frameTime) {
        TextureFrameData data = _frames.get(animationId);
        assert data.flags.has(FRAME_FIRST);

        if (!data.flags.has(FRAME_HAS_MORE))
            return loadTexture(animationId);

        assert data.animationLength.isNonZero();
        Duration t = frameTime.mod(data.animationLength);

        int i;
        for (i = animationId; t.compareTo(_frames.get(i).frameLength) >= 0; i++)
            t = t.minus(_frames.get(i).frameLength);
        return loadTexture(i);
    }

    /**
     * @param animationId                   Index of an animation's first frame in this table.
     * @return                              Names in bitmaps.lod of the textures that the frames of the animation show.
     *                                      Empty if the index is outside of the table.
     */
    public List<String> animationTextureNames(int animationId) {
        if (animationId < 0 || animationId >= _frames.size())
            return List.of();

        List<String> result = new ArrayList<>();
        for (int frameId = animationId;; frameId++) {
            result.add(_frames.get(frameId).textureName);
            if (!_frames.get(frameId).flags.has(FRAME_HAS_MORE))
                break;
        }
        return result;
    }

    /**
     * Drops the textures of every frame. Frames load them again when {@link #animationFrame} next returns them.
     */
    public void resetLoadedTextures() {
        _textures = new GraphicsImage[_frames.size()];
    }

    private GraphicsImage loadTexture(int frameId) {
        assert _textures.length == _frames.size();

        if (_textures[frameId] == null)
            _textures[frameId] = assets.getBitmap(_frames.get(frameId).textureName);
        return _textures[frameId];
    }
}
