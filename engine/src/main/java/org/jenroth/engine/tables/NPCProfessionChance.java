package org.jenroth.engine.tables;

import org.jenroth.engine.objects.NpcProfession;

import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public class NPCProfessionChance {
    public IndexedArray<NpcProfession, Integer> chanceByProfession = IndexedArray.filled(
            Segment.of(NpcProfession.NPC_PROFESSION_FIRST, NpcProfession.NPC_PROFESSION_LAST), () -> 0);
    public int total = 0;

    public NPCProfessionChance copy() {
        NPCProfessionChance result = new NPCProfessionChance();
        for (NpcProfession profession : chanceByProfession.indices())
            result.chanceByProfession.set(profession, chanceByProfession.get(profession));
        result.total = total;
        return result;
    }
}
