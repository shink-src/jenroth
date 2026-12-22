package org.jenroth.engine.data;

import static org.jenroth.engine.data.DecorationDataFlag.DECORATION_DATA_DONT_DRAW;
import static org.jenroth.engine.data.DecorationDataFlag.DECORATION_DATA_MOVE_THROUGH;
import static org.jenroth.engine.data.DecorationDataFlag.DECORATION_DATA_SOUND_ON_DAWN;
import static org.jenroth.engine.data.DecorationDataFlag.DECORATION_DATA_SOUND_ON_DUSK;

import org.jenroth.library.color.Color;
import org.jenroth.utility.Flags;

public final class DecorationData {
    public String internalName = ""; // Internal name of the decoration (e.g. "dec03").
    public String hint = ""; // Hint for the decoration (e.g. "campfire", "cauldron"). This text is shown in the status
                             // bar when clicking on the decoration if it's not scripted.
    public short uType = 0;
    public int uDecorationHeight = 0;
    public short uRadius = 0;
    public short uLightRadius = 0;
    public int uSpriteID = 0;
    public Flags<DecorationDataFlag> uFlags = Flags.none();
    public SoundId uSoundID = SoundId.SOUND_Invalid;
    public Color uColoredLight = new Color();

    public boolean canMoveThrough() {
        return uFlags.hasAny(Flags.of(DECORATION_DATA_MOVE_THROUGH, DECORATION_DATA_DONT_DRAW));
    }

    public boolean dontDraw() {
        return uFlags.has(DECORATION_DATA_DONT_DRAW);
    }

    public boolean soundOnDawn() {
        return uFlags.has(DECORATION_DATA_SOUND_ON_DAWN);
    }

    public boolean soundOnDusk() {
        return uFlags.has(DECORATION_DATA_SOUND_ON_DUSK);
    }
}
