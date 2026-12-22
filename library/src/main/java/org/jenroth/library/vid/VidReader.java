package org.jenroth.library.vid;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.string.Format;
import org.jenroth.utility.system.OePath;

/**
 * Reader for {@code Might&Magic} VID files.
 */
public final class VidReader implements AutoCloseable {
    private Blob _vid = new Blob();
    private Map<String, VidRegion> _files = new HashMap<>();

    private record VidRegion(int offset, int size) {}

    public VidReader() {}

    public VidReader(OePath path) {
        open(path);
    }

    public VidReader(Blob blob) {
        open(blob);
    }

    /**
     * @param path                          Path to the VID file to open for reading.
     * @throws OeException                  If the VID couldn't be opened - e.g., if the file doesn't exist,
     *                                      or if it's not in VID format.
     */
    public void open(OePath path) {
        close();
        open(Blob.fromFile(path));
    }

    /**
     * @param blob                          VID data.
     * @throws OeException                  If there are errors in the provided VID file.
     */
    public void open(Blob blob) {
        BinaryReader reader = BinaryReader.of(blob);

        List<VidEntry> entries = new ArrayList<>();
        for (VidEntry_MM6 entry : reader.vector(VidEntry_MM6::read))
            entries.add(VidSnapshots.reconstruct(entry));
        entries.sort(Comparator.comparingLong(VidEntry::offset));

        Map<String, VidRegion> files = new HashMap<>();
        for (int i = 0; i < entries.size(); i++) {
            VidEntry entry = entries.get(i);

            String name = Ascii.toLower(entry.name());
            if (files.containsKey(name)) {
                throw new OeException("File '{}' is not a valid VID: contains duplicate entries for '{}'",
                        blob.displayPath(), name);
            }

            if (entry.offset() > blob.size()) {
                throw new OeException("File '{}' is not a valid VID: entry '{}' points outside the VID file",
                        blob.displayPath(), entry.name());
            }

            long nextOffset = i + 1 == entries.size() ? blob.size() : entries.get(i + 1).offset();
            assert nextOffset >= entry.offset(); // Follows from the fact that array is sorted.

            // An offset past the end makes the next entry throw, so the region can be clamped here.
            int offset = (int) entry.offset();
            int size = (int) (Math.min(nextOffset, blob.size()) - entry.offset());
            files.put(name, new VidRegion(offset, size));
        }

        // All good, this is a valid VID, can update `this`.
        _vid = blob;
        _files = files;
    }

    @Override
    public void close() {
        // Double-closing is OK.
        _vid = new Blob();
        _files = new HashMap<>();
    }

    public boolean isOpen() {
        return !_vid.isEmpty();
    }

    /**
     * @param filename                      Name of the VID file entry.
     * @return                              Whether the file exists inside the VID. The check is case-insensitive.
     */
    public boolean exists(String filename) {
        assert isOpen();

        return _files.containsKey(Ascii.toLower(filename));
    }

    /**
     * @param filename                      Name of the VID file entry.
     * @return                              Contents of the file inside the VID as a {@code Blob}.
     * @throws OeException                  If file doesn't exist inside the VID.
     */
    public Blob read(String filename) {
        assert isOpen();

        VidRegion region = _files.get(Ascii.toLower(filename));
        if (region == null)
            throw new OeException("Entry '{}' doesn't exist in VID file '{}'", filename, _vid.displayPath());

        return _vid.subBlob(region.offset(), region.size())
                .withDisplayPath(Format.format("{}/{}", _vid.displayPath(), filename));
    }

    /**
     * @return                              List of all files in the VID.
     */
    public List<String> ls() {
        assert isOpen();

        List<String> result = new ArrayList<>(_files.keySet());
        result.sort(null);
        return result;
    }
}
