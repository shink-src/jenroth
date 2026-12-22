package org.jenroth.engine.tables;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.data.FrameFlag.FRAME_FIRST;
import static org.jenroth.engine.data.FrameFlag.FRAME_HAS_MORE;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.data.IconFrameData;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.utility.string.Ascii;

public final class IconFrameTable {
    public static IconFrameTable pIconsFrameTable = null;

    private List<IconFrameData> _frames = new ArrayList<>();
    private GraphicsImage[] _textures = new GraphicsImage[0];

    /**
     * @param frames                        Frames of all animations, the frames of one animation follow each other.
     */
    public void setFrames(List<IconFrameData> frames) {
        _frames = new ArrayList<>(frames);
        _textures = new GraphicsImage[_frames.size()];
    }

    public int animationId(String animationName) { // By animation name.
        for (int i = 0; i < _frames.size(); i++)
            if (Ascii.noCaseEquals(animationName, _frames.get(i).animationName))
                return i;
        return -1;
    }

    public Duration animationLength(int animationId) {
        IconFrameData icon = _frames.get(animationId);
        assert icon.flags.has(FRAME_FIRST);
        return icon.animationLength;
    }

    public GraphicsImage animationFrame(int animationId, Duration frameTime) {
        IconFrameData icon = _frames.get(animationId);
        assert icon.flags.has(FRAME_FIRST);

        if (!icon.flags.has(FRAME_HAS_MORE))
            return loadTexture(animationId);

        assert icon.animationLength.isNonZero();
        Duration t = frameTime.mod(icon.animationLength);

        int i;
        for (i = animationId; t.compareTo(_frames.get(i).frameLength) >= 0; i++)
            t = t.minus(_frames.get(i).frameLength);
        return loadTexture(i);
    }

    private GraphicsImage loadTexture(int frameId) {
        assert _textures.length == _frames.size();

        if (_textures[frameId] == null)
            _textures[frameId] = assets.getIcon(_frames.get(frameId).textureName);
        return _textures[frameId];
    }
}
