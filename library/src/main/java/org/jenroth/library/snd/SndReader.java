package org.jenroth.library.snd;

import static org.jenroth.library.logger.Logger.MM_WARNING;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.compression.Zlib;
import org.jenroth.library.compression.ZlibError;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.string.Format;
import org.jenroth.utility.system.OePath;

/**
 * Reader for {@code Might&Magic} SND files.
 *
 * <p>Note that compression is part of the container format in SND files, unlike in LOD, where it's part of the internal
 * lod-specific file formats. Thus, we're not exposing it as part of the interface, and there is no 'SndFormats'
 * library.
 */
public final class SndReader implements AutoCloseable {
    private Blob _snd = new Blob();
    private Map<String, SndEntry> _files = new HashMap<>();

    public SndReader() {}

    public SndReader(OePath path) {
        open(path);
    }

    public SndReader(Blob blob) {
        open(blob);
    }

    /**
     * @param path                          Path to the SND file to open for reading.
     * @throws OeException                  If the SND couldn't be opened - e.g., if the file doesn't exist,
     *                                      or if it's not in SND format.
     */
    public void open(OePath path) {
        close();
        open(Blob.fromFile(path));
    }

    /**
     * @param blob                          SND data.
     * @throws OeException                  If there are errors in the provided SND file.
     */
    public void open(Blob blob) {
        BinaryReader reader = BinaryReader.of(blob);

        List<SndEntry_MM6> snapshots = reader.vector(SndEntry_MM6::read);

        Map<String, SndEntry> files = new HashMap<>();
        for (SndEntry_MM6 snapshot : snapshots) {
            SndEntry entry = new SndEntry();
            SndSnapshots.reconstruct(snapshot, entry);

            String name = Ascii.toLower(entry.name);
            if (files.containsKey(name)) {
                throw new OeException("File '{}' is not a valid SND: contains duplicate entries for '{}'",
                        blob.displayPath(), name);
            }

            if (entry.offset + entry.size > blob.size()) {
                throw new OeException("File '{}' is not a valid SND: entry '{}' points outside the SND file",
                        blob.displayPath(), entry.name);
            }

            files.put(name, entry);
        }

        // All good, this is a valid SND, can update `this`.
        _snd = blob;
        _files = files;
    }

    /** Closes this SND reader and frees all associated resources. */
    @Override
    public void close() {
        // Double-closing is OK.
        _snd = new Blob();
        _files = new HashMap<>();
    }

    public boolean isOpen() {
        return !_snd.isEmpty();
    }

    /**
     * @param filename                      Name of the SND file entry.
     * @return                              Whether the file exists inside the SND. The check is case-insensitive.
     */
    public boolean exists(String filename) {
        assert isOpen();

        return _files.containsKey(Ascii.toLower(filename));
    }

    /**
     * @param filename                      Name of the SND file entry.
     * @return                              Contents of the file inside the SND as a {@code Blob}.
     * @throws OeException                  If file doesn't exist inside the SND.
     */
    public Blob read(String filename) {
        assert isOpen();

        SndEntry entry = _files.get(Ascii.toLower(filename));
        if (entry == null)
            throw new OeException("Entry '{}' doesn't exist in SND file '{}'", filename, _snd.displayPath());

        Blob result = _snd.subBlob(entry.offset, entry.size);
        String path = Format.format("{}/{}", _snd.displayPath(), filename);
        if (entry.decompressedSize != 0 && entry.decompressedSize != entry.size) {
            Zlib.Uncompressed uncompressed =
                    Zlib.uncompressWithErrors(result.withDisplayPath(path), entry.decompressedSize);
            result = uncompressed.data();
            if (uncompressed.errors().has(ZlibError.ZLIB_STREAM_ERROR)) {
                if (result.isEmpty()) {
                    MM_WARNING("Sound '{}' is corrupt and none of it could be unpacked, skipping it", path);
                    return new Blob();
                } else {
                    MM_WARNING("Sound '{}' is corrupt, only {} of its {} bytes could be unpacked",
                            path, result.size(), entry.decompressedSize);
                }
            } else if (uncompressed.errors().has(ZlibError.ZLIB_CHECKSUM_ERROR)) {
                MM_WARNING("Sound '{}' has a checksum that doesn't match its data, using the data anyway", path);
            }
        }
        return result.withDisplayPath(path);
    }

    /**
     * @return                              List of all files in the SND.
     */
    public List<String> ls() {
        assert isOpen();

        List<String> result = new ArrayList<>(_files.keySet());
        result.sort(null);
        return result;
    }
}
