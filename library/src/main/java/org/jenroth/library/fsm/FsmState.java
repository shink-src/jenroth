package org.jenroth.library.fsm;

/**
 * Implement this interface to create a new State that can be added to an Fsm.
 * FsmState extends FsmEventHandler, enabling reaction to platform application events (such as input, window events,
 * etc.) by overriding the appropriate functions. A state that is {@link AutoCloseable} is closed together with its Fsm.
 */
public interface FsmState extends FsmEventHandler {
    /** Called during each {@link Fsm#update} iteration if this state is the current state in the Fsm. */
    FsmAction update();

    /** Invoked within {@link Fsm#update} when transitioning to this state as the new current state. */
    FsmAction enter();

    /** Invoked within {@link Fsm#update} when this state is replaced by a new current state. */
    void exit();
}
