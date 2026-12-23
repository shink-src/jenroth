package org.jenroth.library.fsm;

import static org.jenroth.library.logger.Logger.mmErrorIn;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * Helper class used to build an Fsm in a more concise way.
 *
 * <p>Example:
 * <pre>
 * FsmBuilder builder = new FsmBuilder();
 * builder
 *     .state("MainMenu", new MainMenuState())
 *         .on("newGame").jumpTo("PartyCreation")
 *
 *     .state("PartyCreation", new PartyCreationState())
 *         .on("exitButton").exitFsm()
 *         .on("createParty").jumpTo("StartGame");
 * </pre>
 */
public final class FsmBuilder {
    private Map<String, FsmStateEntry> states = new HashMap<>();
    private FsmStateEntry latestState = null;
    private String latestOnTransition = "";

    public FsmBuilder state(String stateName, FsmState state) {
        latestOnTransition = "";
        latestState = new FsmStateEntry(stateName, state);
        states.putIfAbsent(stateName, latestState);
        return this;
    }

    public FsmBuilder on(String transitionName) {
        latestOnTransition = "";
        if (latestState == null) {
            mmErrorIn(Fsm.fsmLogCategory,
                    "Can't create a transition with name [{}]. No state has been setup in the FsmBuilder",
                    transitionName);
            assert false : "Can't create a transition without a declared state";
            return this;
        }

        if (latestState.transitions.containsKey(transitionName)) {
            mmErrorIn(Fsm.fsmLogCategory, "Can't create a transition with the same name [{}]. State [{}]",
                    transitionName, latestState.name);
            assert false : "Can't create a transition with the same name";
            return this;
        }

        latestState.addTransition(transitionName);
        latestOnTransition = transitionName;
        return this;
    }

    public FsmBuilder exitFsm() {
        return jumpTo(null, Fsm.exitState);
    }

    public FsmBuilder jumpTo(String targetState) {
        return jumpTo(null, targetState);
    }

    public FsmBuilder jumpTo(BooleanSupplier condition, String targetState) {
        if (latestState == null) {
            mmErrorIn(Fsm.fsmLogCategory,
                    "Can't add a target state to jumpTo. No state has been setup in the FsmBuilder. TargetState [{}]",
                    targetState);
            assert false : "Can't add a target state to jumpTo without a valid state.";
            return this;
        }

        if (latestOnTransition.isEmpty()) {
            mmErrorIn(Fsm.fsmLogCategory,
                    "Can't add a target state to jumpTo. No 'on' event has been defined yet. State [{}], "
                            + "TargetState [{}]",
                    latestState.name, targetState);
            assert false : "Can't add a target state to jumpTo without a valid event.";
            return this;
        }

        latestState.addTransition(latestOnTransition).add(new FsmTransitionTarget(targetState, condition));
        return this;
    }

    public Fsm build(String startStateName) {
        Fsm fsm = new Fsm(states, startStateName);
        states = new HashMap<>();
        latestOnTransition = "";
        return fsm;
    }
}
