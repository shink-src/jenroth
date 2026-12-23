package org.jenroth.engine.components.control;

/**
 * One thread's hold on the {@link EngineControlState}. Creating a handle locks the state, and the state is only
 * accessible to the thread that holds the handle. Closing the handle passes execution to the other side for good.
 */
public final class EngineControlStateHandle implements AutoCloseable {
    private final EngineControlSide side;
    private final EngineControlState state;

    public EngineControlStateHandle(EngineControlSide side, EngineControlState state) {
        assert state != null;
        this.side = side;
        this.state = state;
        this.state.mutex.lock();
    }

    public EngineControlState get() {
        assert state.mutex.isHeldByCurrentThread();
        return state;
    }

    /**
     * Passes execution to the other side, and returns once it is passed back.
     */
    public void yieldExecution() {
        yieldExecutionInternal(true);
    }

    @Override
    public void close() {
        yieldExecutionInternal(false);
        state.mutex.unlock();
    }

    private void yieldExecutionInternal(boolean wait) {
        assert state.mutex.isHeldByCurrentThread();

        state.currentSide = otherSide();
        state.wakeEvents.get(otherSide()).signalAll();

        if (wait) {
            while (state.currentSide != side)
                state.wakeEvents.get(side).awaitUninterruptibly();
        }
    }

    private EngineControlSide otherSide() {
        return side == EngineControlSide.SIDE_GAME ? EngineControlSide.SIDE_CONTROL : EngineControlSide.SIDE_GAME;
    }
}
