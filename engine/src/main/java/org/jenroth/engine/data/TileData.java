package org.jenroth.engine.data;

import org.jenroth.utility.Flags;

public final class TileData {
    public String textureName = "";
    public Tileset tileset = Tileset.TILESET_INVALID;
    public TileVariant variant = TileVariant.TILE_VARIANT_BASE1;
    public Flags<TileFlag> flags = Flags.none();
}
