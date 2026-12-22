package org.jenroth.core.trace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.jenroth.library.platform.PlatformEvent;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformModifier;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.library.platform.PlatformWindow;
import org.jenroth.utility.Flags;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;

class EventTraceTest {
    private static List<Path> traces() throws IOException {
        Path data = Path.of("..", "test", "Data");
        try (Stream<Path> files = Files.list(data)) {
            return files.filter(path -> path.toString().endsWith(".json")).sorted().toList();
        }
    }

    @Test
    void repositoryTracesRoundTripByteForByte() throws IOException {
        // Traces written by the C++ engine have to be written back the way it writes them.
        List<Path> traces = traces();
        assertTrue(traces.size() > 100);
        for (Path path : traces) {
            String original = EventTrace.normalizeJson(Files.readString(path));
            EventTrace trace = EventTrace.fromJsonBlob(Blob.fromString(original), null);
            String written = EventTrace.normalizeJson(EventTrace.toJsonBlob(trace).str());
            assertEquals(original, written, path.toString());
        }
    }

    @Test
    void windowIsSetInWindowEvents() {
        NullPlatform platform = new NullPlatform(new NullPlatformOptions());
        PlatformWindow window = platform.createWindow();
        String json = "{\"trace\": [{\"type\": \"keyPress\", \"key\": \"a\", \"mods\": \"shift|ctrl\"}]}";

        EventTrace trace = EventTrace.fromJsonBlob(Blob.fromString(json), window);

        PlatformKeyEvent event = (PlatformKeyEvent) trace.events.get(0);
        assertSame(window, event.window);
        assertEquals(PlatformKey.KEY_A, event.key);
        assertEquals(Flags.of(PlatformModifier.MOD_SHIFT, PlatformModifier.MOD_CTRL), event.mods);
        assertEquals(-1, trace.header.saveFileSize);
    }

    @Test
    void cloneCopiesEvents() {
        PaintEvent paint = new PaintEvent();
        paint.tickCount = 100;
        paint.randomState = 7;

        PlatformEvent clone = EventTrace.cloneEvent(paint);

        assertNotSame(paint, clone);
        assertEquals(PlatformEventType.EVENT_PAINT, clone.type);
        assertEquals(100, ((PaintEvent) clone).tickCount);
        assertEquals(7, ((PaintEvent) clone).randomState);
    }

    @Test
    void untracedEventsAreRejected() {
        String json = "{\"trace\": [{\"type\": \"gamepadConnected\"}]}";
        assertThrows(OeException.class, () -> EventTrace.fromJsonBlob(Blob.fromString(json), null));
    }
}
