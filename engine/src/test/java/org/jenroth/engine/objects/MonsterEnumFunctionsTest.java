package org.jenroth.engine.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.objects.MonsterEnumFunctions.*;
import static org.jenroth.engine.objects.MonsterId.*;
import static org.jenroth.engine.objects.MonsterTier.*;
import static org.jenroth.engine.objects.MonsterType.*;

import org.junit.jupiter.api.Test;

class MonsterEnumFunctionsTest {
    @Test
    void testMonsterTypeForMonsterId() {
        // Every monster id should map to its own type, and MONSTER_INVALID to MONSTER_TYPE_INVALID.
        assertEquals(MONSTER_TYPE_ANGEL, monsterTypeForMonsterId(MONSTER_ANGEL_A));
        assertEquals(MONSTER_TYPE_ANGEL, monsterTypeForMonsterId(MONSTER_ANGEL_C));
        assertEquals(MONSTER_TYPE_GHOST, monsterTypeForMonsterId(MONSTER_GHOST_B));
        for (MonsterId id : allMonsters())
            assertTrue(monsterIdsForMonsterType(monsterTypeForMonsterId(id)).contains(id));

        assertEquals(MONSTER_TYPE_INVALID, monsterTypeForMonsterId(MONSTER_INVALID));
        assertEquals(0, monsterIdsForMonsterType(MONSTER_TYPE_INVALID).size());
    }

    @Test
    void testMonsterTierForMonsterId() {
        // Angel A/B/C map to tiers A/B/C.
        assertEquals(MONSTER_TIER_A, monsterTierForMonsterId(MONSTER_ANGEL_A));
        assertEquals(MONSTER_TIER_B, monsterTierForMonsterId(MONSTER_ANGEL_B));
        assertEquals(MONSTER_TIER_C, monsterTierForMonsterId(MONSTER_ANGEL_C));

        // Spot check some other monsters.
        assertEquals(MONSTER_TIER_A, monsterTierForMonsterId(MONSTER_GHOST_A));
        assertEquals(MONSTER_TIER_B, monsterTierForMonsterId(MONSTER_GHOST_B));
        assertEquals(MONSTER_TIER_C, monsterTierForMonsterId(MONSTER_GHOST_C));

        assertEquals(MONSTER_TIER_INVALID, monsterTierForMonsterId(MONSTER_INVALID));
    }

    @Test
    void testMonsterIdForMonsterTypeAndTier() {
        // Spot checks.
        assertEquals(MONSTER_ANGEL_A, monsterIdForMonsterTypeAndTier(MONSTER_TYPE_ANGEL, MONSTER_TIER_A));
        assertEquals(MONSTER_ANGEL_C, monsterIdForMonsterTypeAndTier(MONSTER_TYPE_ANGEL, MONSTER_TIER_C));
        assertEquals(MONSTER_GHOST_B, monsterIdForMonsterTypeAndTier(MONSTER_TYPE_GHOST, MONSTER_TIER_B));

        assertEquals(MONSTER_INVALID, monsterIdForMonsterTypeAndTier(MONSTER_TYPE_GHOST, MONSTER_TIER_INVALID));
        assertEquals(MONSTER_INVALID, monsterIdForMonsterTypeAndTier(MONSTER_TYPE_INVALID, MONSTER_TIER_A));

        // Splitting any monster id into type and tier and reassembling must give the same id back.
        for (MonsterId id : allMonsters())
            assertEquals(id, monsterIdForMonsterTypeAndTier(monsterTypeForMonsterId(id), monsterTierForMonsterId(id)));
    }
}
