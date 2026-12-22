package org.jenroth.engine.data;

import org.jenroth.engine.objects.MonsterType;

/**
 * Monsters that a map's spawn points, rest encounters and evt summons spawn.
 */
public final class MapEncounter {
    // `MONSTER_TYPE_INVALID` if the map has no such encounter or dmonlist.bin lacks its monster.
    public MonsterType monsterType = MonsterType.MONSTER_TYPE_INVALID;
    public int chance = 0; // In [0, 100], chance that a rest encounter is this one.
    public int difficulty = 0; // In [1, 5] if `monsterType` is set, higher difficulties roll more tier B and C monsters.
    public int minCount = 0;
    public int maxCount = 0;
}
