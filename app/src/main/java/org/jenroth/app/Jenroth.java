package org.jenroth.app;

import static org.jenroth.engine.components.trace.EngineTracePlaybackFlag.TRACE_PLAYBACK_SKIP_RANDOM_CHECKS;
import static org.jenroth.engine.components.trace.EngineTracePlaybackFlag.TRACE_PLAYBACK_SKIP_STATE_CHECKS;

import java.io.IOException;

import org.jenroth.application.startup.GameStarter;
import org.jenroth.core.trace.EventTrace;
import org.jenroth.engine.components.trace.EngineTracePlaybackFlag;
import org.jenroth.engine.components.trace.EngineTracePlayer;
import org.jenroth.engine.components.trace.EngineTraceRecorder;
import org.jenroth.engine.components.trace.EngineTraceRecording;
import org.jenroth.engine.components.trace.EngineTraceSimplePlayer;
import org.jenroth.engine.components.trace.EngineTraceStateAccessor;
import org.jenroth.library.stacktrace.StackTraceOnCrash;
import org.jenroth.utility.Flags;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.FileOutputStream;
import org.jenroth.utility.system.OePath;

public final class Jenroth {
    private Jenroth() {}

    public static void main(String[] args) {
        int result = jenrothMain(args);

        if (result != 0 && OePath.IS_WINDOWS)
            waitForAnyKey();

        System.exit(result);
    }

    static int jenrothMain(String[] args) {
        try {
            if (OePath.IS_WINDOWS)
                new StackTraceOnCrash(Jenroth::waitForAnyKey);
            else
                new StackTraceOnCrash();

            JenrothOptions options = JenrothOptions.parse(args);
            if (options.helpPrinted)
                return 1;

            return switch (options.subcommand) {
                case SUBCOMMAND_GAME -> runJenroth(options);
                case SUBCOMMAND_PLAY -> runPlay(options);
                case SUBCOMMAND_RETRACE -> runRetrace(options);
            };
        } catch (RuntimeException e) {
            System.err.println(e.getMessage() != null ? e.getMessage() : e);
            return 1;
        }
    }

    private static int runRetrace(JenrothOptions options) {
        try (GameStarter starter = new GameStarter(options)) {
            starter.runInstrumented(game -> {
                EngineTraceSimplePlayer player = starter.application().component(EngineTraceSimplePlayer.class);
                EngineTraceRecorder recorder = starter.application().component(EngineTraceRecorder.class);

                for (OePath tracePath : options.retrace.traces) {
                    System.err.println("Retracing '" + tracePath.displayString() + "'...");
                    long startTime = System.nanoTime();

                    OePath savePath = tracePath.withExtension(".mm7");
                    Blob oldTraceBlob = Blob.fromFile(tracePath);
                    Blob oldSaveBlob = Blob.fromFile(savePath);

                    EventTrace oldTrace = EventTrace.fromJsonBlob(oldTraceBlob, starter.application().window());

                    EngineTraceStateAccessor.prepareForPlayback(starter.config(), oldTrace.header.config);
                    recorder.startRecording(game, oldSaveBlob);
                    starter.config().graphics.FPSLimit.setValue(0);
                    player.playTrace(game, oldTrace.events, tracePath.displayString(), playbackFlags());
                    EngineTraceRecording recording = recorder.finishRecording(game);

                    System.err.println("Retraced in " + (System.nanoTime() - startTime) / 1_000_000 + "ms.");

                    String oldTraceJson = EventTrace.normalizeJson(oldTraceBlob.str());
                    String newTraceJson = EventTrace.normalizeJson(recording.trace().str());
                    if (!oldTraceJson.equals(newTraceJson)) {
                        try (FileOutputStream stream = new FileOutputStream(tracePath)) {
                            stream.write(recording.trace());
                        }
                    }
                }
            });
        }

        return 0;
    }

    private static int runPlay(JenrothOptions options) {
        try (GameStarter starter = new GameStarter(options)) {
            starter.runInstrumented(game -> {
                EngineTracePlayer player = starter.application().component(EngineTracePlayer.class);

                for (OePath tracePath : options.play.traces) {
                    System.err.println("Playing back '" + tracePath.displayString() + "'...");

                    OePath savePath = tracePath.withExtension(".mm7");

                    EngineTraceRecording recording =
                            new EngineTraceRecording(Blob.fromFile(savePath), Blob.fromFile(tracePath));

                    player.playTrace(game, recording, playbackFlags(), () -> {
                        int frameTimeMs = starter.config().debug.TraceFrameTimeMs.value();
                        int fps = (int) (options.play.speed * 1000 / frameTimeMs);
                        starter.config().graphics.FPSLimit.setValue(Math.max(1, fps));
                    });
                }
            });
        }

        return 0;
    }

    private static int runJenroth(JenrothOptions options) {
        try (GameStarter starter = new GameStarter(options)) {
            starter.run();
        }

        return 0;
    }

    private static Flags<EngineTracePlaybackFlag> playbackFlags() {
        return Flags.of(TRACE_PLAYBACK_SKIP_RANDOM_CHECKS, TRACE_PLAYBACK_SKIP_STATE_CHECKS);
    }

    private static void waitForAnyKey() {
        System.out.print("[Press any key to close this window]");
        System.out.flush();
        try {
            System.in.read();
        } catch (IOException e) {
            // The process is exiting anyway.
        }
    }
}
