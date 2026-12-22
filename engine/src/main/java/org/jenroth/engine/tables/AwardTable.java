package org.jenroth.engine.tables;

import static org.jenroth.utility.string.Transformations.unquote;

import org.jenroth.engine.data.AwardData;
import org.jenroth.engine.data.AwardId;
import org.jenroth.library.serialization.CommonSerialization;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.memory.Blob;

public final class AwardTable {
    public static final IndexedArray<AwardId, AwardData> pAwards =
            IndexedArray.filled(Segment.of(AwardId.AWARD_FIRST, AwardId.AWARD_LAST, AwardId::new), AwardData::new);

    /**
     * @offset 0x4763E0
     */
    public static void initializeAwards(Blob awards) {
        // awards.txt table structure: index | text (localized) | priority.
        for (String line : TableText.dataLines(awards, 1)) {
            String[] chunks = TableText.cells(line, 3);
            if (chunks[2].isEmpty())
                continue; // Truncated lines with just the index exist in the file.

            AwardId awardId = new AwardId(CommonSerialization.INT.deserialize(chunks[0]));
            pAwards.get(awardId).pText = unquote(chunks[1]);
            pAwards.get(awardId).uPriority = CommonSerialization.INT.deserialize(chunks[2]);
        }
    }

    private AwardTable() {
    }
}
