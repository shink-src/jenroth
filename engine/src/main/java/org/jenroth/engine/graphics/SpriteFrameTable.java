package org.jenroth.engine.graphics;

import static org.jenroth.engine.graphics.SpriteEnumFunctions.mirrorFlagForOctant;
import static org.jenroth.engine.graphics.SpriteFrameFlag.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.AssetsManager;
import org.jenroth.engine.Seasons;
import org.jenroth.engine.data.DecorationData;
import org.jenroth.library.logger.Logger;
import org.jenroth.utility.string.Ascii;

public class SpriteFrameTable {
    public static SpriteFrameTable pSpriteFrameTable;

    public ArrayList<SpriteFrame> pSpriteSFrames = new ArrayList<>();

    /**
     * Indices into {@code pSpriteSFrames}, sorted by sprite name. Note that {@code pSpriteSFrames} itself is not
     * sorted. Contains only indices for 'a' (frontal?) sprites, so smaller in size than {@code pSpriteSFrames}.
     */
    public ArrayList<Integer> pSpriteEFrames = new ArrayList<>();

    /**
     * Drops the sprites of every frame. Frames load them again when {@code GetFrame()} or {@code GetFrameReversed()}
     * next returns them.
     */
    //----- (0044D4F6) --------------------------------------------------------
    public void resetLoadedSprites() {
        for (SpriteFrame spriteFrame : pSpriteSFrames) {
            spriteFrame.flags = spriteFrame.flags.without(SPRITE_FRAME_LOADED);
            Arrays.fill(spriteFrame.sprites, null);
        }
    }

    private interface ImageVisitor {
        void visit(SpriteFrame frame, int index, String name);
    }

    /**
     * Calls {@code visitor} for each of the eight sprites of each frame of an animation:
     * <ul>
     * <li>{@code frame} is the frame.
     * <li>{@code index} is the index of the sprite in {@code frame.sprites}.
     * <li>{@code name} is the name in sprites.lod of the image that belongs in that sprite. All sprites of a
     *     single-image frame get the same name, and a mirrored octant gets the name of its counterpart.
     * </ul>
     *
     * @param frames                        Frames of all animations.
     * @param spriteId                      Index of the animation's first frame in {@code frames}. Nothing is called
     *                                      if it's outside of {@code frames}.
     * @param visitor                       Visitor to call.
     */
    private static void visitImages(List<SpriteFrame> frames, int spriteId, ImageVisitor visitor) {
        if (spriteId < 0 || spriteId >= frames.size())
            return;

        for (int i = spriteId;; i++) {
            SpriteFrame frame = frames.get(i);
            if (frame.flags.has(SPRITE_FRAME_IMAGE1)) {
                for (int octant = 0; octant < 8; octant++)
                    visitor.visit(frame, octant, frame.textureName);
            } else {
                for (int octant = 0; octant < 8; octant++) {
                    // Octants go around the sprite, so 1 and 7, 2 and 6, and 3 and 5 are the same angle from either
                    // side. A mirrored octant draws the image of its counterpart, flipped.
                    int imageOctant = frame.flags.has(mirrorFlagForOctant(octant)) ? (8 - octant) % 8 : octant;
                    visitor.visit(frame, octant, frame.textureName + imageOctant);
                }
            }

            if (!frame.flags.has(SPRITE_FRAME_HAS_MORE))
                break;
        }
    }

    /**
     * Loads the sprites of every frame of an animation, unless they're loaded already. An image that's missing from
     * sprites.lod is logged, and its frame is left without it.
     *
     * @param spriteId                      Index of the animation's first frame in {@code pSpriteSFrames}. An index
     *                                      that's outside of the table is ignored.
     */
    //----- (0044D513) --------------------------------------------------------
    public void initializeSprite(int spriteId) {
        if (spriteId < 0 || spriteId >= pSpriteSFrames.size())
            return;

        SpriteFrame first = pSpriteSFrames.get(spriteId);
        if (first.flags.has(SPRITE_FRAME_LOADED))
            return;
        first.flags = first.flags.with(SPRITE_FRAME_LOADED);

        visitImages(pSpriteSFrames, spriteId, (frame, index, name) -> {
            if (name == null || name.isEmpty() || "null".equalsIgnoreCase(name)) {
                frame.sprites[index] = null;
                return;
            }
            frame.sprites[index] = AssetsManager.assets.getSprite(name);
            if (frame.sprites[index] == null)
                Logger.mmWarning("Sprite '{}' not loaded!", name);
        });
    }

    /**
     * @param spriteId                      Index of an animation's first frame in {@code pSpriteSFrames}.
     * @return                              Names in sprites.lod of the images that the frames of the animation show.
     *                                      A name can come up more than once. Empty if the index is outside of the
     *                                      table.
     */
    public List<String> imageNames(int spriteId) {
        List<String> result = new ArrayList<>();
        visitImages(pSpriteSFrames, spriteId, (frame, index, name) -> result.add(name));
        return result;
    }

    /**
     * @param pSpriteName                   Name of the sprite to find. Names are case-insensitive.
     * @return                              Index in {@code pSpriteSFrames} for the sprite, or 0 if sprite wasn't
     *                                      found. Conveniently, sprite 0 is a dummy sprite that actually exists.
     */
    //----- (0044D813) --------------------------------------------------------
    public int fastFindSprite(String pSpriteName) {
        int lo = 0;
        int hi = pSpriteEFrames.size();
        while (lo < hi) {
            int mid = (lo + hi) / 2;
            if (Ascii.noCaseLess(pSpriteSFrames.get(pSpriteEFrames.get(mid)).spriteName, pSpriteName)) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }

        if (lo == pSpriteEFrames.size())
            return 0;

        int index = pSpriteEFrames.get(lo);
        return Ascii.noCaseEquals(pSpriteSFrames.get(index).spriteName, pSpriteName) ? index : 0;
    }

    //----- (0044D8D0) --------------------------------------------------------
    public SpriteFrame getFrame(int uSpriteID, Duration uTime) {
        initializeSprite(uSpriteID);
        SpriteFrame first = pSpriteSFrames.get(uSpriteID);
        if (!first.flags.has(SPRITE_FRAME_HAS_MORE) || !first.animationLength.isNonZero())
            return first;

        // uAnimLength / uAnimTime = actual number of frames in sprite
        int v4 = uSpriteID;
        for (Duration t = uTime.mod(first.animationLength);
                t.compareTo(pSpriteSFrames.get(v4).frameLength) >= 0
                        && pSpriteSFrames.get(v4).flags.has(SPRITE_FRAME_HAS_MORE);
                ++v4)
            t = t.minus(pSpriteSFrames.get(v4).frameLength);

        // TODO(pskelton): investigate and fix properly - dragon breath is missing last two frames??
        // quick fix so it doesnt return empty sprite
        while (v4 != uSpriteID && pSpriteSFrames.get(v4).sprites[0] == null)
            --v4;

        return pSpriteSFrames.get(v4);
    }

    //----- (0044D91F) --------------------------------------------------------
    public SpriteFrame getFrameReversed(int uSpriteID, Duration time) {
        initializeSprite(uSpriteID);
        SpriteFrame first = pSpriteSFrames.get(uSpriteID);
        if (!first.flags.has(SPRITE_FRAME_HAS_MORE) || !first.animationLength.isNonZero())
            return first;

        int sprite = uSpriteID;
        for (Duration t = first.animationLength.minus(time.mod(first.animationLength));
                t.compareTo(pSpriteSFrames.get(sprite).frameLength) >= 0
                        && pSpriteSFrames.get(sprite).flags.has(SPRITE_FRAME_HAS_MORE);
                ++sprite)
            t = t.minus(pSpriteSFrames.get(sprite).frameLength);

        return pSpriteSFrames.get(sprite);
    }

    public static SpriteFrame levelDecorationChangeSeason(DecorationData desc, Duration t, int month) {
        int spriteId = Seasons.spriteIdForSeason(desc.uSpriteID, month);
        return pSpriteFrameTable.getFrame(spriteId, t);
    }
}
