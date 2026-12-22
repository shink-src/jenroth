package org.jenroth.engine.components.control;

import java.util.function.Consumer;

import org.jenroth.library.platform.PlatformEventHandler;
import org.jenroth.library.platform.PlatformEventLoop;
import org.jenroth.library.platform.PlatformOpenGLContext;
import org.jenroth.library.platform.application.PlatformApplicationAware;
import org.jenroth.library.platform.proxy.ProxyBase;
import org.jenroth.library.platform.proxy.ProxyEventLoop;
import org.jenroth.library.platform.proxy.ProxyOpenGLContext;

/**
 * This component exposes a coroutine-like API that makes it possible to control the game by passing in synthetic
 * platform events.
 *
 * <p>The implementation just uses a separate thread that runs a control routine, and the execution can switch between
 * threads from inside the {@code swapBuffers} call. This effectively means that the control routine runs in between
 * game frames.
 *
 * <p>If the control component is removed while the control routine is still running, the control routine will be
 * terminated by throwing an {@link Error} from inside {@link EngineController}. If you catch {@link Throwable} inside
 * the control routine then this won't work.
 *
 * <p>The component has to be installed and removed on the thread that created it.
 *
 * @see EngineController
 */
public class EngineControlComponent implements ProxyOpenGLContext, ProxyEventLoop, PlatformApplicationAware,
                                               AutoCloseable {
    private final ProxyBase<PlatformOpenGLContext> _openGLContextProxy = new ProxyBase<>();
    private final ProxyBase<PlatformEventLoop> _eventLoopProxy = new ProxyBase<>();
    private final Installation _installation = new Installation();
    private final EngineControlState _unsafeState = new EngineControlState();
    private final EngineControlStateHandle _state =
            new EngineControlStateHandle(EngineControlSide.SIDE_GAME, _unsafeState);
    private final PlatformEventHandler _emptyHandler = new PlatformEventHandler();
    private final Thread _controlThread;

    public EngineControlComponent() {
        _controlThread = Thread.ofPlatform()
                .name("EngineControl")
                .daemon()
                .start(() -> controlThread(_unsafeState));
    }

    /**
     * Schedules a control routine for execution. It will be started in a control thread from inside the next
     * {@code swapBuffers} call. All spontaneous (OS-generated) events will be blocked while the control routine is
     * running.
     *
     * <p>If another control routine is already running, the passed routine will be added to the queue.
     *
     * <p>Don't call this function from a control thread, just call the control routine directly.
     *
     * <p>Note that it's up to the user to set up a notification for when the control routine has finished.
     *
     * @param routine                       Control routine to schedule.
     */
    public void runControlRoutine(Consumer<EngineController> routine) {
        assert Thread.currentThread() != _controlThread;

        _state.get().controlRoutineQueue.add(routine);
    }

    /**
     * @return                              Whether there is a control routine running or queued.
     */
    public boolean hasControlRoutine() {
        return !_state.get().controlRoutineQueue.isEmpty();
    }

    @Override
    public ProxyBase<PlatformOpenGLContext> openGLContextProxy() {
        return _openGLContextProxy;
    }

    @Override
    public ProxyBase<PlatformEventLoop> eventLoopProxy() {
        return _eventLoopProxy;
    }

    @Override
    public Installation platformInstallation() {
        return _installation;
    }

    @Override
    public void exec(PlatformEventHandler eventHandler) {
        if (!hasControlRoutine()) {
            assert _state.get().postedEvents.isEmpty();
            ProxyEventLoop.super.exec(eventHandler);
        } else {
            processSyntheticEvents(eventHandler);
            ProxyEventLoop.super.exec(_emptyHandler);
        }
    }

    @Override
    public void processMessages(PlatformEventHandler eventHandler) {
        if (!hasControlRoutine()) {
            assert _state.get().postedEvents.isEmpty();
            ProxyEventLoop.super.processMessages(eventHandler);
        } else {
            processSyntheticEvents(eventHandler);
            ProxyEventLoop.super.processMessages(_emptyHandler);
        }
    }

    @Override
    public void waitForMessages() {
        if (!hasControlRoutine()) {
            assert _state.get().postedEvents.isEmpty();
            ProxyEventLoop.super.waitForMessages();
        }
        // Otherwise don't hang up in this function while a control routine is running.
    }

    @Override
    public void swapBuffers() {
        // Not tail calling here for a reason - the control routine should run AFTER all the proxies are done.
        ProxyOpenGLContext.super.swapBuffers();

        if (hasControlRoutine()) {
            while (true) {
                _state.yieldExecution();

                Runnable gameRoutine = _state.get().gameRoutine;
                if (gameRoutine == null)
                    break;
                _state.get().gameRoutine = null;
                gameRoutine.run(); // This can throw.
            }
        }
    }

    @Override
    public void removeNotify() {
        _state.get().terminating = true;
        _state.yieldExecution();
        joinControlThread();
    }

    @Override
    public void close() {
        assert application() == null; // Should be uninstalled.
        assert !_controlThread.isAlive();

        _state.close();
    }

    private static void controlThread(EngineControlState unsafeState) {
        try (EngineControlStateHandle state = new EngineControlStateHandle(EngineControlSide.SIDE_CONTROL,
                                                                           unsafeState)) {
            EngineController controller = new EngineController(state);

            while (true) {
                while (state.get().controlRoutineQueue.isEmpty() && !state.get().terminating)
                    state.yieldExecution();

                if (state.get().terminating)
                    return;

                try {
                    // Routines queued from inside this call go to the back of the queue.
                    state.get().controlRoutineQueue.element().accept(controller);

                    // Let the game consume all posted events before dropping the current control routine. Note that
                    // it's important to do this inside a try block as tick() throws.
                    if (!state.get().postedEvents.isEmpty())
                        controller.tick();
                    assert state.get().postedEvents.isEmpty(); // The main thread processes all events each tick.
                } catch (EngineControlState.TerminationException e) {
                    return;
                } catch (Throwable e) {
                    state.get().gameRoutine = () -> rethrow(e);
                    state.yieldExecution();
                }

                state.get().controlRoutineQueue.remove();
            }
        }
    }

    private static void rethrow(Throwable exception) {
        if (exception instanceof RuntimeException runtimeException)
            throw runtimeException;
        if (exception instanceof Error error)
            throw error;
        throw new AssertionError(exception); // Control routines can't throw checked exceptions.
    }

    private void processSyntheticEvents(PlatformEventHandler eventHandler) {
        while (!_state.get().postedEvents.isEmpty())
            eventHandler.event(_state.get().postedEvents.remove());
    }

    private void joinControlThread() {
        boolean interrupted = false;
        while (true) {
            try {
                _controlThread.join();
                break;
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        if (interrupted)
            Thread.currentThread().interrupt();
    }
}
