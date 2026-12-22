package org.jenroth.engine.evt;

/**
 * What an instruction tells the interpreter to do next.
 */
public enum EvtFlowType {
    EVT_FLOW_NEXT, // Go on with the next step.
    EVT_FLOW_JUMP, // Go on with the step in {@code EvtFlow.target()}.
    EVT_FLOW_STOP, // End the event.
    EVT_FLOW_YIELD // The event pauses here, and the dialogue it opened resumes it at the next step if the player goes on.
}
