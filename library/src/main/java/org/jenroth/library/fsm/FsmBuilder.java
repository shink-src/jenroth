package org.jenroth.library.fsm;

import static org.jenroth.library.logger.Logger.MM_ERROR_IN;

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
    private Map<String, FsmStateEntry> _states = new HashMap<>();
    private FsmStateEntry _latestState = null;
    private String _latestOnTransition = "";

    public FsmBuilder state(String stateName, FsmState state) {
        _latestOnTransition = "";
        _latestState = new FsmStateEntry(stateName, state);
        _states.putIfAbsent(stateName, _latestState);
        return this;
    }

    public FsmBuilder on(String transitionName) {
        _latestOnTransition = "";
        if (_latestState == null) {
            MM_ERROR_IN(Fsm.fsmLogCategory,
                    "Can't create a transition with name [{}]. No state has been setup in the FsmBuilder",
                    transitionName);
            assert false : "Can't create a transition without a declared state";
            return this;
        }

        if (_latestState.transitions.containsKey(transitionName)) {
            MM_ERROR_IN(Fsm.fsmLogCategory, "Can't create a transition with the same name [{}]. State [{}]",
                    transitionName, _latestState.name);
            assert false : "Can't create a transition with the same name";
            return this;
        }

        _latestState.addTransition(transitionName);
        _latestOnTransition = transitionName;
        return this;
    }

    public FsmBuilder exitFsm() {
        return jumpTo(null, Fsm.exitState);
    }

    public FsmBuilder jumpTo(String targetState) {
        return jumpTo(null, targetState);
    }

    public FsmBuilder jumpTo(BooleanSupplier condition, String targetState) {
        if (_latestState == null) {
            MM_ERROR_IN(Fsm.fsmLogCategory,
                    "Can't add a target state to jumpTo. No state has been setup in the FsmBuilder. TargetState [{}]",
                    targetState);
            assert false : "Can't add a target state to jumpTo without a valid state.";
            return this;
        }

        if (_latestOnTransition.isEmpty()) {
            MM_ERROR_IN(Fsm.fsmLogCategory,
                    "Can't add a target state to jumpTo. No 'on' event has been defined yet. State [{}], "
                            + "TargetState [{}]",
                    _latestState.name, targetState);
            assert false : "Can't add a target state to jumpTo without a valid event.";
            return this;
        }

        _latestState.addTransition(_latestOnTransition).add(new FsmTransitionTarget(targetState, condition));
        return this;
    }

    public Fsm build(String startStateName) {
        Fsm fsm = new Fsm(_states, startStateName);
        _states = new HashMap<>();
        _latestOnTransition = "";
        return fsm;
    }
}
