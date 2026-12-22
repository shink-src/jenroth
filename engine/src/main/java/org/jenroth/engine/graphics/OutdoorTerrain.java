package org.jenroth.engine.graphics;

import org.jenroth.engine.data.Direction;
import org.jenroth.engine.data.TileData;
import org.jenroth.engine.data.TileFlag;
import org.jenroth.engine.data.TileVariant;
import org.jenroth.engine.data.Tileset;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.geometry.Vec3i;
import org.jenroth.library.image.GrayscaleImage;
import org.jenroth.utility.Flags;

import java.util.Arrays;

import static org.jenroth.engine.Seasons.tilesetForSeason;
import static org.jenroth.engine.data.TileEnumFunctions.allDirections;
import static org.jenroth.engine.data.TileEnumFunctions.isRoad;
import static org.jenroth.engine.data.TileEnumFunctions.offsetForDirection;
import static org.jenroth.engine.data.TileEnumFunctions.tileVariantForTransitionDirections;
import static org.jenroth.engine.tables.TileTable.pTileTable;

/**
 * Terrain for outdoor location.
 *
 * <p>Contains geometry and tile data, and provides some convenience methods for accessing it.
 *
 * <p>All methods do bounds checking, so this class effectively presents a view into a location that's infinite in size.
 * Methods ending with {@code -Unsafe} don't do bounds checking.
 */
public class OutdoorTerrain {
    private static final Recti TILE_GEOMETRY = new Recti(0, 0, 127, 127);

    private final Tileset[] _tilesets = new Tileset[4]; // Tileset ids used in this location, [3] is road tileset.
    private final GrayscaleImage _heightMap; // Height map, to get actual height multiply by 32.
    // Tile id map, indices into the global tile table. Indexed as [y][x].
    private final short[][] _tileMap = new short[127][127];
    private final short[][] _originalTileMap = new short[127][127]; // Same as above, but w/o seasonal changes.
    // Terrain normal map, two normals per tile for two triangles. Indexed as [y][x].
    private final Vec3f[][][] _normalMap = new Vec3f[127][127][2];

    public OutdoorTerrain() {
        // Map is 127x127 squares.
        Arrays.fill(_tilesets, Tileset.TILESET_INVALID);
        _heightMap = GrayscaleImage.solid(0, 128, 128);
        for (Vec3f[][] row : _normalMap)
            for (Vec3f[] normals : row)
                Arrays.fill(normals, new Vec3f(0, 0, 1));
    }

    /**
     * A note on grid coordinates. In grid coordinates Y-axis points south (down on the minimap), X-axis points east
     * (right on the minimap), {@code (0, 0)} is NW (top-left) corner of the map.
     *
     * @param gridPos                       Grid coordinates.
     * @return                              World coordinates of the grid cell's NW (top-left on the minimap) corner.
     * @offset 0x0047F469, 0x0047F476
     */
    public static Vec2i gridToWorld(Vec2i gridPos) {
        return new Vec2i((gridPos.x() - 64) << 9, (64 - gridPos.y()) << 9);
    }

    /**
     * A note on world coordinates. Y-axis points north (up on the minimap), X-axis points east (right on the minimap),
     * {@code (0, 0)} is in the center of the map.
     *
     * @param worldPos                      Position in world coordinates.
     * @return                              Grid cell coordinates that {@code worldPos} is in.
     * @offset 0x0047F44B, 0x0047F458
     */
    public static Vec2i worldToGrid(Vec3f worldPos) {
        int worldX = (int) Math.floor(worldPos.x()); // Truncate towards negative infinity.
        int worldY = (int) Math.floor(worldPos.y());

        // sar is in original exe, resulting -880 / 512 = -1 and -880 sar 9 = -2.
        int gridX = (worldX >> 9) + 64;
        int gridY = 63 - (worldY >> 9);
        return new Vec2i(gridX, gridY);
    }

    public void createDebugTerrain() {
        short tileId = (short) pTileTable.tileId(Tileset.TILESET_GRASS, TileVariant.TILE_VARIANT_BASE1);

        _heightMap.fill(0);
        for (short[] row : _tileMap)
            Arrays.fill(row, tileId);
        for (Vec3f[][] row : _normalMap)
            for (Vec3f[] normals : row)
                Arrays.fill(normals, new Vec3f(0, 0, 1));

        _tilesets[0] = Tileset.TILESET_GRASS;
        _tilesets[1] = Tileset.TILESET_WATER;
        _tilesets[2] = Tileset.TILESET_BADLANDS;
        _tilesets[3] = Tileset.TILESET_COBBLE_ROAD;
    }

    public void changeSeason(int month) {
        assert month >= 0 && month <= 11;
        for (int y = 0; y < 127; y++) {
            for (int x = 0; x < 127; x++) {
                TileData tileData = pTileTable.tile(_originalTileMap[y][x]);
                Tileset tileset = tilesetForSeason(tileData.tileset, month);
                TileVariant variant =
                        tileset == Tileset.TILESET_DIRT ? TileVariant.TILE_VARIANT_BASE1 : tileData.variant;
                _tileMap[y][x] = (short) pTileTable.tileId(tileset, variant);
            }
        }

        // The call below is needed b/c in winter some snow->dirt->grass transitions turn into just snow.
        recalculateTransitions(_tileMap);
    }

    /**
     * @param gridPos                       Grid coordinates.
     * @return                              Terrain height at {@code gridPos}.
     * @offset 0x00488F2E, 0x0047EE16
     */
    public float heightByGrid(Vec2i gridPos) {
        if (!_heightMap.geometry().contains(gridPos))
            return 0;

        return 32 * _heightMap.get(gridPos);
    }

    /**
     * @param pos                           World coordinates, only xy component is used by this function.
     * @return                              Terrain height at given position.
     * @offset 0x0048257A
     */
    public float heightByPos(Vec3f pos) {
        // TODO(captainurist): this function had some code that would push the party -60 units down when on a water tile
        //                     AND not water-walking, but this isn't enabled in the game. I tried it, and it actually
        //                     looks good, as if the party is actually a bit submerged and swimming. The only problem
        //                     is that party would be jerked up upon coming ashore, and this just looks ugly. Find a
        //                     way to reimplement this properly.
        Vec2i gridPos = worldToGrid(pos);
        TileGeometry tile = tileGeometryByGrid(gridPos);
        if (tile.z00 != tile.z10 || tile.z10 != tile.z11 || tile.z11 != tile.z01) {
            // On a slope.
            int originz;
            int lz;
            int rz;
            float rpos;
            float lpos;
            if (Math.abs(tile.v0.y() - pos.y()) >= Math.abs(pos.x() - tile.v0.x())) {
                originz = tile.z01;
                lz = tile.z11;
                rz = tile.z00;
                lpos = pos.x() - tile.v0.x();
                rpos = pos.y() - tile.v1.y();
            } else {
                originz = tile.z10;
                lz = tile.z00;
                rz = tile.z11;
                lpos = tile.v1.x() - pos.x();
                rpos = tile.v0.y() - pos.y();
            }

            assert lpos >= 0 && lpos < 512;
            assert rpos >= 0 && rpos < 512;

            return originz + rpos * (rz - originz) / 512 + lpos * (lz - originz) / 512;
        } else {
            // On flat terrain.
            return tile.z00;
        }
    }

    public Vec3i vertexByGridUnsafe(Vec2i gridPos) {
        Vec2i tmp = gridToWorld(gridPos);
        return new Vec3i(tmp.x(), tmp.y(), 32 * _heightMap.get(gridPos));
    }

    /**
     * @param gridPos                       Grid coordinates.
     * @return                              Tile id at {@code gridPos} that can then be used to get tile data from
     *                                      {@code TileTable}.
     */
    public int tileIdByGrid(Vec2i gridPos) {
        if (!TILE_GEOMETRY.contains(gridPos))
            return 0;

        return _tileMap[gridPos.y()][gridPos.x()];
    }

    /**
     * @param gridPos                       Grid coordinates.
     * @return                              Tile data from the global tile table for the tile at {@code gridPos}.
     * @offset 0x47ED08
     */
    public TileData tileDataByGrid(Vec2i gridPos) {
        return pTileTable.tile(tileIdByGrid(gridPos));
    }

    /**
     * @param gridPos                       Grid coordinates.
     * @return                              Tile set for the tile at {@code gridPos}, or {@code TILESET_INVALID} if the
     *                                      tile is invalid.
     */
    public Tileset tilesetByGrid(Vec2i gridPos) {
        if (!TILE_GEOMETRY.contains(gridPos))
            return Tileset.TILESET_INVALID;

        return pTileTable.tile(_tileMap[gridPos.y()][gridPos.x()]).tileset;
    }

    public Tileset tilesetByPos(Vec3f pos) {
        return tilesetByGrid(worldToGrid(pos));
    }

    /**
     * @param gridPos                       Grid coordinates.
     * @return                              Whether the tile at {@code gridPos} is a water tile. Note that shore tiles
     *                                      are different from water tiles.
     */
    public boolean isWaterByGrid(Vec2i gridPos) {
        return pTileTable.tile(tileIdByGrid(gridPos)).flags.has(TileFlag.TILE_WATER);
    }

    public boolean isWaterByPos(Vec3f pos) {
        return isWaterByGrid(worldToGrid(pos));
    }

    public boolean isWaterOrShoreByGrid(Vec2i gridPos) {
        Flags<TileFlag> flags = pTileTable.tile(tileIdByGrid(gridPos)).flags;
        return flags.has(TileFlag.TILE_WATER) || flags.has(TileFlag.TILE_SHORE);
    }

    /**
     * @param pos                           World coordinates, only xy component is used by this function.
     * @return                              Terrain normal at given position. Terrain normals always point up
     *                                      ({@code z > 0}).
     * @offset 0x0046DCC8
     */
    public Vec3f normalByPos(Vec3f pos) {
        Vec2i gridPos = worldToGrid(pos);
        if (!TILE_GEOMETRY.contains(gridPos))
            return new Vec3f(0, 0, 1);

        Vec2i o = gridToWorld(gridPos);
        int dx = (int) (pos.x() - o.x());
        int dy = (int) (o.y() - pos.y());

        assert dx >= 0;
        assert dy >= 0;

        if (dy >= dx) {
            return _normalMap[gridPos.y()][gridPos.x()][1];
        } else {
            return _normalMap[gridPos.y()][gridPos.x()][0];
        }
    }

    public Vec3f[] normalsByGridUnsafe(Vec2i gridPos) {
        return _normalMap[gridPos.y()][gridPos.x()];
    }

    /**
     * @param pos                           World coordinates, only xy component is used by this function.
     * @return                              Whether terrain slope at given position is too high to be climbed or stood
     *                                      on.
     * @offset 0x004823F4
     */
    public boolean isSlopeTooHighByPos(Vec3f pos) {
        Vec2i gridPos = worldToGrid(pos);

        TileGeometry tile = tileGeometryByGrid(gridPos);

        int dx = (int) (pos.x() - tile.v0.x());
        int dy = (int) (tile.v0.y() - pos.y());

        assert dx >= 0;
        assert dy >= 0;

        int z1, z2, z3;
        if (dy >= dx) {
            //  lower-left triangle
            //  z3 | \
            //     |   \
            //     |     \
            //     |______ \
            //  z1           z2
            z1 = tile.z01;
            z2 = tile.z11;
            z3 = tile.z00;
        } else {
            // upper-right triangle
            //  z2_______ z1
            //    \     |
            //      \   |
            //        \ |
            //          z3
            z1 = tile.z10;
            z2 = tile.z00;
            z3 = tile.z11;
        }

        int yMin = Math.min(z1, Math.min(z2, z3));
        int yMax = Math.max(z1, Math.max(z2, z3));
        return yMax - yMin > 512;
    }

    /** The live tileset array, for filling the terrain on map load. */
    public Tileset[] tilesets() {
        return _tilesets;
    }

    /** The live height map, for filling the terrain on map load. */
    public GrayscaleImage heightMap() {
        return _heightMap;
    }

    /** The live tile map, indexed as {@code [y][x]}, for filling the terrain on map load. */
    public short[][] tileMap() {
        return _tileMap;
    }

    /** The live tile map without seasonal changes, indexed as {@code [y][x]}, for filling the terrain on map load. */
    public short[][] originalTileMap() {
        return _originalTileMap;
    }

    public void recalculateNormals() {
        for (int y = 0; y < 127; y++) {
            for (int x = 0; x < 127; x++) {
                TileGeometry tile = tileGeometryByGrid(new Vec2i(x, y));

                Vec3f a2 = new Vec3f(tile.v1.x(), tile.v1.y(), tile.z11)
                        .minus(new Vec3f(tile.v0.x(), tile.v1.y(), tile.z01));
                Vec3f a1 = new Vec3f(tile.v0.x(), tile.v0.y(), tile.z00)
                        .minus(new Vec3f(tile.v0.x(), tile.v1.y(), tile.z01));
                Vec3f b2 = new Vec3f(tile.v0.x(), tile.v0.y(), tile.z00)
                        .minus(new Vec3f(tile.v1.x(), tile.v0.y(), tile.z10));
                Vec3f b1 = new Vec3f(tile.v1.x(), tile.v1.y(), tile.z11)
                        .minus(new Vec3f(tile.v1.x(), tile.v0.y(), tile.z10));

                Vec3f an = a2.cross(a1).normalized();
                Vec3f bn = b2.cross(b1).normalized();

                assert an.z() > 0;
                assert bn.z() > 0;

                _normalMap[y][x][0] = bn;
                _normalMap[y][x][1] = an;
            }
        }
    }

    public void recalculateTransitions(short[][] tileMap) {
        for (int y = 0; y < 127; y++) {
            for (int x = 0; x < 127; x++) {
                TileData tileData = pTileTable.tile(tileMap[y][x]);
                if (isRoad(tileData.tileset) || tileData.tileset == Tileset.TILESET_DIRT)
                    continue; // No transitions for roads & dirt.

                Vec2i pos = new Vec2i(x, y);
                Flags<Direction> transitions = Flags.none();
                for (Direction dir : allDirections())
                    if (snappedTilesetByGrid(tileMap, pos.plus(offsetForDirection(dir))) != tileData.tileset)
                        transitions = transitions.with(dir);

                int tileId = pTileTable.tileId(tileData.tileset, tileVariantForTransitionDirections(transitions));
                if (tileId != 0)
                    tileMap[y][x] = (short) tileId;
            }
        }
    }

    private static Tileset snappedTilesetByGrid(short[][] tileMap, Vec2i pos) {
        return pTileTable.tile(tileMap[Math.clamp(pos.y(), 0, 126)][Math.clamp(pos.x(), 0, 126)]).tileset;
    }

    private record TileGeometry(Vec2i v0, Vec2i v1, int z00, int z01, int z10, int z11) {} // v1.y < v0.y, always.

    private TileGeometry tileGeometryByGrid(Vec2i gridPos) {
        return new TileGeometry(
                gridToWorld(gridPos),
                gridToWorld(gridPos.plus(new Vec2i(1, 1))),
                (int) heightByGrid(gridPos),
                (int) heightByGrid(gridPos.plus(new Vec2i(0, 1))),
                (int) heightByGrid(gridPos.plus(new Vec2i(1, 0))),
                (int) heightByGrid(gridPos.plus(new Vec2i(1, 1))));
    }
}
