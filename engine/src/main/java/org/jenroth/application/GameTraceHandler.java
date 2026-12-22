package org.jenroth.application;

import static org.jenroth.engine.resources.EngineFileSystem.ufs;
import static org.jenroth.library.logger.Logger.MM_INFO;

import java.util.List;

import org.jenroth.engine.components.control.EngineControlComponent;
import org.jenroth.engine.components.trace.EngineTraceRecorder;
import org.jenroth.engine.components.trace.EngineTraceRecording;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.PlatformModifier;
import org.jenroth.library.platform.application.PlatformApplicationAware;
import org.jenroth.library.platform.filters.PlatformEventFilter;
import org.jenroth.library.serialization.Serialization;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.system.DirectoryEntry;

// TODO(captainurist): tbh we just need a hotkey system instead of this monstrosity.
/**
 * Event filter that reacts to start/stop recording hotkey and calls into event tracer to start/stop recording.
 *
 * <p>Note that this event filter should be installed last (or at least after the {@code EventTracer}), so that the
 * start/stop keystrokes don't end up being recorded. Technically there's nothing wrong with recording them, but
 * there's little point in doing so.
 */
public class GameTraceHandler implements PlatformEventFilter, PlatformApplicationAware {
    private final Installation _installation = new Installation();
    private boolean _waitingForKeyRelease = false;

    @Override
    public List<PlatformEventType> eventTypes() {
        return List.of(PlatformEventType.EVENT_KEY_PRESS, PlatformEventType.EVENT_KEY_RELEASE);
    }

    @Override
    public boolean keyPressEvent(PlatformKeyEvent event) {
        if (isTriggerKey(event) && _waitingForKeyRelease) {
            if (event.isAutoRepeat) {
                return true; // Ignore auto-repeats
            } else {
                _waitingForKeyRelease = false; // Looks like we've missed the key release.
            }
        }

        if (isTriggerKeySequence(event)) {
            _waitingForKeyRelease = true;

            component(EngineControlComponent.class).runControlRoutine(game -> {
                EngineTraceRecorder tracer = component(EngineTraceRecorder.class);
                if (tracer.isRecording()) {
                    EngineTraceRecording recording = tracer.finishRecording(game);

                    int index = nextTraceIndex(ufs.ls(""));
                    String tracePath = String.format("trace%05d.json", index);
                    String savePath = String.format("trace%05d.mm7", index);

                    ufs.write(tracePath, recording.trace());
                    ufs.write(savePath, recording.save());
                    MM_INFO("Trace saved to {} and {}", ufs.displayPath(tracePath), ufs.displayPath(savePath));
                } else {
                    tracer.startRecording(game, new Blob());
                }
            });
            return true;
        }

        return false;
    }

    @Override
    public boolean keyReleaseEvent(PlatformKeyEvent event) {
        if (isTriggerKey(event) && _waitingForKeyRelease) {
            _waitingForKeyRelease = false;

            // We didn't pass the key press down, so don't pass the key release down either, even if it was released
            // after the mods, and thus isTriggerKeySequence(event) is false at this point.
            return true;
        }

        return false;
    }

    @Override
    public Installation platformInstallation() {
        return _installation;
    }

    /**
     * @param entries                       Contents of the user folder.
     * @return                              Number one past the highest existing {@code traceNNNNN} file, so that a
     *                                      fresh trace always sorts last.
     */
    static int nextTraceIndex(List<DirectoryEntry> entries) {
        int maxIndex = 0;
        for (DirectoryEntry entry : entries) {
            String name = entry.name();
            if (name.startsWith("trace")) {
                String digits = name.substring(5, Math.min(10, name.length()));
                maxIndex = Math.max(maxIndex, Serialization.tryDeserialize(Integer.class, digits).orElse(0));
            }
        }
        return maxIndex + 1;
    }

    private boolean isTriggerKey(PlatformKeyEvent event) {
        return event.key == PlatformKey.KEY_R;
    }

    private boolean isTriggerKeySequence(PlatformKeyEvent event) {
        return event.key == PlatformKey.KEY_R
                && event.mods.has(PlatformModifier.MOD_CTRL) && event.mods.has(PlatformModifier.MOD_SHIFT);
    }
}
