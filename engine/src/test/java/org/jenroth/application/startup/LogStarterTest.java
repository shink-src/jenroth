package org.jenroth.application.startup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.library.logger.LogLevel.LOG_INFO;
import static org.jenroth.library.logger.Logger.MM_DEBUG;
import static org.jenroth.library.logger.Logger.MM_INFO;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.utility.system.DirectoryEntry;

class LogStarterTest {
    @Test
    void bufferedMessagesReachTheLogFileOnceTheLevelIsKnown() {
        MemoryFileSystem fs = new MemoryFileSystem("ramfs");

        try (LogStarter starter = new LogStarter()) {
            MM_DEBUG("too detailed");
            MM_INFO("buffered");
            starter.initialize(fs, LOG_INFO);
        }

        List<DirectoryEntry> logs = fs.ls("logs");
        assertEquals(1, logs.size());
        String contents = fs.read("logs/" + logs.getFirst().name()).str();
        assertTrue(contents.contains("buffered"));
        assertFalse(contents.contains("too detailed"));
    }
}
