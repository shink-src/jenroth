package org.jenroth.engine.data;

import static org.jenroth.engine.data.ObjectDescFlag.OBJECT_DESC_NO_SPRITE;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.objects.SpriteId;
import org.jenroth.library.color.Color;
import org.jenroth.utility.Flags;

/**
 * A kind of {@code SpriteObject}, a row of {@code dobjlist.bin}. Covers items lying on the ground, arrows and monster
 * bolts, spell projectiles, impacts and explosions, and traps. Items are the only pickable rows.
 *
 * <p>{@code SpriteObject.uObjectDescID} indexes these rows, and {@code ObjectTable.ObjectIDByItemID} finds a row by its
 * {@code SpriteId}.
 */
public final class ObjectData {
    public SpriteId uObjectID = SpriteId.SPRITE_NULL;
    public short uRadius = 0;
    public short uHeight = 0;
    public Flags<ObjectDescFlag> uFlags = Flags.none();
    public int uSpriteID = 0;
    public Duration uLifetime = new Duration();
    public Color uParticleTrailColor = new Color();
    public short uSpeed = 0;

    public boolean noSprite() {
        return uFlags.has(OBJECT_DESC_NO_SPRITE);
    }
}
