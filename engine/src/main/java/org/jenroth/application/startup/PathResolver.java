package org.jenroth.application.startup;

import static org.jenroth.library.environment.EnvironmentPath.PATH_HOME;
import static org.jenroth.library.environment.EnvironmentPath.PATH_WINDOWS_SAVED_GAMES;
import static org.jenroth.library.logger.Logger.MM_INFO;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jenroth.library.environment.Environment;
import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.filesystem.lowercase.LowercaseFileSystem;
import org.jenroth.library.filesystem.nativefs.NativeFileSystem;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

public final class PathResolver {
    public static final String mm6PathOverrideKey = "JENROTH_MM6_PATH";
    public static final String mm7PathOverrideKey = "JENROTH_MM7_PATH";
    public static final String mm8PathOverrideKey = "JENROTH_MM8_PATH";

    // The HWL textures aren't used, so d3dbitmap.hwl and d3dsprite.hwl aren't required.
    private static final List<String> globalValidateList = List.of(
            "anims/magic7.vid",
            "anims/might7.vid",
            "data/bitmaps.lod",
            "data/events.lod",
            "data/games.lod",
            "data/icons.lod",
            "data/sprites.lod",
            "sounds/audio.snd");

    private record PathResolutionConfig(String overrideEnvKey, List<String> registryKeys) {}

    private static final PathResolutionConfig mm6Config = new PathResolutionConfig(mm6PathOverrideKey, List.of(
            "HKEY_LOCAL_MACHINE/SOFTWARE/GOG.com/Games/1207661253/PATH",
            "HKEY_LOCAL_MACHINE/SOFTWARE/GOG.com/GOGMM6/PATH",
            "HKEY_LOCAL_MACHINE/SOFTWARE/New World Computing/Might and Magic® VI/1.0/AppPath",
            "HKEY_LOCAL_MACHINE/SOFTWARE/WOW6432Node/GOG.com/Games/1207661253/PATH",
            "HKEY_LOCAL_MACHINE/SOFTWARE/WOW6432Node/GOG.com/GOGMM6/PATH",
            "HKEY_LOCAL_MACHINE/SOFTWARE/WOW6432Node/New World Computing/Might and Magic® VI/1.0/AppPath"));

    private static final PathResolutionConfig mm7Config = new PathResolutionConfig(mm7PathOverrideKey, List.of(
            "HKEY_LOCAL_MACHINE/SOFTWARE/GOG.com/Games/1207658916/Path",
            "HKEY_LOCAL_MACHINE/SOFTWARE/GOG.com/GOGMM7/PATH",
            "HKEY_LOCAL_MACHINE/SOFTWARE/New World Computing/Might and Magic VII/1.0/AppPath",
            "HKEY_LOCAL_MACHINE/SOFTWARE/WOW6432Node/GOG.com/Games/1207658916/Path",
            "HKEY_LOCAL_MACHINE/SOFTWARE/WOW6432Node/GOG.com/GOGMM7/PATH",
            "HKEY_LOCAL_MACHINE/SOFTWARE/WOW6432Node/New World Computing/Might and Magic VII/1.0/AppPath"));

    private static final PathResolutionConfig mm8Config = new PathResolutionConfig(mm8PathOverrideKey, List.of(
            "HKEY_LOCAL_MACHINE/SOFTWARE/GOG.com/GOGMM8/PATH",
            "HKEY_LOCAL_MACHINE/SOFTWARE/New World Computing/Might and Magic Day of the Destroyer/1.0/AppPath",
            "HKEY_LOCAL_MACHINE/SOFTWARE/WOW6432Node/GOG.com/GOGMM8/PATH",
            "HKEY_LOCAL_MACHINE/SOFTWARE/WOW6432Node/New World Computing/Might and Magic Day of the Destroyer/1.0/"
                    + "AppPath"));

    private PathResolver() {}

    public static List<OePath> resolveMm6Paths(Environment environment) {
        return resolvePaths(environment, mm6Config);
    }

    public static List<OePath> resolveMm7Paths(Environment environment) {
        return resolvePaths(environment, mm7Config);
    }

    public static List<OePath> resolveMm8Paths(Environment environment) {
        return resolvePaths(environment, mm8Config);
    }

    /**
     * @param dataPath                      Game data folder. File names in it are matched case-insensitively.
     * @return                              First required MM7 file that's missing, or empty if the folder has all of
     *                                      them.
     */
    public static Optional<String> validateMm7Path(OePath dataPath) {
        FileSystem lowerFs = new LowercaseFileSystem(new NativeFileSystem(dataPath));
        return globalValidateList.stream().filter(entry -> !lowerFs.exists(entry)).findFirst();
    }

    public static OePath resolveMm7UserPath(Environment environment) {
        if (OePath.IS_WINDOWS) {
            String savedGames = environment.path(PATH_WINDOWS_SAVED_GAMES);
            if (savedGames.isEmpty())
                return Fs.cwd(); // Shouldn't really happen.
            return OePath.of(savedGames).resolve("Jenroth");
        }

        return OePath.of(environment.path(PATH_HOME)).resolve(".jenroth");
    }

    private static List<OePath> resolvePaths(Environment environment, PathResolutionConfig config) {
        // If we have a path override then it'll be the only path we'll check.
        String envPath = environment.getenv(config.overrideEnvKey);
        if (!envPath.isEmpty()) {
            MM_INFO("Path override provided, '{}={}'.", config.overrideEnvKey, envPath);
            return List.of(OePath.of(envPath));
        }

        List<OePath> result = new ArrayList<>();

        // Otherwise we check PWD first,...
        result.add(Fs.cwd());

        // Then we check paths from registry on Windows,...
        for (String registryKey : config.registryKeys) {
            String registryPath = environment.queryRegistry(registryKey);
            if (!registryPath.isEmpty())
                result.add(OePath.of(registryPath));
        }

        // ...or Library/Application Support in home on macOS.
        if (System.getProperty("os.name").startsWith("Mac")) {
            String home = environment.path(PATH_HOME);
            if (!home.isEmpty())
                result.add(OePath.of(home).resolve("Library/Application Support/Jenroth"));
        }

        return result;
    }
}
