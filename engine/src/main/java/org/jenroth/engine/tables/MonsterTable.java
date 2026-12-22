package org.jenroth.engine.tables;

import static org.jenroth.engine.objects.MonsterId.MONSTER_FIRST;
import static org.jenroth.engine.objects.MonsterId.MONSTER_INVALID;
import static org.jenroth.engine.objects.MonsterId.MONSTER_LAST;

import org.jenroth.engine.data.MonsterData;
import org.jenroth.engine.objects.MonsterEnumFunctions;
import org.jenroth.engine.objects.MonsterId;
import org.jenroth.engine.objects.MonsterType;
import org.jenroth.library.logger.Logger;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.string.Ascii;

public final class MonsterTable {
    public static MonsterTable pMonsterTable = null;

    public final IndexedArray<MonsterId, MonsterData> monsters =
            IndexedArray.filled(Segment.of(MONSTER_FIRST, MONSTER_LAST), MonsterData::new);

    //----- (0044FA08) --------------------------------------------------------
    public MonsterId GetMonsterIDByName(String name) {
        for (MonsterId i : monsters.indices())
            if (Ascii.noCaseEquals(monsters.get(i).internalMonsterName, name))
                return i;
        Logger.MM_ERROR("Monster not found: {}", name);
        return MONSTER_INVALID;
    }

    /**
     * @param name                          Monster name without the tier suffix, e.g. "Angel".
     * @return                              `MONSTER_TYPE_INVALID` if no monster has this name.
     */
    public MonsterType monsterTypeByName(String name) {
        // TODO(captainurist): MM6 has no space before the tier letter.
        return MonsterEnumFunctions.monsterTypeForMonsterId(GetMonsterIDByName(name + " A"));
    }
}
