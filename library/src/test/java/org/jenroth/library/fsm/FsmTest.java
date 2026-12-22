package org.jenroth.library.fsm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

public class FsmTest {
    private static final class MockFsmState implements FsmState {
        Supplier<FsmAction> onEnter = FsmAction::none;
        Supplier<FsmAction> onUpdate = FsmAction::none;
        int enterCount = 0;
        int updateCount = 0;
        int exitCount = 0;

        @Override
        public FsmAction enter() {
            enterCount++;
            return onEnter.get();
        }

        @Override
        public FsmAction update() {
            updateCount++;
            return onUpdate.get();
        }

        @Override
        public void exit() {
            exitCount++;
        }
    }

    private final Map<String, FsmStateEntry> _states = new HashMap<>();

    private void addState(String name, FsmState state) {
        addState(name, state, Map.of());
    }

    private void addState(String name, FsmState state, Map<String, List<FsmTransitionTarget>> transitions) {
        FsmStateEntry entry = new FsmStateEntry(name, state);
        entry.transitions = new HashMap<>(transitions);
        _states.put(name, entry);
    }

    private Fsm createFsm(String startingStateName) {
        return new Fsm(_states, startingStateName);
    }

    private static Map<String, List<FsmTransitionTarget>> next(String stateName) {
        return Map.of("next", List.of(new FsmTransitionTarget(stateName)));
    }

    @Test
    public void WrongStartingStateWithEmptyFsm() {
        assertThrows(Exception.class, () -> createFsm("InvalidState"));
    }

    @Test
    public void WrongStartingState() {
        addState("FirstState", new MockFsmState());
        addState("SecondState", new MockFsmState());
        addState("ThirdState", new MockFsmState());
        assertThrows(Exception.class, () -> createFsm("FourthState"));
    }

    @Test
    public void CallEnterOnStartingState() {
        MockFsmState state = new MockFsmState();
        addState("TestState", state);

        createFsm("TestState");
        assertEquals(1, state.enterCount);
    }

    @Test
    public void PassThroughTest() {
        MockFsmState state1 = new MockFsmState();
        MockFsmState state2 = new MockFsmState();
        MockFsmState state3 = new MockFsmState();
        state1.onEnter = () -> FsmAction.transition("next");
        state2.onEnter = () -> FsmAction.transition("next");
        state3.onEnter = () -> FsmAction.transition("next");

        addState("FirstState", state1, next("SecondState"));
        addState("SecondState", state2, next("ThirdState"));
        addState("ThirdState", state3, next(Fsm.exitState));

        Fsm fsm = createFsm("FirstState");
        assertTrue(fsm.hasReachedExitState());
        for (MockFsmState state : List.of(state1, state2, state3)) {
            assertEquals(1, state.enterCount);
            assertEquals(1, state.exitCount);
        }
    }

    @Test
    public void TransitionAfterTwoUpdateCalls() {
        MockFsmState state1 = new MockFsmState();
        MockFsmState state2 = new MockFsmState();
        state1.onUpdate = () -> state1.updateCount <= 1 ? FsmAction.none() : FsmAction.transition("next");
        state2.onEnter = () -> FsmAction.transition("next");

        addState("FirstState", state1, next("SecondState"));
        addState("SecondState", state2, next(Fsm.exitState));

        Fsm fsm = createFsm("FirstState");
        assertFalse(fsm.hasReachedExitState());
        fsm.update();
        assertFalse(fsm.hasReachedExitState());
        fsm.update();
        assertTrue(fsm.hasReachedExitState());

        assertEquals(1, state1.enterCount);
        assertEquals(1, state1.exitCount);
        assertEquals(2, state1.updateCount);
        assertEquals(1, state2.enterCount);
        assertEquals(1, state2.exitCount);
        assertEquals(0, state2.updateCount);
    }

    @Test
    public void WrongTransitionName() {
        MockFsmState state1 = new MockFsmState();
        state1.onUpdate = () -> FsmAction.transition("wrongTransition");
        addState("FirstState", state1, next(Fsm.exitState));

        Fsm fsm = createFsm("FirstState");
        assertThrows(Exception.class, fsm::update);
        assertEquals(1, state1.enterCount);
        assertEquals(1, state1.updateCount);
    }

    @Test
    public void WrongTargetStateTransition() {
        MockFsmState state1 = new MockFsmState();
        state1.onUpdate = () -> FsmAction.transition("next");
        addState("FirstState", state1, next("WrongState"));

        Fsm fsm = createFsm("FirstState");
        assertThrows(Exception.class, fsm::update);
        assertEquals(1, state1.enterCount);
        assertEquals(1, state1.updateCount);
    }
}
