package org.jenroth.engine.tables;

import static org.jenroth.engine.objects.MonsterType.MONSTER_TYPE_INVALID;
import static org.jenroth.engine.objects.MonsterType.MONSTER_TYPE_LAST;

import java.util.List;

import org.jenroth.engine.objects.MonsterHostility;
import org.jenroth.engine.objects.MonsterType;
import org.jenroth.library.serialization.CommonSerialization;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Split;

/**
 * Table of hostility levels between monster types. Indexed by two `MonsterType` values, returns the
 * `MonsterHostility` (aggro range) between them. `MONSTER_TYPE_INVALID` (index 0) is the party's row/column.
 */
public final class HostilityTable {
    public static HostilityTable pHostilityTable = null;

    // Original table was 89x89 elements, in OE it was expanded to include unused monster types.
    public final IndexedArray<MonsterType, IndexedArray<MonsterType, MonsterHostility>> relations = IndexedArray.filled(
            Segment.of(MONSTER_TYPE_INVALID, MONSTER_TYPE_LAST),
            () -> IndexedArray.filled(Segment.of(MONSTER_TYPE_INVALID, MONSTER_TYPE_LAST),
                    () -> MonsterHostility.HOSTILITY_FRIENDLY));

    //----- (004547E4) --------------------------------------------------------
    public void initialize(Blob factions) {
        // hostile.txt table structure: monster name (localized, not used) | hostility values per monster group...
        for (IndexedArray<MonsterType, MonsterHostility> line : relations)
            line.fill(MonsterHostility.HOSTILITY_FRIENDLY);

        List<String> lines = TableText.dataLines(factions, 1);
        for (int row = 0; row < Math.min(lines.size(), 89); row++) {
            List<String> cells = Split.by(lines.get(row), '\t');
            for (int col = 0; col < Math.min(cells.size() - 1, 89); col++) {
                relations.get(MonsterType.of(col)).set(MonsterType.of(row),
                        MonsterHostility.of(CommonSerialization.INT.deserialize(cells.get(col + 1))));
            }
        }
    }
}
