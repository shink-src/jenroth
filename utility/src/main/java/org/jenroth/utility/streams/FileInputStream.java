package org.jenroth.utility.streams;

import java.io.IOException;
import java.lang.foreign.MemorySegment;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import org.jenroth.utility.OeException;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

/**
 * Input stream that reads from a file. A directory fails to open. Devices and pipes open as unsized streams.
 */
public class FileInputStream extends InputStream {
    public static final int DEFAULT_BUFFER_SIZE = 1024 * 1024;

    private FileChannel handle;
    private byte[] buf;
    private int bufSize = 0;

    public FileInputStream() {}

    public FileInputStream(OePath path) {
        open(path, DEFAULT_BUFFER_SIZE);
    }

    public FileInputStream(OePath path, int bufferSize) {
        open(path, bufferSize);
    }

    public FileInputStream(String path) {
        open(OePath.of(path), DEFAULT_BUFFER_SIZE);
    }

    public void open(OePath path) {
        open(path, DEFAULT_BUFFER_SIZE);
    }

    /** Opens a file for reading, closing this stream first if it's open. */
    public void open(OePath path, int bufferSize) {
        assert bufferSize > 0;
        close();

        String displayString = Fs.absolute(path).displayString(); // Absolute, so that it's still meaningful in logs.
        long size;
        try {
            Path nioPath = path.toNio();
            if (Files.isDirectory(nioPath))
                throw new OeException("{}: Is a directory", displayString);
            handle = FileChannel.open(nioPath, StandardOpenOption.READ);
            boolean sized = Files.isRegularFile(nioPath) && !isProcFile(nioPath);
            size = sized ? handle.size() : -1;
        } catch (IOException e) {
            closeHandle();
            throw OeException.fromIoException(e, displayString);
        }

        bufSize = bufferSize;
        open(MemorySegment.ofArray(new byte[0]), size, displayString);
    }

    @Override
    protected long underflow(byte[] data, int offset, long size) {
        if (buf == null)
            buf = new byte[bufSize];

        if (size < bufSize) {
            // Small read, skip or refill: fill the internal buffer.
            int bytesRead = readFile(buf, 0, bufSize);
            int consumed = (int) Math.min(size, bytesRead);
            if (data != null)
                System.arraycopy(buf, 0, data, offset, consumed);
            setBuffer(MemorySegment.ofArray(buf).asSlice(0, bytesRead), consumed);
            return consumed;
        }

        if (data != null)
            return readFile(data, offset, (int) size);

        // Large skip: read and drop, so that it goes exactly as far as a read would.
        // TODO(captainurist): seek in a regular file instead of reading through it.
        long bytesSkipped = 0;
        while (bytesSkipped < size) {
            int chunkSize = (int) Math.min(size - bytesSkipped, bufSize);
            int bytesRead = readFile(buf, 0, chunkSize);
            bytesSkipped += bytesRead;
            if (bytesRead < chunkSize)
                break;
        }
        resetBuffer();
        return bytesSkipped;
    }

    @Override
    protected void doClose() {
        buf = null;
        bufSize = 0;
        try {
            if (handle != null)
                handle.close();
        } catch (IOException e) {
            throw OeException.fromIoException(e, displayPath());
        } finally {
            handle = null;
        }
    }

    // Reads until the request is filled or the file ends, so that a short result means end of file.
    private int readFile(byte[] data, int offset, int size) {
        ByteBuffer target = ByteBuffer.wrap(data, offset, size);
        try {
            while (target.hasRemaining())
                if (handle.read(target) < 0)
                    break;
        } catch (IOException e) {
            throw OeException.fromIoException(e, displayPath());
        }
        return target.position() - offset;
    }

    // Procfs files report a size of zero, whatever their contents.
    private static boolean isProcFile(Path path) throws IOException {
        return !OePath.IS_WINDOWS && Files.getFileStore(path).type().equals("proc");
    }

    private void closeHandle() {
        try {
            if (handle != null)
                handle.close();
        } catch (IOException ignored) {
            // Already reporting an earlier error.
        }
        handle = null;
    }
}
