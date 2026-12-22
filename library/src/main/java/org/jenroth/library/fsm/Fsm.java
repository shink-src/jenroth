package org.jenroth.library.fsm;

import java.util.List;
import java.util.Map;

import org.jenroth.library.logger.LogCategory;
import org.jenroth.library.platform.PlatformEvent;
import org.jenroth.utility.OeException;

public final class Fsm implements FsmEventHandler, AutoCloseable {
    /**
     * Global string used to specify the state used to exit from the Fsm.
     * When the Fsm jumps to this state, {@link #hasReachedExitState} will return true.
     */
    public static final String exitState = "_Exit";

    public static final LogCategory fsmLogCategory = new LogCategory("Fsm");

    private final Map<String, FsmStateEntry> _states;
    private FsmStateEntry _currentState = null;
    private boolean _hasReachedExitState = false;

    /**
     * @param states                        States by name, the Fsm takes ownership of them.
     * @param startStateName                Name of the state to enter right away.
     */
    public Fsm(Map<String, FsmStateEntry> states, String startStateName) {
        _states = states;
        goToState(startStateName);
    }

    /** Updates the current state of the Fsm and executes any transition. */
    public void update() {
        if (_hasReachedExitState)
            return;

        FsmAction action = _currentState.state.update();
        performAction(action);
    }

    /** @return                             Whether the Fsm has reached its internal {@link #exitState}. */
    public boolean hasReachedExitState() {
        return _hasReachedExitState;
    }

    @Override
    public boolean event(PlatformEvent event) {
        if (_currentState != null)
            return _currentState.state.event(event);
        return false;
    }

    @Override
    public void close() {
        for (FsmStateEntry entry : _states.values()) {
            if (entry.state instanceof AutoCloseable closeable) {
                try {
                    closeable.close();
                } catch (RuntimeException e) {
                    throw e;
                } catch (Exception e) {
                    throw new OeException("Failed to destroy state [{}]: {}", entry.name, e.getMessage());
                }
            }
        }
        _states.clear();
        _currentState = null;
    }

    private void goToState(String stateName) {
        FsmStateEntry nextState = _states.get(stateName);
        if (nextState == null)
            throw new OeException("Cannot jump to state [{}]. The state does not exist.", stateName);

        if (_currentState != null)
            _currentState.state.exit();
        _currentState = nextState;
        FsmAction action = _currentState.state.enter();
        performAction(action);
    }

    private void performAction(FsmAction action) {
        if (action.isTransition())
            executeTransition(action.transitionName());
    }

    private void executeTransition(String transition) {
        // Look for the correct transition
        List<FsmTransitionTarget> targets = _currentState.transitions.get(transition);
        if (targets == null)
            throw new OeException("Cannot execute transition from state [{}]. Transition [{}] does not exist.",
                    _currentState.name, transition);

        // Check if there's at least one transition condition that evaluates to true
        FsmTransitionTarget transitionTarget = null;
        for (FsmTransitionTarget target : targets) {
            if (target.condition() == null || target.condition().getAsBoolean()) {
                transitionTarget = target;
                break;
            }
        }
        if (transitionTarget == null)
            throw new OeException("Cannot execute transition [{}] from state [{}]. No condition evaluated to true",
                    transition, _currentState.name);

        _hasReachedExitState = transitionTarget.stateName().equals(exitState);
        if (_hasReachedExitState) {
            _currentState.state.exit();
            return;
        }

        goToState(transitionTarget.stateName());
    }
}
