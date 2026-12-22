package org.jenroth.engine;

import java.util.Map;

import org.jenroth.utility.memory.Blob;

public final class LocalizationFixture {
    private LocalizationFixture() {}

    public static Localization load(Map<LstrId, String> strings) {
        // Lets tests in other packages load strings, Localization.initialize() is package-private.
        StringBuilder global = new StringBuilder("header\r\nheader\r\n");
        strings.forEach((id, string) -> global.append(id.value()).append('\t').append(string).append("\r\n"));
        Map<String, String> files = Map.of(
                "global.txt", global.toString(),
                "class.txt", "header\r\nKnight\tFights.\tKnight\r\n",
                "stats.txt", "header\r\n" + "Name\tText\r\n".repeat(8),
                "skilldes.txt", "header\r\n");

        Localization localization = new Localization();
        localization.initialize(filename -> Blob.fromString(files.get(filename)));
        return localization;
    }
}
