package org.jenroth.utility.memory;

import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;

import org.jenroth.utility.OeException;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

/**
 * An immutable contiguous memory region that also remembers where the data came from, for error reporting.
 * Sub-blobs share the memory of their source.
 */
public final class Blob {
    private static final long MAP_THRESHOLD = 16 * 1024 * 1024; // Smaller files aren't memory mapped.
    private static final MemorySegment EMPTY = MemorySegment.ofArray(new byte[0]);

    private final MemorySegment _data;
    private final String _displayPath;

    public Blob() {
        this(EMPTY, "");
    }

    private Blob(MemorySegment data, String displayPath) {
        _data = data.asReadOnly();
        _displayPath = displayPath;
    }

    /**
     * Pretty much like {@code substr}. The memory is shared, and the display path is not copied.
     *
     * @param offset                        Offset in the blob. An offset past the end produces an empty blob.
     * @param size                          Size of the sub-blob, clamped to the end of this blob.
     * @return                              Sub-blob.
     */
    public Blob subBlob(long offset, long size) {
        assert offset >= 0 && size >= 0;
        if (offset >= size() || size == 0)
            return new Blob();
        return new Blob(_data.asSlice(offset, Math.min(size, size() - offset)), "");
    }

    public Blob subBlob(long offset) {
        return subBlob(offset, Long.MAX_VALUE);
    }

    /**
     * @param path                          Path to a file.
     * @return                              Blob with the contents of the file, with display path set to the absolute
     *                                      path of the file.
     * @throws OeException                  If the file doesn't exist or can't be read.
     */
    public static Blob fromFile(OePath path) {
        String displayPath = Fs.absolute(path).displayString();
        try {
            Path nioPath = path.toNio();
            if (Files.size(nioPath) < MAP_THRESHOLD)
                return new Blob(MemorySegment.ofArray(Files.readAllBytes(nioPath)), displayPath);
            try (FileChannel channel = FileChannel.open(nioPath, StandardOpenOption.READ)) {
                return new Blob(channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size(), Arena.ofAuto()),
                        displayPath);
            }
        } catch (IOException e) {
            throw OeException.fromIoException(e, displayPath);
        }
    }

    public static Blob fromFile(String path) {
        return fromFile(OePath.of(path));
    }

    /** UTF-8 bytes of the string. */
    public static Blob fromString(String string) {
        return view(string.getBytes(StandardCharsets.UTF_8));
    }

    public static Blob copy(byte[] data) {
        return view(data.clone());
    }

    public static Blob copy(byte[] data, int offset, int size) {
        return view(Arrays.copyOfRange(data, offset, offset + size));
    }

    public static Blob copy(Blob other) {
        return new Blob(MemorySegment.ofArray(other.toByteArray()), other._displayPath);
    }

    /** Non-owning view, the caller must not modify the array afterwards. */
    public static Blob view(byte[] data) {
        return data.length == 0 ? new Blob() : new Blob(MemorySegment.ofArray(data), "");
    }

    public static Blob view(byte[] data, int offset, int size) {
        return size == 0 ? new Blob() : new Blob(MemorySegment.ofArray(data).asSlice(offset, size), "");
    }

    public static Blob view(MemorySegment data) {
        return new Blob(data, "");
    }

    public static Blob view(ByteBuffer data) {
        return new Blob(MemorySegment.ofBuffer(data), "");
    }

    /**
     * @param stream                        Stream to read from.
     * @param size                          Number of bytes to read.
     * @return                              Blob with the data, with the display path of the stream.
     * @throws OeException                  If {@code size} bytes couldn't be read.
     */
    public static Blob read(InputStream stream, int size) {
        if (size == 0)
            return new Blob();
        byte[] data = new byte[size];
        stream.readOrFail(data);
        return view(data).withDisplayPath(stream.displayPath());
    }

    public static Blob concat(Blob l, Blob r) {
        if (l.isEmpty() && r.isEmpty())
            return new Blob();
        if (l.isEmpty())
            return share(r);
        if (r.isEmpty())
            return share(l);

        byte[] data = new byte[l.size() + r.size()];
        l.get(0, data, 0, l.size());
        r.get(0, data, l.size(), r.size());
        return view(data);
    }

    public static Blob share(Blob other) {
        return new Blob(other._data, other._displayPath);
    }

    public int size() {
        return Math.toIntExact(_data.byteSize());
    }

    public boolean isEmpty() {
        return _data.byteSize() == 0;
    }

    public byte get(int index) {
        return _data.get(ValueLayout.JAVA_BYTE, index);
    }

    public void get(int offset, byte[] dst, int dstOffset, int length) {
        MemorySegment.copy(_data, ValueLayout.JAVA_BYTE, offset, dst, dstOffset, length);
    }

    public byte[] toByteArray() {
        return _data.toArray(ValueLayout.JAVA_BYTE);
    }

    /** Read-only little-endian view of the data. */
    public ByteBuffer asByteBuffer() {
        return _data.asByteBuffer().order(ByteOrder.LITTLE_ENDIAN);
    }

    public MemorySegment asSegment() {
        return _data;
    }

    /** The data decoded as UTF-8. */
    public String str() {
        return new String(toByteArray(), StandardCharsets.UTF_8);
    }

    public String displayPath() {
        return _displayPath;
    }

    public Blob withDisplayPath(String displayPath) {
        return new Blob(_data, displayPath);
    }

    @Override
    public String toString() {
        return "Blob(" + size() + " bytes, '" + _displayPath + "')";
    }
}
