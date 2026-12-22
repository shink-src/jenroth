package org.jenroth.library.lod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.serialization.Serialization;
import org.jenroth.utility.Flags;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.string.Format;
import org.jenroth.utility.system.OePath;

/**
 * A single stop shop to read LOD files.
 * Even though LODs support a multi-directory structure, in reality vanilla games only ever had a single directory each.
 *
 * <p>Given that we don't plan to expand the LOD format support, when resolving the files this class always looks
 * into the first available directory, which is consistent with the vanilla behaviour.
 */
public final class LodReader implements AutoCloseable {
    private Blob _lod = new Blob();
    private LodInfo _info = new LodInfo();
    private Map<String, LodRegion> _files = new HashMap<>();

    private record LodRegion(long offset, long size) {}

    public LodReader() {}

    public LodReader(OePath path) {
        this(path, Flags.none());
    }

    public LodReader(OePath path, LodOpenFlag openFlag) {
        this(path, Flags.of(openFlag));
    }

    public LodReader(OePath path, Flags<LodOpenFlag> openFlags) {
        open(path, openFlags);
    }

    public LodReader(Blob blob) {
        this(blob, Flags.none());
    }

    public LodReader(Blob blob, LodOpenFlag openFlag) {
        this(blob, Flags.of(openFlag));
    }

    public LodReader(Blob blob, Flags<LodOpenFlag> openFlags) {
        open(blob, openFlags);
    }

    public void open(OePath path) {
        open(path, Flags.none());
    }

    /**
     * @param path                          Path to the LOD file to open for reading.
     * @param openFlags                     Open flags.
     * @throws OeException                  If the LOD couldn't be opened - e.g., if the file doesn't exist,
     *                                      or if it's not a LOD.
     */
    public void open(OePath path, Flags<LodOpenFlag> openFlags) {
        open(Blob.fromFile(path), openFlags); // Blob.fromFile throws if the file doesn't exist.
    }

    public void open(Blob blob) {
        open(blob, Flags.none());
    }

    /**
     * @param blob                          LOD data.
     * @param openFlags                     Open flags.
     * @throws OeException                  If there are errors in the provided LOD file.
     */
    public void open(Blob blob, Flags<LodOpenFlag> openFlags) {
        close();

        long expectedSize = LodHeader_MM6.SIZE + LodEntry_MM6.SIZE; // Header + directory entry.
        if (blob.size() < expectedSize) {
            throw new OeException("File '{}' is not a valid LOD: expected file size at least {} bytes, got {} bytes",
                    blob.displayPath(), expectedSize, blob.size());
        }

        BinaryReader lodReader = BinaryReader.of(blob);
        LodHeader header = parseHeader(lodReader);
        LodVersion version = Serialization.tryDeserialize(LodVersion.class, header.version).orElseThrow();
        LodEntry rootEntry = parseDirectoryEntry(lodReader, version, blob.size());

        // LODs that come with the Russian version of MM7 are broken.
        rootEntry.dataSize = blob.size() - rootEntry.dataOffset;

        BinaryReader dirReader = BinaryReader.of(blob.subBlob(rootEntry.dataOffset, rootEntry.dataSize));
        List<LodEntry> entries = parseFileEntries(dirReader, rootEntry, version);
        Map<String, LodRegion> files = new HashMap<>();
        for (LodEntry entry : entries) {
            LodRegion region = new LodRegion(rootEntry.dataOffset + entry.dataOffset, entry.dataSize);

            // Keeps the first of duplicate entries.
            boolean inserted = files.putIfAbsent(Ascii.toLower(entry.name), region) == null;
            if (!inserted && !openFlags.has(LodOpenFlag.LOD_ALLOW_DUPLICATES)) {
                throw new OeException("File '{}' is not a valid LOD: contains duplicate entries for '{}'",
                        blob.displayPath(), entry.name);
            }
        }

        // All good, this is a valid LOD, can update `this`.
        _lod = blob;
        _info = new LodInfo();
        _info.version = version;
        _info.description = header.description;
        _info.rootName = rootEntry.name;
        _files = files;
    }

    /** Closes this LOD reader and frees all associated resources. */
    @Override
    public void close() {
        // Double-closing is OK.
        _lod = new Blob();
        _info = new LodInfo();
        _files = new HashMap<>();
    }

    public boolean isOpen() {
        return !_lod.isEmpty();
    }

    /**
     * @param filename                      Name of the LOD file entry.
     * @return                              Whether the file exists inside the LOD. The check is case-insensitive.
     */
    public boolean exists(String filename) {
        assert isOpen();

        return _files.containsKey(Ascii.toLower(filename));
    }

    /**
     * @param filename                      Name of the LOD file entry.
     * @return                              Contents of the file inside the LOD as a {@code Blob}.
     * @throws OeException                  If file doesn't exist inside the LOD.
     */
    public Blob read(String filename) {
        assert isOpen();

        LodRegion region = _files.get(Ascii.toLower(filename));
        if (region == null)
            throw new OeException("Entry '{}' doesn't exist in LOD file '{}'", filename, _lod.displayPath());

        return _lod.subBlob(region.offset(), region.size()).withDisplayPath(displayPath(filename));
    }

    /**
     * @param filename                      Name of the LOD file entry.
     * @return                              Display path for the given LOD entry. Same as
     *                                      {@code read(filename).displayPath()} but also works for non-existent
     *                                      entries.
     */
    public String displayPath(String filename) {
        return Format.format("{}/{}", _lod.displayPath(), filename);
    }

    /**
     * @return                              List of all files in a LOD.
     */
    public List<String> ls() {
        assert isOpen();

        List<String> result = new ArrayList<>(_files.keySet());
        result.sort(null);
        return result;
    }

    /**
     * @return                              LOD info, containing LOD version, description of this LOD file as specified
     *                                      in the LOD header, and a name of the single folder inside this LOD file.
     */
    public LodInfo info() {
        assert isOpen();

        return _info.copy();
    }

    private static LodHeader parseHeader(BinaryReader reader) {
        String displayPath = reader.stream().displayPath();

        LodHeader header = new LodHeader();
        LodSnapshots.reconstruct(LodHeader_MM6.read(reader), header);

        if (!header.signature.equals("LOD")) {
            throw new OeException("File '{}' is not a valid LOD: expected signature '{}', got '{}'",
                    displayPath, "LOD", Ascii.toPrintable(header.signature));
        }

        Optional<LodVersion> version = Serialization.tryDeserialize(LodVersion.class, header.version);
        if (version.isEmpty()) {
            throw new OeException("File '{}' is not a valid LOD: version '{}' is not recognized",
                    displayPath, Ascii.toPrintable(header.version));
        }

        // While LOD structure itself support multiple directories, all LOD files associated with
        // vanilla MM6/7/8 games use a single directory.
        if (header.numDirectories != 1) {
            throw new OeException("File '{}' is not a valid LOD: expected a single directory, got '{}' directories",
                    displayPath, header.numDirectories);
        }

        return header;
    }

    private static LodEntry parseDirectoryEntry(BinaryReader reader, LodVersion version, long lodSize) {
        LodEntry result = new LodEntry();
        LodSnapshots.reconstruct(LodEntry_MM6.read(reader), result);

        long expectedDataSize = result.numItems * LodSnapshots.fileEntrySize(version);
        if (result.dataSize < expectedDataSize) {
            throw new OeException("File '{}' is not a valid LOD: invalid root directory index size, "
                    + "expected at least {} bytes, got {} bytes",
                    reader.stream().displayPath(), expectedDataSize, result.dataSize);
        }

        if (result.dataOffset + result.dataSize > lodSize) {
            throw new OeException("File '{}' is not a valid LOD: root directory index points outside the LOD file",
                    reader.stream().displayPath());
        }

        return result;
    }

    private static List<LodEntry> parseFileEntries(BinaryReader reader, LodEntry directoryEntry, LodVersion version) {
        List<LodEntry> result = new ArrayList<>();
        for (long i = 0; i < directoryEntry.numItems; i++) {
            LodEntry entry = new LodEntry();
            if (version == LodVersion.LOD_VERSION_MM8) {
                LodSnapshots.reconstruct(LodFileEntry_MM8.read(reader), entry);
            } else {
                LodSnapshots.reconstruct(LodEntry_MM6.read(reader), entry);
            }
            result.add(entry);
        }

        for (LodEntry entry : result) {
            if (entry.numItems != 0) {
                throw new OeException("File '{}' is not a valid LOD: subdirectories are not supported, "
                        + "but '{}' is a subdirectory", reader.stream().displayPath(), entry.name);
            }
            if (entry.dataOffset + entry.dataSize > directoryEntry.dataSize) {
                throw new OeException("File '{}' is not a valid LOD: entry '{}' points outside the LOD file",
                        reader.stream().displayPath(), entry.name);
            }
        }

        return result;
    }
}
