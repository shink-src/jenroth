package org.jenroth.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.engine.components.control.EngineControlComponent;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.PlatformModifier;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.library.platform.filters.PlatformEventFilter;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.utility.Flags;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.system.DirectoryEntry;

public class GameTraceHandlerTest {
    private static class KeyLog implements PlatformEventFilter {
        final List<String> log = new ArrayList<>();

        @Override
        public boolean keyPressEvent(PlatformKeyEvent event) {
            log.add("press " + event.key);
            return false;
        }

        @Override
        public boolean keyReleaseEvent(PlatformKeyEvent event) {
            log.add("release " + event.key);
            return false;
        }
    }

    private PlatformApplication application;
    private EngineControlComponent control;
    private final KeyLog keys = new KeyLog();

    @BeforeEach
    public void setUp() {
        application = new PlatformApplication(new NullPlatform(new NullPlatformOptions()));
        control = application.installComponent(new EngineControlComponent());
        application.installComponent(keys);
        application.installComponent(new GameTraceHandler()); // Installed last, so sees events first.
    }

    @AfterEach
    public void tearDown() {
        application.close();
    }

    @Test
    public void hotkeyIsSwallowed() {
        post(PlatformEventType.EVENT_KEY_PRESS, PlatformKey.KEY_R, false, ctrlShift());
        post(PlatformEventType.EVENT_KEY_PRESS, PlatformKey.KEY_R, true, ctrlShift());
        post(PlatformEventType.EVENT_KEY_RELEASE, PlatformKey.KEY_R, false, Flags.none());

        assertTrue(control.hasControlRoutine());
        assertEquals(List.of(), keys.log);
    }

    @Test
    public void otherKeysPassThrough() {
        post(PlatformEventType.EVENT_KEY_PRESS, PlatformKey.KEY_R, false, Flags.of(PlatformModifier.MOD_CTRL));
        post(PlatformEventType.EVENT_KEY_RELEASE, PlatformKey.KEY_R, false, Flags.none());
        post(PlatformEventType.EVENT_KEY_PRESS, PlatformKey.KEY_T, false, ctrlShift());

        assertFalse(control.hasControlRoutine());
        assertEquals(List.of("press KEY_R", "release KEY_R", "press KEY_T"), keys.log);
    }

    @Test
    public void missedReleaseDoesNotBlockNextPress() {
        post(PlatformEventType.EVENT_KEY_PRESS, PlatformKey.KEY_R, false, ctrlShift());
        post(PlatformEventType.EVENT_KEY_PRESS, PlatformKey.KEY_R, false, Flags.none());
        post(PlatformEventType.EVENT_KEY_RELEASE, PlatformKey.KEY_R, false, Flags.none());

        assertEquals(List.of("press KEY_R", "release KEY_R"), keys.log);
    }

    @Test
    public void traceNumbering() {
        MemoryFileSystem fs = new MemoryFileSystem("ramfs");
        assertEquals(1, GameTraceHandler.nextTraceIndex(entries(fs)));

        for (String name : new String[] {"trace00007.json", "trace00003.mm7", "traces.txt", "trace", "save.mm7"})
            fs.write(name, Blob.fromString("x"));
        assertEquals(8, GameTraceHandler.nextTraceIndex(entries(fs)));
    }

    private static List<DirectoryEntry> entries(MemoryFileSystem fs) {
        return fs.ls("");
    }

    private static Flags<PlatformModifier> ctrlShift() {
        return Flags.of(PlatformModifier.MOD_CTRL, PlatformModifier.MOD_SHIFT);
    }

    private void post(PlatformEventType type, PlatformKey key, boolean isAutoRepeat, Flags<PlatformModifier> mods) {
        PlatformKeyEvent event = new PlatformKeyEvent();
        event.type = type;
        event.window = application.window();
        event.key = key;
        event.mods = mods;
        event.isAutoRepeat = isAutoRepeat;
        application.eventHandler().event(event);
    }
}
