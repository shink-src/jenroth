package org.jenroth.engine.evt;

import static org.jenroth.engine.evt.EvtFlowType.EVT_FLOW_NEXT;

/**
 * Where an event goes after one of its instructions ran.
 *
 * @param type                              What to do next.
 * @param target                            Step to go on with, for {@code EVT_FLOW_JUMP}.
 */
public record EvtFlow(EvtFlowType type, int target) {
    public EvtFlow() {
        this(EVT_FLOW_NEXT, 0);
    }

    public EvtFlow(EvtFlowType type) {
        this(type, 0);
    }
}
