package org.jenroth.engine.turnengine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.core.time.Duration;
import org.jenroth.engine.Party;
import org.jenroth.engine.Pid;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.ActorAttribute;

class TurnEngineTest {
    private final Party savedParty = Party.pParty;
    private final TurnEngine engine = new TurnEngine();

    @BeforeEach
    void createGlobals() {
        Party.pParty = new Party();
        for (int i = 0; i < 3; ++i)
            Actor.pActors.add(new Actor(i));
    }

    @AfterEach
    void restoreGlobals() {
        Actor.pActors.clear();
        Party.pParty = savedParty;
    }

    @Test
    void sortPutsCharactersFirstOnTiesAndDropsDeadActors() {
        Actor.pActors.get(2).aiState = AIState.Dead;
        queue(Pid.actor(1), 3);
        queue(Pid.character(2), 3);
        queue(Pid.actor(2), 1);
        queue(Pid.actor(0), 3);
        queue(Pid.character(0), 5);

        engine.SortTurnQueue();

        assertEquals(List.of(Pid.character(2), Pid.actor(0), Pid.actor(1), Pid.character(0)), queuedPids());
        assertEquals(2, Party.pParty.activeCharacterIndex());
        assertTrue(engine.flags.has(TurnEngineFlag.TE_PLAYER_TURN));
        assertTrue(Actor.pActors.get(0).attributes.has(ActorAttribute.ACTOR_STAND_IN_QUEUE));
        assertEquals(Duration.fromTicks(2), Party.pParty.pCharacters[0].timeToRecovery);
    }

    @Test
    void stepCountsInitiativeDownUntilTheTopCanAct() {
        engine.turn_initiative = 100;
        queue(Pid.actor(0), 3);
        queue(Pid.actor(1), 7);

        engine.StepTurnQueue();

        assertEquals(97, engine.turn_initiative);
        assertEquals(0, engine.pQueue.get(0).actor_initiative);
        assertEquals(4, engine.pQueue.get(1).actor_initiative);
    }

    @Test
    void recoveringCharacterGoesDownTheQueue() {
        engine.turn_initiative = 100;
        Party.pParty.pTurnBasedCharacterRecoveryTimes[0] = Duration.fromTicks(100);
        queue(Pid.character(0), 0);
        queue(Pid.actor(0), 10);

        engine._406457(0);

        assertEquals(List.of(Pid.actor(0), Pid.character(0)), queuedPids());
        assertEquals(90, engine.turn_initiative);
        assertEquals(90, engine.pQueue.get(1).actor_initiative);
        assertEquals(new Duration(), Party.pParty.pTurnBasedCharacterRecoveryTimes[0]);
    }

    private void queue(Pid pid, int initiative) {
        TurnBased_QueueElem element = new TurnBased_QueueElem();
        element.uPackedID = pid;
        element.actor_initiative = initiative;
        engine.pQueue.add(element);
    }

    private List<Pid> queuedPids() {
        return engine.pQueue.stream().map(element -> element.uPackedID).toList();
    }
}
