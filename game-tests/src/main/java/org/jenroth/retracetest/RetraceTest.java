package org.jenroth.retracetest;

import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.components.trace.EngineTracePlaybackFlag.TRACE_PLAYBACK_SKIP_RANDOM_CHECKS;
import static org.jenroth.engine.components.trace.EngineTracePlaybackFlag.TRACE_PLAYBACK_SKIP_STATE_CHECKS;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.jenroth.core.trace.EventTrace;
import org.jenroth.engine.components.control.EngineController;
import org.jenroth.engine.components.trace.EngineTraceRecorder;
import org.jenroth.engine.components.trace.EngineTraceRecording;
import org.jenroth.engine.components.trace.EngineTraceSimplePlayer;
import org.jenroth.engine.components.trace.EngineTraceStateAccessor;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.utility.Flags;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

/**
 * One test per trace in the test data folder, checking that retracing a trace doesn't change it. The tests run on the
 * control thread of a running game, see {@code RetraceTestMain}.
 */
public final class RetraceTest {
    private static EngineController globalEngineController = null;
    private static PlatformApplication globalApplication = null;
    private static List<OePath> globalTracePaths = null;

    static void init(EngineController game, PlatformApplication application, List<OePath> tracePaths) {
        assert globalEngineController == null && globalApplication == null;
        assert game != null && application != null;

        globalEngineController = game;
        globalApplication = application;
        globalTracePaths = tracePaths;
    }

    static void shutdown() {
        globalEngineController = null;
        globalApplication = null;
        globalTracePaths = null;
    }

    /**
     * @param testPath                      Test data folder.
     * @param filter                        Regex that trace names must contain, or {@code null}.
     * @return                              Traces in the folder, sorted by name.
     */
    static List<OePath> findTraces(OePath testPath, String filter) {
        Pattern pattern = filter == null ? null : Pattern.compile(filter);
        List<OePath> result = new ArrayList<>();
        for (DirectoryEntry entry : Fs.ls(testPath))
            if (entry.name().endsWith(".json") && (pattern == null || pattern.matcher(entry.name()).find()))
                result.add(testPath.resolve(entry.name()));
        result.sort(Comparator.naturalOrder());
        return result;
    }

    @TestFactory
    List<DynamicTest> traces() {
        assumeTrue(globalEngineController != null, "Retrace tests need a running game, see RetraceTestMain");

        return globalTracePaths.stream()
                .map(path -> dynamicTest(path.stem(), () -> retrace(path)))
                .toList();
    }

    private static void retrace(OePath tracePath) {
        OePath savePath = tracePath.withExtension(".mm7");
        Blob oldTraceBlob = Blob.fromFile(tracePath);
        Blob oldSaveBlob = Blob.fromFile(savePath);

        EventTrace oldTrace = EventTrace.fromJsonBlob(oldTraceBlob, globalApplication.window());

        EngineTraceSimplePlayer player = globalApplication.component(EngineTraceSimplePlayer.class);
        EngineTraceRecorder recorder = globalApplication.component(EngineTraceRecorder.class);

        EngineTraceStateAccessor.prepareForPlayback(engine.config, oldTrace.header.config);
        recorder.startRecording(globalEngineController, oldSaveBlob);
        engine.config.graphics.FPSLimit.setValue(0);
        player.playTrace(globalEngineController, oldTrace.events, tracePath.displayString(),
                Flags.of(TRACE_PLAYBACK_SKIP_RANDOM_CHECKS, TRACE_PLAYBACK_SKIP_STATE_CHECKS));
        EngineTraceRecording recording = recorder.finishRecording(globalEngineController);

        String oldTraceJson = EventTrace.normalizeJson(oldTraceBlob.str());
        String newTraceJson = EventTrace.normalizeJson(recording.trace().str());
        if (!oldTraceJson.equals(newTraceJson)) {
            printTraceDiff(newTraceJson, oldTraceJson);
            fail("Trace '" + tracePath.displayString() + "' is not in canonical representation.");
        }
    }

    private static void printTraceDiff(String current, String canonical) {
        assert !canonical.equals(current);

        List<String> canonicalLines = canonical.lines().toList();
        List<String> currentLines = current.lines().toList();

        int mismatch = 0;
        while (mismatch < Math.min(canonicalLines.size(), currentLines.size())
                && canonicalLines.get(mismatch).equals(currentLines.get(mismatch)))
            mismatch++;

        System.err.println("Canonical:");
        printLines(canonicalLines, mismatch + 1, 4); // Lines are 1-indexed.
        System.err.println("Current:");
        printLines(currentLines, mismatch + 1, 4);
    }

    private static void printLines(List<String> lines, int line, int delta) {
        for (int i = Math.max(0, line - delta); i < Math.min(lines.size(), line + delta + 1); i++)
            System.err.printf("%5d: %s%n", i + 1, lines.get(i));
    }
}
