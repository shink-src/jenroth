package org.jenroth.engine.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.Party;
import org.jenroth.engine.Pid;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.random.RandomEngine;
import org.jenroth.library.random.SequentialRandomEngine;

class ActorTest {
    @AfterEach
    void clearActors() {
        Actor.pActors.clear();
    }

    @Test
    void givenItemsFillTheCarriedSlotFirst() {
        Actor.pActors.add(new Actor(0));
        Actor actor = Actor.pActors.get(0);

        Actor.giveItem(0, ItemId.ITEM_CRUDE_LONGSWORD, 1);
        Actor.giveItem(0, ItemId.ITEM_ELVEN_SABER, 1);
        assertEquals(ItemId.ITEM_CRUDE_LONGSWORD, actor.carriedItemId);
        assertEquals(ItemId.ITEM_ELVEN_SABER, actor.items[0].itemId);

        Actor.giveItem(0, ItemId.ITEM_ELVEN_SABER, 0);
        assertEquals(ItemId.ITEM_CRUDE_LONGSWORD, actor.carriedItemId);
        assertEquals(ItemId.ITEM_NULL, actor.items[0].itemId);
    }

    @Test
    void disablingAGroupLeavesOtherActorsAlone() {
        for (int group : new int[] {5, 6}) {
            Actor actor = new Actor(Actor.pActors.size());
            actor.group = group;
            Actor.pActors.add(actor);
        }

        Actor.toggleActorGroupFlag(5, ActorAttribute.ACTOR_UNKNOW11, true);
        assertEquals(AIState.Disabled, Actor.pActors.get(0).aiState);
        assertEquals(AIState.Standing, Actor.pActors.get(1).aiState);

        Actor.toggleActorGroupFlag(5, ActorAttribute.ACTOR_UNKNOW11, false);
        assertEquals(AIState.Standing, Actor.pActors.get(0).aiState);
    }

    @Test
    void deadActorSearchOnlyCountsTheCurrentAlertState() {
        for (int i = 0; i < 3; i++) {
            Actor actor = new Actor(i);
            actor.group = 7;
            Actor.pActors.add(actor);
        }
        Actor.pActors.get(0).aiState = AIState.Dead;
        Actor.pActors.get(2).aiState = AIState.Dead;
        Actor.pActors.get(2).attributes = Actor.pActors.get(2).attributes.with(ActorAttribute.ACTOR_UNKNOW7);

        assertEquals(new Actor.DeadActors(1, 2), Actor.searchDeadActorsByGroup(7));
        assertEquals(new Actor.DeadActors(0, 0), Actor.searchDeadActorsByID(2));
        assertTrue(Actor.isActorKilled(ActorKillCheckPolicy.KILL_CHECK_GROUPID, 7, 1));
        assertFalse(Actor.isActorKilled(ActorKillCheckPolicy.KILL_CHECK_GROUPID, 7, 0));
    }

    @Test
    void monstersCastDispelOnlyWhenThePartyHasBuffs() {
        Party savedParty = Party.pParty;
        Party.pParty = new Party();
        try {
            Actor actor = new Actor(0);
            assertFalse(actor._427102_IsOkToCastSpell(SpellId.SPELL_LIGHT_DISPEL_MAGIC));

            Party.pParty.pCharacters[3].pCharacterBuffs.get(CharacterBuff.CHARACTER_BUFF_BLESS)
                    .Apply(Time.fromTicks(100), Mastery.MASTERY_NOVICE, 1, 0, 0);
            assertTrue(actor._427102_IsOkToCastSpell(SpellId.SPELL_LIGHT_DISPEL_MAGIC));
        } finally {
            Party.pParty = savedParty;
        }
    }

    @Test
    void pursuitOfAFarTargetWalksForOneStepAtATime() {
        for (int i = 0; i < 2; i++)
            Actor.pActors.add(new Actor(i));
        Actor actor = Actor.pActors.get(0);
        actor.monsterInfo.id = MonsterId.MONSTER_GOBLIN_A;
        actor.moveSpeed = 200;
        Actor.pActors.get(1).pos = new Vec3f(1000, 0, 0);

        RandomEngine savedGrng = EngineRandom.grng;
        RandomEngine savedVrng = EngineRandom.vrng;
        EngineRandom.grng = new SequentialRandomEngine();
        EngineRandom.vrng = new SequentialRandomEngine();
        try {
            Actor.AI_Pursue3(0, Pid.actor(1), new Duration(), null);
        } finally {
            EngineRandom.grng = savedGrng;
            EngineRandom.vrng = savedVrng;
        }

        assertEquals(AIState.Pursuing, actor.aiState);
        assertEquals(ActorAnimation.ANIM_Walking, actor.currentActionAnimation);
        assertEquals(Duration.fromTicks(128), actor.currentActionLength);
    }
}
