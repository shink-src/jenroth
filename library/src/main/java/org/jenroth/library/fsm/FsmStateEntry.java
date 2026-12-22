package org.jenroth.library.fsm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FsmStateEntry {
    public String name;
    public FsmState state;
    public Map<String, List<FsmTransitionTarget>> transitions = new HashMap<>(); // Transition name -> targets.

    public FsmStateEntry(String name, FsmState state) {
        this.name = name;
        this.state = state;
    }

    public List<FsmTransitionTarget> addTransition(String transitionName) {
        return transitions.computeIfAbsent(transitionName, k -> new ArrayList<>());
    }
}
