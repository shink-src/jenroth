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
    private OutputStream _ownedStream;
    private OutputStream _stream;
    private LodInfo _info = new LodInfo();
    private final Map<String, Blob> _files = new TreeMap<>(); // Having this one sorted makes implementation simpler.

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
        _ownedStream = ownedStream;
    }

    /**
     * @param stream                        Stream to write into, has to outlive this writer. It isn't closed by the
     *                                      writer.
     * @param info                          LOD info to write.
     */
    public void open(OutputStream stream, LodInfo info) {
        assert stream != null;

        close();

        _stream = stream;
        _info = info.copy();
    }

    @Override
    public void close() {
        if (!isOpen())
            return; // Double-closing is OK.

        BinaryWriter writer = new BinaryWriter(_stream);

        // Write out LOD header.
        LodHeader header = new LodHeader();
        header.signature = "LOD";
        header.version = Serialization.toString(_info.version);
        header.description = _info.description;
        header.numDirectories = 1;
        LodHeader_MM6 headerSnapshot = new LodHeader_MM6();
        LodSnapshots.snapshot(header, headerSnapshot);
        headerSnapshot.write(writer);

        // Write out root entry.
        long dataSize = 0;
        for (Blob data : _files.values())
            dataSize += data.size();
        long indexSize = (long) _files.size() * LodSnapshots.fileEntrySize(_info.version);

        LodEntry directoryEntry = new LodEntry();
        directoryEntry.name = _info.rootName;
        directoryEntry.dataOffset = LodHeader_MM6.SIZE + LodEntry_MM6.SIZE;
        directoryEntry.dataSize = indexSize + dataSize;
        directoryEntry.numItems = _files.size();
        LodEntry_MM6 directorySnapshot = new LodEntry_MM6();
        LodSnapshots.snapshot(directoryEntry, directorySnapshot);
        directorySnapshot.write(writer);

        // Write out file entries.
        long currentOffset = indexSize;
        List<LodEntry> fileEntries = new ArrayList<>();
        for (Map.Entry<String, Blob> file : _files.entrySet()) {
            LodEntry entry = new LodEntry();
            entry.name = file.getKey();
            entry.dataOffset = currentOffset;
            entry.dataSize = file.getValue().size();
            entry.numItems = 0;
            fileEntries.add(entry);

            currentOffset += file.getValue().size();
        }

        for (LodEntry entry : fileEntries) {
            if (_info.version == LodVersion.LOD_VERSION_MM8) {
                LodFileEntry_MM8 snapshot = new LodFileEntry_MM8();
                LodSnapshots.snapshot(entry, snapshot);
                snapshot.write(writer);
            } else {
                LodEntry_MM6 snapshot = new LodEntry_MM6();
                LodSnapshots.snapshot(entry, snapshot);
                snapshot.write(writer);
            }
        }

        for (Blob data : _files.values())
            _stream.write(data);

        // Close shop.
        _files.clear();
        OutputStream ownedStream = _ownedStream;
        _ownedStream = null;
        _stream = null;
        _info = new LodInfo();
        if (ownedStream != null)
            ownedStream.close();
    }

    public boolean isOpen() {
        return _stream != null;
    }

    /**
     * Adds an entry, replacing one with the same case-insensitive name.
     *
     * @param filename                      Name of the entry, stored lowercased.
     * @param data                          Contents of the entry.
     */
    public void write(String filename, Blob data) {
        assert isOpen();

        _files.put(Ascii.toLower(filename), data);
    }
}
