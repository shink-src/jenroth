package org.jenroth.engine.tables;

import static org.jenroth.engine.data.AutonoteType.AUTONOTE_MISC;
import static org.jenroth.engine.data.AutonoteType.AUTONOTE_OBELISK;
import static org.jenroth.engine.data.AutonoteType.AUTONOTE_POTION_RECIPE;
import static org.jenroth.engine.data.AutonoteType.AUTONOTE_SEER;
import static org.jenroth.engine.data.AutonoteType.AUTONOTE_STAT_HINT;
import static org.jenroth.engine.data.AutonoteType.AUTONOTE_TEACHER;
import static org.jenroth.utility.string.Transformations.unquote;

import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

import org.jenroth.engine.data.AutonoteData;
import org.jenroth.engine.data.AutonoteType;
import org.jenroth.library.serialization.CommonSerialization;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Ascii;

public final class AutonoteTable {
    // Expanded from 196 to 300 to accommodate empty entries in autonote.txt.
    public static final AutonoteData[] pAutonoteTxt = new AutonoteData[300];

    static {
        Arrays.setAll(pAutonoteTxt, i -> new AutonoteData());
    }

    private static final Map<String, AutonoteType> autonoteTypeMap = new TreeMap<>(Ascii.NO_CASE_LESS);

    static {
        autonoteTypeMap.put("potion", AUTONOTE_POTION_RECIPE);
        autonoteTypeMap.put("stat", AUTONOTE_STAT_HINT);
        autonoteTypeMap.put("seer", AUTONOTE_SEER);
        autonoteTypeMap.put("obelisk", AUTONOTE_OBELISK);
        autonoteTypeMap.put("teacher", AUTONOTE_TEACHER);
        autonoteTypeMap.put("misc", AUTONOTE_MISC);
    }

    /**
     * @offset 0x476750
     */
    public static void initializeAutonotes(Blob autonotes) {
        // autonote.txt table structure: index | text (localized) | type (not localized).
        for (String line : TableText.dataLines(autonotes, 1)) {
            String[] tokens = TableText.cells(line, 3); // Truncated lines with just the index exist, tail defaults to "".
            int i = CommonSerialization.INT.deserialize(tokens[0]);
            // TODO(captainurist): We have "0" in autonote texts, and it gets shown. Find out what it was supposed to be.
            pAutonoteTxt[i].pText = tokens[1].equals("0") ? "" : unquote(tokens[1]);
            pAutonoteTxt[i].eType = autonoteTypeMap.getOrDefault(tokens[2], AUTONOTE_MISC);
        }
    }

    private AutonoteTable() {
    }
}
