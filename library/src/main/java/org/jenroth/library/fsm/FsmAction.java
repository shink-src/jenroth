package org.jenroth.library.fsm;

public final class FsmAction {
    private static final FsmAction NONE = new FsmAction("");

    private final String _transitionName;

    private FsmAction(String transitionName) {
        _transitionName = transitionName;
    }

    public static FsmAction none() {
        return NONE;
    }

    public static FsmAction transition(String transitionName) {
        return new FsmAction(transitionName);
    }

    public boolean isTransition() {
        return !_transitionName.isEmpty();
    }

    public String transitionName() {
        assert isTransition();
        return _transitionName;
    }
}
