package org.jenroth.library.fsm;

public final class FsmAction {
    private static final FsmAction NONE = new FsmAction("");

    private final String transitionName;

    private FsmAction(String transitionName) {
        this.transitionName = transitionName;
    }

    public static FsmAction none() {
        return NONE;
    }

    public static FsmAction transition(String transitionName) {
        return new FsmAction(transitionName);
    }

    public boolean isTransition() {
        return !transitionName.isEmpty();
    }

    public String transitionName() {
        assert isTransition();
        return transitionName;
    }
}
