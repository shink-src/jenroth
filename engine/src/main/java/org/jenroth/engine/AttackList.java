package org.jenroth.engine;

import static org.jenroth.engine.Engine.engine;

import java.util.ArrayList;

import org.jenroth.engine.objects.ActorAbility;
import org.jenroth.library.geometry.Vec3f;

public final class AttackList {
    /**
     * A damaging attack waiting to be applied to the actors and the party.
     *
     * @param pid                           `Pid` of an AOE spell or of a melee attacker.
     * @param pos                           Point of impact, or the position of the attacker.
     * @param attackRange                   Damaging distance relative to `pos`.
     * @param isMelee                       Melee attack or magic AOE.
     * @param attackSpecial                 Special ability.
     */
    public record AttackDescription(Pid pid, Vec3f pos, float attackRange, boolean isMelee,
                                    ActorAbility attackSpecial) {}

    public static final ArrayList<AttackDescription> attackList = new ArrayList<>(); // for area of effect damage

    private AttackList() {}

    public static void pushMeleeAttack(Pid pid, Vec3f pos, ActorAbility ability) {
        // Registered melee attack use the same distance as ranged attacks
        float effectDistance = engine.config.gameplay.RangedAttackDepth.value();
        attackList.add(new AttackDescription(pid, pos, effectDistance, true, ability));
    }

    //----- (0040261D) --------------------------------------------------------
    public static void pushAoeAttack(Pid pid, float aoeDistance, Vec3f pos, ActorAbility ability) {
        attackList.add(new AttackDescription(pid, pos, aoeDistance, false, ability));
    }
}
