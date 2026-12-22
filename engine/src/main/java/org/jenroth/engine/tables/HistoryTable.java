package org.jenroth.engine.tables;

import static org.jenroth.utility.string.Transformations.unquote;

import java.util.Arrays;

import org.jenroth.engine.data.HistoryData;
import org.jenroth.library.serialization.CommonSerialization;
import org.jenroth.utility.memory.Blob;

public final class HistoryTable {
    public static HistoryTable pHistoryTable = null;

    public final HistoryData[] historyLines = new HistoryData[29];

    public HistoryTable() {
        Arrays.setAll(historyLines, i -> new HistoryData());
    }

    //----- (00453E6D) --------------------------------------------------------
    public void Initialize(Blob history) {
        // history.txt table structure: index | text (localized) | notes (localized, not used) | page title (localized).
        historyLines[0].pText = "";
        historyLines[0].pPageTitle = "";

        for (String line : TableText.dataLines(history, 1)) {
            String[] tokens = TableText.cells(line, 4);
            int i = CommonSerialization.INT.deserialize(tokens[0]);
            historyLines[i].pText = unquote(tokens[1]);
            historyLines[i].pPageTitle = unquote(tokens[3]);
        }
    }
}
