package org.jenroth.engine.turnengine;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.Pid;

public class TurnBased_QueueElem {
    public Pid uPackedID = new Pid();
    public int actor_initiative = 0; // act first who have less
    public Duration uActionLength = new Duration();
    public TurnEngineAiAction AI_action_type = TurnEngineAiAction.TE_AI_STAND;

    public TurnBased_QueueElem copy() {
        TurnBased_QueueElem result = new TurnBased_QueueElem();
        result.uPackedID = uPackedID;
        result.actor_initiative = actor_initiative;
        result.uActionLength = uActionLength;
        result.AI_action_type = AI_action_type;
        return result;
    }
}
