package org.jenroth.engine.tables;

import static org.jenroth.utility.string.Transformations.unquote;

import org.jenroth.engine.QuestBit;
import org.jenroth.library.serialization.CommonSerialization;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.memory.Blob;

public final class QuestTable {
    public static final IndexedArray<QuestBit, String> pQuestTable =
            IndexedArray.filled(Segment.of(QuestBit.QBIT_FIRST, QuestBit.QBIT_LAST, QuestBit::new), () -> "");

    /**
     * @offset 0x4768A9
     */
    public static void initializeQuests(Blob quests) {
        // quests.txt table structure: quest bit | text (localized) | dev notes (not used) |
        //                             quest giver name (not localized, not used).
        pQuestTable.fill("");

        for (String line : TableText.dataLines(quests, 1)) {
            String[] tokens = TableText.cells(line, 2);
            QuestBit qbit = new QuestBit(CommonSerialization.INT.deserialize(tokens[0]));
            // Rows without a quest have "0" for text.
            pQuestTable.set(qbit, tokens[1].equals("0") ? "" : unquote(tokens[1]));
        }
    }

    private QuestTable() {
    }
}
