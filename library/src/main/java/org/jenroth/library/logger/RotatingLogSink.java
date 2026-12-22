package org.jenroth.library.logger;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.utility.streams.OutputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.OePath;

/**
 * Log sink that writes into a new timestamped file, keeping at most a fixed number of log files around.
 */
public class RotatingLogSink extends StreamLogSink {
    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyy_MM_dd_HH_mm_ss", Locale.ROOT);

    public RotatingLogSink(OePath path, FileSystem fs) {
        this(path, fs, 16);
    }

    /**
     * @param path                          Template for the log file names, e.g. {@code "logs/jenroth.log"} gives
     *                                      {@code "logs/jenroth_2023_01_02_03_04_05.log"}.
     * @param fs                            File system to write the logs into.
     * @param count                         Number of log files to keep, the new one included.
     */
    public RotatingLogSink(OePath path, FileSystem fs, int count) {
        super(openRotatingStream(path.normalized(), fs, count), true);
    }

    public RotatingLogSink(String path, FileSystem fs, int count) {
        this(OePath.of(path), fs, count);
    }

    private static OutputStream openRotatingStream(OePath path, FileSystem fs, int count) {
        assert fs != null;

        // Find existing log files.
        List<DirectoryEntry> entries = new ArrayList<>();
        if (fs.exists(path.parent())) {
            entries = fs.ls(path.parent());
            // We're being lazy here and just checking stem & extension. Can do a regex, but that would be an overkill.
            entries.removeIf(entry ->
                    !(entry.name().startsWith(path.stem()) && entry.name().endsWith(path.extension())));
        }

        // Drop old log files.
        //
        // This will work in unexpected ways when traveling between time zones, playing with system clock, or starting
        // OE when DST moves the clock back 1 hour. Should we care? I don't think so. A better implementation would be
        // to add time to `FileStat`, and look at it instead. Originally we had a time field there, but it was dropped,
        // and I'm not keen on bringing it back.
        entries.sort(Collections.reverseOrder());
        while (!entries.isEmpty() && entries.size() >= count) {
            fs.remove(path.parent().resolve(entries.getLast().name()));
            entries.removeLast();
        }

        // Open the file that we'll be using.
        String name = path.stem() + (path.stem().endsWith("_") ? "" : "_")
                + TIMESTAMP.format(ZonedDateTime.now(ZoneOffset.UTC)) + path.extension();
        return fs.openForWriting(path.parent().resolve(name));
    }
}
