package org.jenroth.library.fsm;

import java.util.function.BooleanSupplier;

/** A jump target of a transition, taken if the condition is null or evaluates to true. */
public record FsmTransitionTarget(String stateName, BooleanSupplier condition) {
    public FsmTransitionTarget(String stateName) {
        this(stateName, null);
    }
}
