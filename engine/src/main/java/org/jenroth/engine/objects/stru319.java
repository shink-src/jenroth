package org.jenroth.engine.objects;

import org.jenroth.engine.EngineIocContainer;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.Pid;
import org.jenroth.engine.graphics.VisSelectFlag;
import org.jenroth.utility.Flags;

import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.random.EngineRandom.grng;

public class stru319 {
    public static stru319 stru_50C198 = new stru319();

    private static final Condition[] INCAPACITATED = {Condition.CONDITION_PARALYZED, Condition.CONDITION_UNCONSCIOUS,
            Condition.CONDITION_DEAD, Condition.CONDITION_PETRIFIED, Condition.CONDITION_ERADICATED};

    //----- (00426E10) --------------------------------------------------------
    public int which_player_to_attack(Actor pActor) {
        int[] victims = new int[60];
        int victimCount = 0;
        if (!pActor.monsterInfo.attackPreferences.isEmpty()) {
            for (MonsterAttackPreference preference : MonsterAttackPreference.values()) {
                if (pActor.monsterInfo.attackPreferences.has(preference)) {
                    for (int i = 0; i < pParty.pCharacters.length; ++i) {
                        if (!pParty.pCharacters[i].matchesAttackPreference(preference))
                            continue;

                        if (pParty.pCharacters[i].conditions.hasNone(INCAPACITATED))
                            victims[victimCount++] = i;
                    }
                }
            }
            if (victimCount != 0)
                return victims[grng.random(victimCount)];
        }
        for (int i = 0; i < pParty.pCharacters.length; ++i)
            if (pParty.pCharacters[i].conditions.hasNone(INCAPACITATED))
                victims[victimCount++] = i;
        if (victimCount != 0) {
            return victims[grng.random(victimCount)];
        } else {
            return 0;
        }
    }

    //----- (00427546) --------------------------------------------------------
    public int _427546(int a2) {
        int result;

        if (a2 >= 0) {
            if (a2 >= 1) {
                result = (a2 >= 2 ? 1 : 0) + 2;
            } else {
                result = 1;
            }
        } else {
            result = 0;
        }
        return result;
    }

    //----- (0042F184) --------------------------------------------------------
    public Pid FindClosestActor(int pick_depth, int a3 /*Relates to targeting/not targeting allies?*/,
                                int target_undead) {
        Flags<VisSelectFlag> select_flags = (a3 != 0) ? Flags.of(VisSelectFlag.VisSelectFlags_1) : Flags.none();
        if (target_undead != 0)
            select_flags = select_flags.with(VisSelectFlag.TargetUndead);
        return EngineIocContainer.ResolveVis().PickClosestActor(ObjectType.OBJECT_Actor, pick_depth, select_flags,
                657456, -1);
    }
}
