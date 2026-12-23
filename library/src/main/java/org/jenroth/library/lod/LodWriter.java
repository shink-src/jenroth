package org.jenroth.library.lod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.serialization.Serialization;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.streams.FileOutputStream;
import org.jenroth.utility.streams.OutputStream;
import org.jenroth.utility.system.OePath;

/** Writes a single directory LOD file. The data goes into the output stream on {@link #close()}. */
public final class LodWriter implements AutoCloseable {
    private OutputStream ownedStream;
    private OutputStream stream;
    private LodInfo info = new LodInfo();
    private final Map<String, Blob> files = new TreeMap<>(); // Having this one sorted makes implementation simpler.

    public LodWriter() {}

    public LodWriter(OePath path, LodInfo info) {
        open(path, info);
    }

    public LodWriter(OutputStream stream, LodInfo info) {
        open(stream, info);
    }

    public void open(OePath path, LodInfo info) {
        OutputStream ownedStream = new FileOutputStream(path); // If this throws, no field is overwritten.
        open(ownedStream, info);
        this.ownedStream = ownedStream;
    }

    /**
     * @param stream                        Stream to write into, has to outlive this writer. It isn't closed by the
     *                                      writer.
     * @param info                          LOD info to write.
     */
    public void open(OutputStream stream, LodInfo info) {
        assert stream != null;

        close();

        this.stream = stream;
        this.info = info.copy();
    }

    @Override
    public void close() {
        if (!isOpen())
            return; // Double-closing is OK.

        BinaryWriter writer = new BinaryWriter(stream);

        // Write out LOD header.
        LodHeader header = new LodHeader();
        header.signature = "LOD";
        header.version = Serialization.toString(info.version);
        header.description = info.description;
        header.numDirectories = 1;
        LodHeaderMm6 headerSnapshot = new LodHeaderMm6();
        LodSnapshots.snapshot(header, headerSnapshot);
        headerSnapshot.write(writer);

        // Write out root entry.
        long dataSize = 0;
        for (Blob data : files.values())
            dataSize += data.size();
        long indexSize = (long) files.size() * LodSnapshots.fileEntrySize(info.version);

        LodEntry directoryEntry = new LodEntry();
        directoryEntry.name = info.rootName;
        directoryEntry.dataOffset = LodHeaderMm6.SIZE + LodEntryMm6.SIZE;
        directoryEntry.dataSize = indexSize + dataSize;
        directoryEntry.numItems = files.size();
        LodEntryMm6 directorySnapshot = new LodEntryMm6();
        LodSnapshots.snapshot(directoryEntry, directorySnapshot);
        directorySnapshot.write(writer);

        // Write out file entries.
        long currentOffset = indexSize;
        List<LodEntry> fileEntries = new ArrayList<>();
        for (Map.Entry<String, Blob> file : files.entrySet()) {
            LodEntry entry = new LodEntry();
            entry.name = file.getKey();
            entry.dataOffset = currentOffset;
            entry.dataSize = file.getValue().size();
            entry.numItems = 0;
            fileEntries.add(entry);

            currentOffset += file.getValue().size();
        }

        for (LodEntry entry : fileEntries) {
            if (info.version == LodVersion.LOD_VERSION_MM8) {
                LodFileEntryMm8 snapshot = new LodFileEntryMm8();
                LodSnapshots.snapshot(entry, snapshot);
                snapshot.write(writer);
            } else {
                LodEntryMm6 snapshot = new LodEntryMm6();
                LodSnapshots.snapshot(entry, snapshot);
                snapshot.write(writer);
            }
        }

        for (Blob data : files.values())
            stream.write(data);

        // Close shop.
        files.clear();
        OutputStream ownedStream = this.ownedStream;
        this.ownedStream = null;
        stream = null;
        info = new LodInfo();
        if (ownedStream != null)
            ownedStream.close();
    }

    public boolean isOpen() {
        return stream != null;
    }

    /**
     * Adds an entry, replacing one with the same case-insensitive name.
     *
     * @param filename                      Name of the entry, stored lowercased.
     * @param data                          Contents of the entry.
     */
    public void write(String filename, Blob data) {
        assert isOpen();

        files.put(Ascii.toLower(filename), data);
    }
}
