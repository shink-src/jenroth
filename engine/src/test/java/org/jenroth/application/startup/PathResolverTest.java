package org.jenroth.application.startup;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.jenroth.library.environment.Environment;
import org.jenroth.library.environment.EnvironmentPath;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

class PathResolverTest {
    private static final class MapEnvironment implements Environment {
        final Map<String, String> registry = new HashMap<>();
        final Map<String, String> variables = new HashMap<>();

        @Override
        public String queryRegistry(String path) {
            return registry.getOrDefault(path, "");
        }

        @Override
        public String path(EnvironmentPath path) {
            return "";
        }

        @Override
        public String getenv(String key) {
            return variables.getOrDefault(key, "");
        }

        @Override
        public void setenv(String key, String value) {
            variables.put(key, value);
        }
    }

    @Test
    void overrideReplacesAllOtherPaths() {
        MapEnvironment environment = new MapEnvironment();
        environment.registry.put("HKEY_LOCAL_MACHINE/SOFTWARE/GOG.com/GOGMM7/PATH", "gog");
        environment.variables.put(PathResolver.mm7PathOverrideKey, "override");

        assertEquals(List.of(OePath.of("override")), PathResolver.resolveMm7Paths(environment));
    }

    @Test
    void registryPathsFollowTheWorkingDirectory() {
        MapEnvironment environment = new MapEnvironment();
        environment.registry.put("HKEY_LOCAL_MACHINE/SOFTWARE/GOG.com/GOGMM7/PATH", "gog");
        environment.registry.put("HKEY_LOCAL_MACHINE/SOFTWARE/GOG.com/GOGMM8/PATH", "mm8");

        assertEquals(List.of(Fs.cwd(), OePath.of("gog")), PathResolver.resolveMm7Paths(environment));
    }

    @Test
    void validationIgnoresCaseAndReportsTheFirstMissingFile(@TempDir Path dir) throws IOException {
        for (String file : List.of("ANIMS/Magic7.vid", "ANIMS/might7.vid", "Data/BITMAPS.LOD", "Data/events.lod",
                "Data/Games.lod", "Data/icons.lod", "Data/sprites.lod", "Sounds/Audio.snd")) {
            Path path = dir.resolve(file);
            Files.createDirectories(path.getParent());
            Files.writeString(path, "");
        }
        OePath dataPath = OePath.of(dir.toString());

        assertEquals(Optional.empty(), PathResolver.validateMm7Path(dataPath));

        Files.delete(dir.resolve("Data/Games.lod"));
        assertEquals(Optional.of("data/games.lod"), PathResolver.validateMm7Path(dataPath));
    }
}
