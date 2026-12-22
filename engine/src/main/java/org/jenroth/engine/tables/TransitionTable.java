package org.jenroth.engine.tables;

import static org.jenroth.utility.string.Transformations.unquote;

import java.util.Arrays;

import org.jenroth.library.serialization.CommonSerialization;
import org.jenroth.utility.memory.Blob;

public final class TransitionTable {
    public static final String[] pTransitionStrings = new String[465];

    static {
        Arrays.fill(pTransitionStrings, "");
    }

    /**
     * @offset 0x476682
     */
    public static void initializeTransitions(Blob transitions) {
        // trans.txt table structure: index | description (localized) | name (not localized, not used).
        Arrays.fill(pTransitionStrings, "");

        for (String line : TableText.dataLines(transitions, 1)) {
            String[] tokens = TableText.cells(line, 2); // Some rows have no description, so it defaults to "".
            int i = CommonSerialization.INT.deserialize(tokens[0]);
            pTransitionStrings[i] = unquote(tokens[1]);
        }
    }

    private TransitionTable() {
    }
}
