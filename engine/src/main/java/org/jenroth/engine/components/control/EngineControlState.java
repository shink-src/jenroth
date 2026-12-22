package org.jenroth.engine.components.control;

import java.util.ArrayDeque;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;

import org.jenroth.library.platform.PlatformEvent;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public class EngineControlState {
    // Main thread -> control thread communication.

    /**
     * Queue of control routines to run, these are added from the main thread and are consumed and run in the control
     * thread. Routines are removed from the queue only once they're finished.
     */
    public final ArrayDeque<Consumer<EngineController>> controlRoutineQueue = new ArrayDeque<>();

    /**
     * Flag denoting that {@code EngineControlComponent} is being removed and it's time to terminate the control thread.
     * It is set from the main thread.
     */
    public boolean terminating = false;

    /**
     * Thrown from {@link EngineController#tick} to quickly leave the control routine on termination. Intentionally an
     * {@link Error}, so that {@code catch (Exception e)} doesn't swallow it.
     */
    public static final class TerminationException extends Error {
        private static final long serialVersionUID = 1L;
    }

    // Control thread -> main thread communication.

    /** Posted events, these are added from the control thread and are then consumed in the main thread. */
    public final ArrayDeque<PlatformEvent> postedEvents = new ArrayDeque<>();

    /**
     * A way to run some code in the main thread without really leaving the control routine. If this is non-null,
     * yielding execution from the control thread will run it without proceeding to the next frame, and then switch
     * right back into the control thread. It is set in the control thread and cleared in the main thread.
     *
     * <p>Exception propagation from the control thread to the main thread is done with a game routine.
     */
    public Runnable gameRoutine;

    // Synchronization primitives.

    /** Which thread is currently active. */
    public EngineControlSide currentSide = EngineControlSide.SIDE_GAME;

    /**
     * This lock protects everything. Game thread and control thread can run ONLY after locking it, and thus cannot run
     * in parallel.
     */
    public final ReentrantLock mutex = new ReentrantLock();

    /** Conditions to wake up control and game threads. */
    public final IndexedArray<EngineControlSide, Condition> wakeEvents = IndexedArray.filled(
            Segment.of(EngineControlSide.SIDE_GAME, EngineControlSide.SIDE_CONTROL), mutex::newCondition);
}
