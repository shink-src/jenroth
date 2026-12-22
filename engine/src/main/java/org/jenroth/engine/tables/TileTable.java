package org.jenroth.engine.tables;

import static org.jenroth.engine.data.TileVariant.TILE_VARIANT_BASE1;
import static org.jenroth.engine.data.TileVariant.TILE_VARIANT_BASE2;
import static org.jenroth.engine.data.TileVariant.TILE_VARIANT_BASE3;
import static org.jenroth.engine.data.TileVariant.TILE_VARIANT_BASE4;
import static org.jenroth.engine.data.TileVariant.TILE_VARIANT_ROAD_N_S_E_W;
import static org.jenroth.engine.random.EngineRandom.vrng;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jenroth.engine.data.TileData;
import org.jenroth.engine.data.TileEnumFunctions;
import org.jenroth.engine.data.TileVariant;
import org.jenroth.engine.data.Tileset;

public final class TileTable {
    public static TileTable pTileTable = null;

    private record TilesetVariant(Tileset tileset, TileVariant variant) {
    }

    private final List<TileData> _tiles = new ArrayList<>(); // Tile by id.
    private final Map<TilesetVariant, Integer> _idByTilesetVariant = new HashMap<>();

    /**
     * @param tileset                       Tileset to use.
     * @param nonRandom                     Whether to get the base tile id, or a random base or special tile. Looks like
     *                                      this might have been used in the map editor.
     * @return                              Tile id for the requested tileset.
     * @offset 0x00487ED6
     */
    public int tileIdForTileset(Tileset tileset, boolean nonRandom) {
        if (nonRandom || TileEnumFunctions.isRoad(tileset))
            return tileId(tileset, TileEnumFunctions.isRoad(tileset) ? TILE_VARIANT_ROAD_N_S_E_W : TILE_VARIANT_BASE1);

        int v5 = vrng.random(50);
        if (v5 < 20) {
            return tileId(tileset, TILE_VARIANT_BASE1);
        } else if (v5 < 30) {
            return tileId(tileset, TILE_VARIANT_BASE2);
        } else if (v5 < 40) {
            return tileId(tileset, TILE_VARIANT_BASE3);
        } else if (v5 < 48) {
            return tileId(tileset, TILE_VARIANT_BASE4);
        } else {
            return tileId(tileset, vrng.randomSample(TileEnumFunctions.allSpecialTileVariants()));
        }
    }

    /**
     * @param tileset                       Tileset to use.
     * @param variant                       Tile variant.
     * @return                              Tile id for the given tileset and variant, or `0` if the tile wasn't found.
     *                                      Note that tile with id '0' belongs to `TILESET_INVALID`.
     * @offset 0x00487F84
     */
    public int tileId(Tileset tileset, TileVariant variant) {
        return _idByTilesetVariant.getOrDefault(new TilesetVariant(tileset, variant), 0);
    }

    public TileData tile(int id) {
        return _tiles.get(id);
    }

    /**
     * @param tiles                         Tiles, indexed by tile id. Of the tiles that share a tileset and a
     *                                      variant, the first one is what {@link #tileId} returns.
     */
    public void setTiles(List<TileData> tiles) {
        _tiles.clear();
        _idByTilesetVariant.clear();

        for (TileData tileData : tiles) {
            boolean isValid = tileData.tileset != Tileset.TILESET_INVALID
                    && tileData.variant != TileVariant.TILE_VARIANT_INVALID && !tileData.textureName.isEmpty();
            if (isValid)
                _idByTilesetVariant.putIfAbsent(new TilesetVariant(tileData.tileset, tileData.variant),
                        _tiles.size()); // MM7 data contains duplicates.
            _tiles.add(tileData);
        }
    }

    public void addTile(TileData tileData) {
        TilesetVariant key = new TilesetVariant(tileData.tileset, tileData.variant);
        assert !_idByTilesetVariant.containsKey(key);

        _idByTilesetVariant.put(key, _tiles.size());
        _tiles.add(tileData);
    }
}
