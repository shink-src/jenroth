package org.jenroth.engine.tables;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Split;

/**
 * Reading of the tab-separated text tables of events.lod.
 */
public final class TableText {
    /**
     * @param text                          Contents of a text file of the game.
     * @return                              The text with one char per byte, so that localized strings keep the bytes
     *                                      of their original encoding.
     */
    public static String decode(Blob text) {
        return new String(text.toByteArray(), StandardCharsets.ISO_8859_1);
    }

    /**
     * @param table                         Contents of a table.
     * @return                              Lines of the table, header and empty lines included.
     */
    static Stream<String> lines(Blob table) {
        return Split.by(decode(table), "\r\n").stream();
    }

    /**
     * @param table                         Contents of a table.
     * @param headerLines                   Number of lines to drop from the beginning.
     * @return                              Non-empty lines that follow the header.
     */
    public static List<String> dataLines(Blob table, int headerLines) {
        return lines(table).skip(headerLines).filter(line -> !line.isEmpty()).toList();
    }

    /**
     * @param line                          Line of a table.
     * @param count                         Number of cells to return.
     * @return                              Exactly `count` tab-separated cells of the line, cells that the line doesn't
     *                                      have are empty.
     */
    public static String[] cells(String line, int count) {
        List<String> chunks = Split.by(line, '\t');
        String[] result = new String[count];
        Arrays.fill(result, "");
        for (int i = 0; i < Math.min(count, chunks.size()); i++)
            result[i] = chunks.get(i);
        return result;
    }

    private TableText() {
    }
}
