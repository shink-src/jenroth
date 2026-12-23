package org.jenroth.engine.turnengine;

import static org.jenroth.engine.AttackList.pushMeleeAttack;
import static org.jenroth.engine.Mm7Data.ai_arrays_size;
import static org.jenroth.engine.Mm7Data.ai_near_actors_ids;
import static org.jenroth.engine.Mm7Data.ai_near_actors_targets_pid;
import static org.jenroth.engine.Mm7Data.flt_debugrecmod3;
import static org.jenroth.engine.Mm7Data.meleeRange;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.turnengine.TurnEngineAiAction.TE_AI_FLEE;
import static org.jenroth.engine.turnengine.TurnEngineAiAction.TE_AI_MELEE_ATTACK;
import static org.jenroth.engine.turnengine.TurnEngineAiAction.TE_AI_PURSUE;
import static org.jenroth.engine.turnengine.TurnEngineAiAction.TE_AI_RANGED_ATTACK;
import static org.jenroth.engine.turnengine.TurnEngineAiAction.TE_AI_STAND;
import static org.jenroth.engine.turnengine.TurnEngineFlag.TE_FLAG_1;
import static org.jenroth.engine.turnengine.TurnEngineFlag.TE_FLAG_8_finished;
import static org.jenroth.engine.turnengine.TurnEngineFlag.TE_HAVE_PENDING_ACTIONS;
import static org.jenroth.engine.turnengine.TurnEngineFlag.TE_PLAYER_TURN;
import static org.jenroth.engine.turnengine.TurnEngineStep.TE_ATTACK;
import static org.jenroth.engine.turnengine.TurnEngineStep.TE_MOVEMENT;
import static org.jenroth.engine.turnengine.TurnEngineStep.TE_NONE;
import static org.jenroth.engine.turnengine.TurnEngineStep.TE_WAIT;

import java.util.ArrayList;
import java.util.Collections;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.Engine;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.Party;
import org.jenroth.engine.Pid;
import org.jenroth.engine.Timer;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.objects.AIDirection;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.ActorAbility;
import org.jenroth.engine.objects.ActorAttribute;
import org.jenroth.engine.objects.ActorBuff;
import org.jenroth.engine.objects.MonsterAiType;
import org.jenroth.engine.objects.MonsterEnumFunctions;
import org.jenroth.engine.objects.MonsterHostility;
import org.jenroth.engine.objects.MonsterMovementType;
import org.jenroth.engine.objects.MonsterProjectile;
import org.jenroth.engine.objects.MonsterStats;
import org.jenroth.engine.objects.SpriteAttribute;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.tables.HostilityTable;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.media.audio.AudioPlayer;
import org.jenroth.utility.Flags;

public class TurnEngine {
    public static TurnEngine pTurnEngine = new TurnEngine();

    public int turns_count = 0;
    public TurnEngineStep turn_stage = TE_NONE; // if = 2 - action
    public Duration ai_turn_timer = new Duration();
    public int turn_initiative = 0;
    public int uActionPointsLeft = 0; // 14
    public Flags<TurnEngineFlag> flags = Flags.none();
    public int pending_actions = 0;
    public ArrayList<TurnBasedQueueElem> pQueue = new ArrayList<>(); // 20

    //----- (00404544) --------------------------------------------------------
    public void sortTurnQueue() {
        // set non active actors in queue initiative that not allow them to
        // participate
        int active_actors = pQueue.size();
        for (TurnBasedQueueElem element : pQueue) {
            ObjectType p_type = element.uPackedID.type();
            int p_id = element.uPackedID.id();

            if (p_type == ObjectType.OBJECT_Actor) {
                Actor actor = pActors.get(p_id);
                actor.attributes = actor.attributes.with(ActorAttribute.ACTOR_STAND_IN_QUEUE);
                if (!actor.canAct()) {
                    --active_actors;
                    element.actor_initiative = 1001;
                    actor.resetQueue();
                }
            } else if (p_type == ObjectType.OBJECT_Character) {
                if (!Party.pParty.pCharacters[p_id].canAct()) {
                    --active_actors;
                    element.actor_initiative = 1001;
                }
            }
        }
        // sort
        for (int i = 0; i + 1 < pQueue.size(); ++i) {
            for (int j = i + 1; j < pQueue.size(); ++j) {
                TurnBasedQueueElem current_top = pQueue.get(i);
                TurnBasedQueueElem test_element = pQueue.get(j);
                ObjectType testType = test_element.uPackedID.type();
                ObjectType topType = current_top.uPackedID.type();
                // less initiative goes to the top, then players, then less id
                if (test_element.actor_initiative < current_top.actor_initiative
                        || (test_element.actor_initiative == current_top.actor_initiative
                                && ((testType == ObjectType.OBJECT_Character && topType == ObjectType.OBJECT_Actor)
                                        || (testType == topType
                                                && test_element.uPackedID.id() < current_top.uPackedID.id())))) {
                    Collections.swap(pQueue, i, j);
                }
            }
        }
        while (pQueue.size() > active_actors)
            pQueue.removeLast();
        if (pQueue.isEmpty())
            return; // All characters are dead & no monsters around.

        if (pQueue.get(0).uPackedID.type() == ObjectType.OBJECT_Character) { // we have player at queue top
            Party.pParty.setActiveCharacterIndex(pQueue.get(0).uPackedID.id());
            flags = flags.with(TE_PLAYER_TURN);
        } else {
            Party.pParty.setActiveCharacterIndex(-1);
            flags = flags.without(TE_PLAYER_TURN);
        }
        for (TurnBasedQueueElem element : pQueue) {
            if (element.uPackedID.type() == ObjectType.OBJECT_Character) { // set recovery times
                Party.pParty.pCharacters[element.uPackedID.id()].timeToRecovery =
                        Duration.fromTicks((long) ((double) element.actor_initiative / flt_debugrecmod3));
            }
        }
    }

    //----- (0040471C) --------------------------------------------------------
    public void applyPlayerAction() {
        if (Party.pParty.bTurnBasedModeOn && turn_stage == TE_ATTACK)
            fn406457(0);
    }

    //----- (004059DB) --------------------------------------------------------
    public void start() {
        int[] activ_players = new int[4];
        int[] players_recovery_time = new int[4];

        flags = flags.without(TE_HAVE_PENDING_ACTIONS);
        Timer.gameTimer.setTurnBased(true);
        AudioPlayer.pAudioPlayer.playUISound(SoundId.SOUND_StartTurnBasedMode);

        turn_initiative = 100;
        turns_count = 0;
        ai_turn_timer = Duration.fromTicks(64);
        turn_stage = TE_WAIT;
        pQueue.clear();

        for (int pl_id = 0; pl_id < 4; ++pl_id) {
            if (Party.pParty.pCharacters[pl_id].canAct()) {
                addToQueue(Pid.character(pl_id), 0, TE_AI_PURSUE);
                Party.pParty.pTurnBasedCharacterRecoveryTimes[pQueue.size() - 1] = new Duration();
            }
        }

        for (int i = 0; i < ai_arrays_size; ++i) {
            int actorId = ai_near_actors_ids.get(i);
            if (actorId == 10)
                continue;
            Actor actor = pActors.get(actorId);
            if (actor.canAct() && actor.actorNearby()) {
                actor.attributes = actor.attributes.with(ActorAttribute.ACTOR_STAND_IN_QUEUE);
                AIDirection direction =
                        Actor.getDirectionInfo(Pid.actor(actorId), ai_near_actors_targets_pid.get(actorId), 0);
                Actor.aiStandOrBored(actorId, Pid.character(0), Duration.fromTicks(32), direction);
                addToQueue(Pid.actor(actorId), 0, TE_AI_PURSUE);
            }
        }

        int a_players_count = 0;
        for (int k = 0; k < pQueue.size(); ++k) {
            // set initial initiative for turn actors
            TurnBasedQueueElem element = pQueue.get(k);
            if (element.uPackedID.type() == ObjectType.OBJECT_Character) {
                Duration timeToRecovery = Party.pParty.pCharacters[element.uPackedID.id()].timeToRecovery;
                if (timeToRecovery.isNonZero()) {
                    element.actor_initiative = (int) ((double) timeToRecovery.ticks() * 0.46875);
                } else {
                    activ_players[a_players_count] = k;
                    ++a_players_count;
                }
            } else if (element.uPackedID.type() == ObjectType.OBJECT_Actor) {
                int v17 = EngineRandom.grng.random(99);
                if (v17 < 33) {
                    element.actor_initiative = 1;
                } else {
                    element.actor_initiative = v17 >= 66 ? 5 : 3;
                }
            } else { // for non player and actor
                element.actor_initiative = 666;
            }
            element.actor_initiative += 16;
        }

        if (a_players_count > 0) {
            for (int i = 0; i < a_players_count; ++i) {
                int characterId = pQueue.get(activ_players[i]).uPackedID.id();
                players_recovery_time[i] =
                        (int) Party.pParty.pCharacters[characterId].getAttackRecoveryTime(false).ticks();
            }
            // sort players by recovery time
            for (int i = 0; i < a_players_count - 1; ++i) {
                for (int j = i + 1; j < a_players_count; ++j) {
                    if (players_recovery_time[j] < players_recovery_time[i]) { // swap values
                        int temp = players_recovery_time[i];
                        players_recovery_time[i] = players_recovery_time[j];
                        players_recovery_time[j] = temp;
                        temp = activ_players[i];
                        activ_players[i] = activ_players[j];
                        activ_players[j] = temp;
                    }
                }
            }
            for (int i = 0; i < a_players_count; ++i)
                pQueue.get(activ_players[i]).actor_initiative = i + 2;
        }
        sortTurnQueue();
    }

    //----- (00405CFF) --------------------------------------------------------
    public void end(boolean bPlaySound) {
        turn_stage = TE_NONE;
        for (TurnBasedQueueElem element : pQueue)
            if (element.uPackedID.type() == ObjectType.OBJECT_Actor)
                pActors.get(element.uPackedID.id()).resetQueue();

        for (SpriteObject object : SpriteObject.pSpriteObjects)
            if (object.uAttributes.has(SpriteAttribute.SPRITE_HALT_TURN_BASED))
                object.uAttributes = object.uAttributes.without(SpriteAttribute.SPRITE_HALT_TURN_BASED);

        for (TurnBasedQueueElem element : pQueue) {
            ObjectType objType = element.uPackedID.type();
            int objID = element.uPackedID.id();
            Duration recovery = Duration.fromTicks((long) ((double) element.actor_initiative * flt_debugrecmod3));
            if (objType == ObjectType.OBJECT_Character) {
                Party.pParty.pCharacters[objID].timeToRecovery = recovery;
            } else if (objType == ObjectType.OBJECT_Actor) {
                pActors.get(objID).monsterInfo.recoveryTime = recovery;
            }
        }
        if (bPlaySound)
            AudioPlayer.pAudioPlayer.playUISound(SoundId.SOUND_EndTurnBasedMode);
        flags = flags.without(TE_HAVE_PENDING_ACTIONS);
        Timer.gameTimer.setTurnBased(false);
        pQueue.clear();
    }

    //----- (00405E14) --------------------------------------------------------
    public void aiTurnBasedAction() {
        for (int i = 0; i < pActors.size(); ++i) {
            Actor curr_actor = pActors.get(i);

            if (!curr_actor.attributes.has(ActorAttribute.ACTOR_STAND_IN_QUEUE)
                    && !curr_actor.buffs.get(ActorBuff.ACTOR_BUFF_STONED).active()
                    && !curr_actor.buffs.get(ActorBuff.ACTOR_BUFF_PARALYZED).active()) {
                curr_actor.currentActionTime = curr_actor.currentActionTime.plus(Timer.animTimer.dt());
                if (curr_actor.currentActionTime.compareTo(curr_actor.currentActionLength) >= 0) {
                    Pid target_pid = ai_near_actors_targets_pid.get(i);
                    AIDirection direction = Actor.getDirectionInfo(Pid.actor(i), target_pid, 0);
                    if (curr_actor.aiState == AIState.Dying) {
                        finishDying(curr_actor);
                    } else if (curr_actor.aiState != AIState.Dead && curr_actor.aiState != AIState.Removed
                            && curr_actor.aiState != AIState.Disabled) {
                        Actor.aiStandOrBored(i, target_pid, Duration.fromTicks(32), direction);
                    }
                }
            }
        }
        if (turn_stage == TE_WAIT) {
            if (ai_turn_timer.ticks() == 64) {
                actorAISetMovementDecision();
            } else if (ai_turn_timer.ticks() > 0) {
                actorAIDoAdditionalMove();
            } else {
                actorAIStopMovement();
                turn_initiative = 100;
            }
            ai_turn_timer = ai_turn_timer.minus(Timer.gameTimer.dt());
        } else if (turn_stage == TE_ATTACK) {
            if (!flags.has(TE_FLAG_1)) {
                if (turn_initiative == 100) {
                    startTurn();
                    setAIRecoveryTimes();
                    return;
                }
                if (turn_initiative > 0 || pQueue.get(0).actor_initiative <= 0) {
                    fn4065b0();
                    setAIRecoveryTimes();
                    return;
                }
            }
            nextTurn();
        } else if (turn_stage == TE_MOVEMENT) {
            if (uActionPointsLeft > 0 && !flags.has(TE_FLAG_8_finished)) {
                actorAIChooseNewTargets();
            } else {
                flags = flags.without(TE_FLAG_8_finished);
                turn_stage = TE_WAIT;
                ai_turn_timer = Duration.fromTicks(64);
            }
        }
    }

    //----- (00406051) --------------------------------------------------------
    public void startTurn() {
        pending_actions = 0;
        // add player to queue if he can act
        for (int player_num = 0; player_num < 4; ++player_num) {
            int j;
            for (j = 0; j < pQueue.size(); ++j) {
                Pid pid = pQueue.get(j).uPackedID;
                if (pid.type() == ObjectType.OBJECT_Character && Party.pParty.pCharacters[pid.id()].canAct()
                        && player_num == pid.id())
                    break;
            }
            if (j == pQueue.size())
                addToQueue(Pid.character(player_num), 100, TE_AI_STAND);
        }
        // add new arrived actors
        for (int actor_num = 0; actor_num < ai_arrays_size; ++actor_num) {
            int actorId = ai_near_actors_ids.get(actor_num);
            int j;
            for (j = 0; j < pQueue.size(); ++j) {
                Pid pid = pQueue.get(j).uPackedID;
                if (pid.type() == ObjectType.OBJECT_Actor && actorId == pid.id())
                    break;
            }
            if (j == pQueue.size())
                addToQueue(Pid.actor(actorId), 1, TE_AI_STAND);
        }
        ++turns_count;
        turn_initiative = 100;
        for (TurnBasedQueueElem element : pQueue)
            if (element.actor_initiative == 0)
                element.actor_initiative = 100;
        stepTurnQueue();
        for (int i = 0; i < pQueue.size(); ++i) {
            if (pQueue.get(i).uPackedID.type() == ObjectType.OBJECT_Character || pQueue.get(i).actor_initiative > 0)
                break;
            aiAction(i);
        }
    }

    //----- (004061CA) --------------------------------------------------------
    public void nextTurn() {
        sortTurnQueue();
        if (pQueue.get(0).uPackedID.type() == ObjectType.OBJECT_Character) {
            Party.pParty.setActiveCharacterIndex(pQueue.get(0).uPackedID.id());
        } else {
            Party.pParty.setActiveCharacterIndex(-1);
        }

        if (pending_actions != 0) {
            flags = flags.with(TE_HAVE_PENDING_ACTIONS);
            return;
        }
        flags = flags.without(TE_HAVE_PENDING_ACTIONS);
        if (pQueue.get(0).actor_initiative <= 0)
            return;

        boolean animating = false;
        for (TurnBasedQueueElem element : pQueue) {
            if (element.uPackedID.type() != ObjectType.OBJECT_Actor)
                continue;
            int monster_id = element.uPackedID.id();
            Actor actor = pActors.get(monster_id);
            switch (actor.aiState) {
                case Dying, InPain, AttackingMelee, AttackingRanged1, AttackingRanged2, AttackingRanged3,
                        AttackingRanged4, Materializing -> {
                    actor.currentActionTime = actor.currentActionTime.plus(Timer.gameTimer.dt());
                    if (actor.currentActionTime.compareTo(actor.currentActionLength) < 0) {
                        animating = true;
                    } else if (actor.aiState == AIState.Dying) {
                        finishDying(actor);
                    } else if (actor.aiState == AIState.InPain) {
                        Actor.aiStandOrBored(monster_id, ai_near_actors_targets_pid.get(monster_id),
                                Duration.fromTicks(32), null);
                    }
                }
                default -> {}
            }
        }
        if (animating) {
            flags = flags.with(TE_FLAG_1);
            return;
        }

        flags = flags.without(TE_FLAG_1);
        // set all actors to stay
        for (TurnBasedQueueElem element : pQueue) {
            if (element.uPackedID.type() != ObjectType.OBJECT_Actor)
                continue;
            int monster_id = element.uPackedID.id();
            AIState state = pActors.get(monster_id).aiState;
            if (state != AIState.Dead && state != AIState.Dying && state != AIState.Removed
                    && state != AIState.Materializing && state != AIState.Disabled) {
                element.uActionLength = new Duration();
                Actor.aiStandOrBored(monster_id, ai_near_actors_targets_pid.get(monster_id), Duration.fromTicks(32),
                        null);
            }
        }

        // turn tick
        turn_stage = TE_MOVEMENT;
        Engine.timedEffectsWaterWalkingDamageEtc(Duration.fromTicks(213));
        uActionPointsLeft = 130;
    }

    //----- (004063A1) --------------------------------------------------------
    public boolean stepTurnQueue() {
        sortTurnQueue();
        if (pQueue.isEmpty())
            return false; // All characters are dead & no monsters around.

        TurnBasedQueueElem top = pQueue.get(0);
        if (top.actor_initiative != 0) {
            if (top.uPackedID.type() == ObjectType.OBJECT_Character) {
                do {
                    for (TurnBasedQueueElem element : pQueue)
                        --element.actor_initiative;
                    --turn_initiative;
                    if (turn_initiative == 0)
                        return true;
                } while (top.actor_initiative != 0);
            } else if (top.actor_initiative > 0) {
                AIState state = pActors.get(top.uPackedID.id()).aiState;
                if (!(state == AIState.Dying || state == AIState.Dead || state == AIState.Disabled
                        || state == AIState.Removed)) {
                    do {
                        for (TurnBasedQueueElem element : pQueue) {
                            --element.actor_initiative;
                            if (element.actor_initiative == 0)
                                element.uActionLength = new Duration();
                        }
                        --turn_initiative;
                        if (turn_initiative == 0)
                            return true;
                    } while (top.actor_initiative > 0);
                }
            }
        }
        return false;
    }

    //----- (00406457) --------------------------------------------------------
    public void fn406457(int a2) {
        Duration v6;
        Pid pid = pQueue.get(a2).uPackedID;
        if (pid.type() == ObjectType.OBJECT_Character) {
            int v4 = pid.id();
            if (Party.pParty.pTurnBasedCharacterRecoveryTimes[v4].isNonZero()) {
                v6 = Party.pParty.pTurnBasedCharacterRecoveryTimes[v4];
                Party.pParty.pTurnBasedCharacterRecoveryTimes[v4] = new Duration();
            } else {
                v6 = Party.pParty.pCharacters[v4].getAttackRecoveryTime(false);
            }
            if (v6.ticks() < 30)
                v6 = Duration.fromTicks(30);
        } else {
            v6 = MonsterStats.pMonsterStats.infos.get(pActors.get(pid.id()).monsterInfo.id).recoveryTime;
        }

        pQueue.get(a2).actor_initiative = (int) v6.ticks();
        sortTurnQueue();
        if (pQueue.get(0).uPackedID.type() == ObjectType.OBJECT_Character) {
            Party.pParty.setActiveCharacterIndex(pQueue.get(0).uPackedID.id());
        } else {
            Party.pParty.setActiveCharacterIndex(-1);
        }
        while (pQueue.get(0).actor_initiative > 0 && turn_initiative > 0) {
            for (TurnBasedQueueElem element : pQueue) {
                --element.actor_initiative;
                if (element.actor_initiative == 0)
                    element.uActionLength = new Duration();
            }
            --turn_initiative;
        }
    }

    //----- (0040652A) --------------------------------------------------------
    public void setAIRecoveryTimes() {
        for (TurnBasedQueueElem element : pQueue) {
            if (element.actor_initiative == 0 && element.uActionLength.ticks() > 0) {
                if (element.uPackedID.type() == ObjectType.OBJECT_Character)
                    break;
                Actor monster = pActors.get(element.uPackedID.id());
                if (monster.aiState == AIState.Standing || monster.aiState == AIState.Fleeing
                        || monster.aiState == AIState.Fidgeting) {
                    element.actor_initiative =
                            (int) MonsterStats.pMonsterStats.infos.get(monster.monsterInfo.id).recoveryTime.ticks();
                    if (monster.buffs.get(ActorBuff.ACTOR_BUFF_SLOWED).active())
                        element.actor_initiative *= 2;
                }
            }
        }
    }

    //----- (004065B0) --------------------------------------------------------
    public void fn4065b0() {
        sortTurnQueue();
        if (pQueue.isEmpty())
            return; // All characters are dead & no monsters around.

        if (pQueue.get(0).actor_initiative <= 0) {
            for (int i = 0; i < pQueue.size(); ++i) {
                TurnBasedQueueElem element = pQueue.get(i);
                if (element.uPackedID.type() == ObjectType.OBJECT_Character || element.actor_initiative > 0)
                    break;
                if (element.uActionLength.ticks() <= 0 && element.uPackedID.type() == ObjectType.OBJECT_Actor)
                    aiAction(i);
            }
        } else {
            stepTurnQueue();
            if (pQueue.get(0).uPackedID.type() == ObjectType.OBJECT_Character) {
                Party.pParty.setActiveCharacterIndex(pQueue.get(0).uPackedID.id());
            } else {
                Party.pParty.setActiveCharacterIndex(-1);
            }
        }
        for (int i = 0; i < pQueue.size(); ++i)
            aiAttacks(i);
    }

    //----- (00406648) --------------------------------------------------------
    public void aiAttacks(int queue_index) {
        Pid pid = pQueue.get(queue_index).uPackedID;
        if (pid.type() != ObjectType.OBJECT_Actor)
            return;

        int actor_id = pid.id();
        Actor actor = pActors.get(actor_id);
        Pid target = ai_near_actors_targets_pid.get(actor_id);
        AIDirection direction = Actor.getDirectionInfo(pid, target, 0);
        if (actor.aiState == AIState.Dead || actor.aiState == AIState.Disabled || actor.aiState == AIState.Removed)
            return;

        actor.currentActionTime = actor.currentActionTime.plus(Timer.gameTimer.dt());
        if (actor.currentActionTime.compareTo(actor.currentActionLength) < 0)
            return;

        switch (actor.aiState) {
            case AttackingMelee -> {
                ActorAbility ability = actor.specialAbilityUseCheck(actor_id);
                pushMeleeAttack(pid, actor.pos.plus(new Vec3f(0, 0, actor.height / 2)), ability);
                Actor.aiStand(actor_id, ai_near_actors_targets_pid.get(actor_id), new Duration(), direction);
            }
            case AttackingRanged1 -> {
                Actor.aiRangedAttack(actor_id, direction, actor.monsterInfo.attack1MissileType,
                        ActorAbility.ABILITY_ATTACK1);
                Actor.aiStand(actor_id, ai_near_actors_targets_pid.get(actor_id), new Duration(), direction);
            }
            case Dying -> finishDying(actor);
            case InPain ->
                    Actor.aiStand(actor_id, ai_near_actors_targets_pid.get(actor_id), new Duration(), direction);
            case AttackingRanged2 -> {
                Actor.aiRangedAttack(actor_id, direction, actor.monsterInfo.attack2MissileType,
                        ActorAbility.ABILITY_ATTACK2);
                Actor.aiStand(actor_id, ai_near_actors_targets_pid.get(actor_id), new Duration(), direction);
            }
            case AttackingRanged3 -> {
                Actor.aiSpellAttack(actor_id, direction, actor.monsterInfo.spell1Id, ActorAbility.ABILITY_SPELL1,
                        actor.monsterInfo.spell1SkillMastery);
                Actor.aiStand(actor_id, ai_near_actors_targets_pid.get(actor_id), new Duration(), direction);
            }
            case AttackingRanged4 -> {
                Actor.aiSpellAttack(actor_id, direction, actor.monsterInfo.spell2Id, ActorAbility.ABILITY_SPELL2,
                        actor.monsterInfo.spell2SkillMastery);
                Actor.aiStand(actor_id, ai_near_actors_targets_pid.get(actor_id), new Duration(), direction);
            }
            default -> {
                if (EngineRandom.grng.random(2) == 0) {
                    Actor.aiBored(actor_id, ai_near_actors_targets_pid.get(actor_id), direction);
                } else {
                    Actor.aiStand(actor_id, ai_near_actors_targets_pid.get(actor_id), Duration.fromTicks(64),
                            direction);
                }
            }
        }
    }

    //----- (0040680F) --------------------------------------------------------
    public void aiAction(int queue_index) {
        TurnBasedQueueElem element = pQueue.get(queue_index);
        element.uActionLength = new Duration();
        if (element.uPackedID.type() != ObjectType.OBJECT_Actor)
            return;

        int actor_id = element.uPackedID.id();
        Actor actor = pActors.get(actor_id);
        if (actor.aiState == AIState.Dying || actor.aiState == AIState.Dead || actor.aiState == AIState.Materializing
                || actor.aiState == AIState.Disabled || actor.aiState == AIState.Removed)
            return;

        ai_near_actors_targets_pid.set(actor_id, Actor.selectTarget(actor_id, true));
        Pid v22 = ai_near_actors_targets_pid.get(actor_id);
        if (actor.monsterInfo.hostilityType != MonsterHostility.HOSTILITY_FRIENDLY && !v22.isValid())
            actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_FRIENDLY;
        AIDirection direction = Actor.getDirectionInfo(Pid.actor(actor_id), v22, 0);
        int v9 = (int) (direction.uDistance - actor.radius);
        if (v9 < 0)
            v9 = 0;
        MonsterHostility v10;
        if (v22.type() == ObjectType.OBJECT_Actor) {
            // Original binary had an off by one here, was missing the first -1.
            v10 = HostilityTable.pHostilityTable.relations
                    .get(MonsterEnumFunctions.monsterTypeForMonsterId(pActors.get(v22.id()).monsterInfo.id))
                    .get(MonsterEnumFunctions.monsterTypeForMonsterId(actor.monsterInfo.id));
        } else {
            v10 = MonsterHostility.HOSTILITY_LONG;
        }
        switch (v10) {
            case HOSTILITY_CLOSE -> {
                if ((double) v9 < meleeRange)
                    actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_LONG;
            }
            case HOSTILITY_SHORT -> {
                if (v9 < 1024)
                    actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_LONG;
            }
            case HOSTILITY_MEDIUM -> {
                if (v9 < 2560)
                    actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_LONG;
            }
            case HOSTILITY_LONG -> {
                if (v9 < 5120)
                    actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_LONG;
            }
            case HOSTILITY_FRIENDLY -> {}
        }
        if (actor.monsterInfo.hostilityType == MonsterHostility.HOSTILITY_LONG && v22.isValid() && v9 < 5120) {
            ActorAbility v14 = actor.specialAbilityUseCheck(actor_id);
            element.AI_action_type = TE_AI_STAND;
            switch (v14) {
                case ABILITY_ATTACK1:
                    if (actor.monsterInfo.attack1MissileType != MonsterProjectile.MONSTER_PROJECTILE_NONE) {
                        Actor.aiMissileAttack1(actor_id, v22, direction);
                        element.AI_action_type = TE_AI_RANGED_ATTACK;
                    }
                    if (actor.monsterInfo.attack2MissileType != MonsterProjectile.MONSTER_PROJECTILE_NONE) {
                        Actor.aiMissileAttack2(actor_id, v22, direction);
                        element.AI_action_type = TE_AI_RANGED_ATTACK;
                    }
                    break;
                case ABILITY_ATTACK2:
                    if (actor.monsterInfo.attack2MissileType != MonsterProjectile.MONSTER_PROJECTILE_NONE) {
                        Actor.aiMissileAttack2(actor_id, v22, direction);
                        element.AI_action_type = TE_AI_RANGED_ATTACK;
                    }
                    break;
                case ABILITY_SPELL1:
                    if (actor.monsterInfo.spell1Id != SpellId.SPELL_NONE) {
                        Actor.aiSpellAttack1(actor_id, v22, direction);
                        element.AI_action_type = TE_AI_RANGED_ATTACK;
                    }
                    break;
                case ABILITY_SPELL2:
                    if (actor.monsterInfo.spell2Id != SpellId.SPELL_NONE) {
                        Actor.aiSpellAttack2(actor_id, v22, direction);
                        element.AI_action_type = TE_AI_RANGED_ATTACK;
                    }
                    break;
                default:
                    assert false : "Unreachable";
            }

            if ((double) v9 < meleeRange) {
                Actor.aiMeleeAttack(actor_id, v22, direction);
                element.AI_action_type = TE_AI_MELEE_ATTACK;
            } else if (element.AI_action_type == TE_AI_STAND) {
                Actor.aiStand(actor_id, v22, Duration.fromTicks(64), direction);
            }
        } else {
            Actor.aiStand(actor_id, v22, Duration.fromTicks(64), direction);
            element.AI_action_type = TE_AI_STAND;
        }
        element.uActionLength = actor.currentActionLength;
    }

    //----- (00406A63) --------------------------------------------------------
    public void actorAISetMovementDecision() {
        ai_turn_timer = Duration.fromTicks(64);
        Party.pParty.setActiveCharacterIndex(-1);
        for (int i = 0; i < pQueue.size(); ++i) {
            Pid pid = pQueue.get(i).uPackedID;
            if (pid.type() == ObjectType.OBJECT_Actor) {
                Pid target_pid = ai_near_actors_targets_pid.get(pid.id());
                AIDirection direction = Actor.getDirectionInfo(pid, target_pid, 0);
                if (!actorMove(i))
                    Actor.aiStand(pid.id(), target_pid, Duration.fromTicks(32), direction);
            }
        }
    }

    //----- (00406AFE) --------------------------------------------------------
    public void actorAIStopMovement() {
        sortTurnQueue();
        for (TurnBasedQueueElem element : pQueue) {
            Pid pid = element.uPackedID;
            if (pid.type() == ObjectType.OBJECT_Actor) {
                Pid target_pid = ai_near_actors_targets_pid.get(pid.id());
                AIDirection direction = Actor.getDirectionInfo(pid, target_pid, 0);
                Actor.aiStand(pid.id(), target_pid, Duration.fromTicks(32), direction);
                element.AI_action_type = TE_AI_STAND;
                element.uActionLength = new Duration();
            }
        }
        turn_stage = TE_ATTACK;
        ai_turn_timer = Duration.fromTicks(100);
    }

    //----- (00406B9F) --------------------------------------------------------
    public void actorAIDoAdditionalMove() {
        for (int i = 0; i < pQueue.size(); ++i) {
            Pid pid = pQueue.get(i).uPackedID;
            if (pid.type() != ObjectType.OBJECT_Actor)
                continue;
            Actor actor = pActors.get(pid.id());
            if (actor.buffs.get(ActorBuff.ACTOR_BUFF_STONED).active()
                    || actor.buffs.get(ActorBuff.ACTOR_BUFF_PARALYZED).active() || actor.aiState == AIState.Dead
                    || actor.aiState == AIState.Removed || actor.aiState == AIState.Disabled)
                continue;
            Pid v13 = ai_near_actors_targets_pid.get(pid.id());
            AIDirection direction = Actor.getDirectionInfo(pid, v13, 0);
            if (actor.aiState == AIState.Pursuing || actor.aiState == AIState.Tethered) {
                if ((double) (int) direction.uDistance < meleeRange)
                    Actor.aiStand(pid.id(), v13, Duration.fromTicks(32), direction);
            } else {
                actor.currentActionTime = actor.currentActionTime.plus(Timer.gameTimer.dt());
                if (actor.currentActionTime.compareTo(actor.currentActionLength) > 0) {
                    if (actor.aiState == AIState.Dying)
                        finishDying(actor);
                    if (!actorMove(i))
                        Actor.aiStand(pid.id(), v13, Duration.fromTicks(32), direction);
                }
            }
        }
    }

    //----- (00406D10) --------------------------------------------------------
    public boolean actorMove(int queue_position) {
        TurnBasedQueueElem element = pQueue.get(queue_position);
        if (element.uPackedID.type() == ObjectType.OBJECT_Character)
            return false;
        int uActorID = element.uPackedID.id();
        Actor actor = pActors.get(uActorID);
        if (actor.aiState == AIState.Dead || actor.aiState == AIState.Dying || actor.aiState == AIState.Removed
                || actor.aiState == AIState.Disabled || actor.aiState == AIState.Materializing)
            return true;
        ai_near_actors_targets_pid.set(uActorID, Actor.selectTarget(uActorID, true));
        if (actor.monsterInfo.hostilityType != MonsterHostility.HOSTILITY_FRIENDLY
                && !ai_near_actors_targets_pid.get(uActorID).isValid())
            actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_FRIENDLY;
        AIDirection direction =
                Actor.getDirectionInfo(element.uPackedID, ai_near_actors_targets_pid.get(uActorID), 0);
        int v11 = (int) (direction.uDistance - actor.radius);
        if (v11 < 0)
            v11 = 0;
        switch (actor.monsterInfo.hostilityType) {
            case HOSTILITY_CLOSE -> {
                if ((double) v11 < meleeRange)
                    actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_LONG;
            }
            case HOSTILITY_SHORT -> {
                if (v11 < 1024)
                    actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_LONG;
            }
            case HOSTILITY_MEDIUM -> {
                if (v11 < 2560)
                    actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_LONG;
            }
            case HOSTILITY_LONG, HOSTILITY_FRIENDLY -> {} // TODO(captainurist): why is LONG not handled?
        }
        if (actor.buffs.get(ActorBuff.ACTOR_BUFF_AFRAID).active()) {
            if (v11 < 10240) {
                Actor.aiFlee(uActorID, ai_near_actors_targets_pid.get(uActorID), new Duration(), direction);
                finishMove(queue_position, actor, TE_AI_FLEE);
            } else {
                Actor.aiRandomMove(uActorID, ai_near_actors_targets_pid.get(uActorID), 1024, new Duration());
                finishMove(queue_position, actor, TE_AI_PURSUE);
            }
            return true;
        }
        if (actor.monsterInfo.hostilityType == MonsterHostility.HOSTILITY_LONG) {
            if (!actor.attributes.has(ActorAttribute.ACTOR_FLEEING)
                    || actor.monsterInfo.aiType == MonsterAiType.MONSTER_AI_WIMP) {
                boolean flee = actor.monsterInfo.aiType == MonsterAiType.MONSTER_AI_WIMP
                        || (actor.monsterInfo.aiType == MonsterAiType.MONSTER_AI_NORMAL
                                && (double) actor.monsterInfo.hp * 0.2 > (double) actor.hp && v11 < 10240)
                        || (actor.monsterInfo.aiType == MonsterAiType.MONSTER_AI_AGGRESSIVE
                                && (double) actor.monsterInfo.hp * 0.1 > (double) actor.hp && v11 < 10240);
                if (flee) {
                    if (actor.monsterInfo.movementType == MonsterMovementType.MONSTER_MOVEMENT_TYPE_STATIONARY) {
                        Actor.aiStand(uActorID, ai_near_actors_targets_pid.get(uActorID), Duration.fromTicks(32),
                                null);
                    } else {
                        Actor.aiFlee(uActorID, ai_near_actors_targets_pid.get(uActorID), Duration.fromTicks(32),
                                null);
                    }
                    finishMove(queue_position, actor, TE_AI_FLEE);
                    return true;
                }
            }
            if ((double) v11 < meleeRange)
                return false;
            if (v11 < 5120) {
                if (actor.monsterInfo.attack1MissileType != MonsterProjectile.MONSTER_PROJECTILE_NONE && v11 < 1024) {
                    Actor.aiPursue1(uActorID, ai_near_actors_targets_pid.get(uActorID), uActorID,
                            Duration.fromTicks(32), direction);
                } else {
                    Actor.aiPursue2(uActorID, ai_near_actors_targets_pid.get(uActorID), Duration.fromTicks(32),
                            direction, 307);
                }
                finishMove(queue_position, actor, TE_AI_PURSUE);
                return true;
            }
        }
        Pid target = ai_near_actors_targets_pid.get(uActorID);
        switch (actor.monsterInfo.movementType) {
            case MONSTER_MOVEMENT_TYPE_SHORT ->
                    Actor.aiRandomMove(uActorID, target, 1024, Duration.fromTicks(32));
            case MONSTER_MOVEMENT_TYPE_MEDIUM ->
                    Actor.aiRandomMove(uActorID, target, 2560, Duration.fromTicks(32));
            case MONSTER_MOVEMENT_TYPE_LONG ->
                    Actor.aiRandomMove(uActorID, target, 5120, Duration.fromTicks(32));
            case MONSTER_MOVEMENT_TYPE_FREE ->
                    Actor.aiRandomMove(uActorID, target, 10240, Duration.fromTicks(32));
            case MONSTER_MOVEMENT_TYPE_STATIONARY ->
                    Actor.aiStand(uActorID, target, Duration.fromTicks(32), null);
            default -> {
                return true;
            }
        }
        finishMove(queue_position, actor, TE_AI_PURSUE);
        return true;
    }

    //----- (00406FA8) --------------------------------------------------------
    public void actorAIChooseNewTargets() {
        for (TurnBasedQueueElem element : pQueue) {
            if (element.uPackedID.type() != ObjectType.OBJECT_Actor)
                continue;
            int uActorID = element.uPackedID.id();
            Actor curr_acror = pActors.get(uActorID);
            if (curr_acror.aiState == AIState.Materializing || curr_acror.aiState == AIState.Dead
                    || curr_acror.aiState == AIState.Removed || curr_acror.aiState == AIState.Disabled)
                continue;
            Pid target_pid = ai_near_actors_targets_pid.get(uActorID);
            ai_near_actors_targets_pid.set(uActorID, Actor.selectTarget(uActorID, true));
            AIDirection direction = Actor.getDirectionInfo(element.uPackedID, target_pid, 0);
            curr_acror.currentActionTime = curr_acror.currentActionTime.plus(Timer.gameTimer.dt());
            if (curr_acror.currentActionTime.compareTo(curr_acror.currentActionLength) > 0) {
                if (curr_acror.aiState == AIState.Dying) {
                    finishDying(curr_acror);
                    break;
                }
                if (EngineRandom.grng.random(2) != 0) {
                    Actor.aiStand(uActorID, target_pid, Duration.fromTicks(64), direction);
                } else {
                    Actor.aiBored(uActorID, target_pid, direction);
                }
            }
        }
    }

    private void addToQueue(Pid pid, int initiative, TurnEngineAiAction action) {
        TurnBasedQueueElem element = new TurnBasedQueueElem();
        element.uPackedID = pid;
        element.actor_initiative = initiative;
        element.AI_action_type = action;
        pQueue.add(element);
    }

    private void finishMove(int queue_position, Actor actor, TurnEngineAiAction action) {
        pQueue.get(queue_position).AI_action_type = action;
        pQueue.get(queue_position).uActionLength = actor.currentActionLength;
    }

    private static void finishDying(Actor actor) {
        actor.currentActionTime = new Duration();
        actor.currentActionLength = new Duration();
        actor.aiState = AIState.Dead;
        actor.updateAnimation();
    }
}
