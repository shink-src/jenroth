package org.jenroth.engine.resources;

import static org.jenroth.engine.resources.EngineFileSystem.dfs;

import org.jenroth.library.lod.LodReader;

public final class LOD {
    /** LOD reader for data/games.lod. */
    public static LodReader pGames_LOD = null;

    public static boolean Initialize_GamesLOD_NewLOD() {
        pGames_LOD = new LodReader(dfs.read("data/games.lod"));
        return true;
    }

    private LOD() {
    }
}
