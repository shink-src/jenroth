package org.jenroth.application.gamestates;

import org.jenroth.library.fsm.FsmAction;
import org.jenroth.library.fsm.FsmState;

public final class StartState implements FsmState {
    @Override
    public FsmAction enter() {
        return FsmAction.transition("proceed");
    }

    @Override
    public FsmAction update() {
        return FsmAction.none();
    }

    @Override
    public void exit() {}
}
