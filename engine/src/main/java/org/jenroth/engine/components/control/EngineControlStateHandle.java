package org.jenroth.engine.components.control;

/**
 * One thread's hold on the {@link EngineControlState}. Creating a handle locks the state, and the state is only
 * accessible to the thread that holds the handle. Closing the handle passes execution to the other side for good.
 */
public final class EngineControlStateHandle implements AutoCloseable {
    private final EngineControlSide _side;
    private final EngineControlState _state;

    public EngineControlStateHandle(EngineControlSide side, EngineControlState state) {
        assert state != null;
        _side = side;
        _state = state;
        _state.mutex.lock();
    }

    public EngineControlState get() {
        assert _state.mutex.isHeldByCurrentThread();
        return _state;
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
        _state.mutex.unlock();
    }

    private void yieldExecutionInternal(boolean wait) {
        assert _state.mutex.isHeldByCurrentThread();

        _state.currentSide = otherSide();
        _state.wakeEvents.get(otherSide()).signalAll();

        if (wait) {
            while (_state.currentSide != _side)
                _state.wakeEvents.get(_side).awaitUninterruptibly();
        }
    }

    private EngineControlSide otherSide() {
        return _side == EngineControlSide.SIDE_GAME ? EngineControlSide.SIDE_CONTROL : EngineControlSide.SIDE_GAME;
    }
}
