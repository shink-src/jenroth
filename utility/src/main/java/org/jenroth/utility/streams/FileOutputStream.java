package org.jenroth.utility.streams;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.StandardOpenOption;

import org.jenroth.utility.OeException;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

/** Output stream that writes into a file, truncating it first. */
public class FileOutputStream extends OutputStream {
    public static final int DEFAULT_BUFFER_SIZE = 1024 * 1024;

    private FileChannel handle;
    private int bufSize = 0;
    private boolean writeFailed = false;

    public FileOutputStream() {}

    public FileOutputStream(OePath path) {
        open(path, DEFAULT_BUFFER_SIZE);
    }

    public FileOutputStream(OePath path, int bufferSize) {
        open(path, bufferSize);
    }

    public FileOutputStream(String path) {
        open(OePath.of(path), DEFAULT_BUFFER_SIZE);
    }

    public void open(OePath path) {
        open(path, DEFAULT_BUFFER_SIZE);
    }

    /** Opens a file for writing, closing this stream first if it's open. */
    public void open(OePath path, int bufferSize) {
        assert bufferSize > 0;
        close();

        String displayString = Fs.absolute(path).displayString(); // Absolute, so that it's still meaningful in logs.
        try {
            handle = FileChannel.open(path.toNio(), StandardOpenOption.WRITE, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw OeException.fromIoException(e, displayString);
        }

        bufSize = bufferSize;
        open(displayString);
    }

    @Override
    protected void doOverflow(byte[] data, int offset, int size) {
        if (size < bufSize) {
            // Small write, or making room for writeInPlace: fill the current buffer, write it all out, put the tail
            // into the emptied buffer.
            int head = append(data, offset, size);
            writeFile(buffer(), 0, bufferUsed());
            setBuffer(buffer().length == bufSize ? buffer() : new byte[bufSize], 0);
            append(data, offset + head, size - head);
        } else {
            // Large write: write out the current buffer, then write the data directly.
            writeFile(buffer(), 0, bufferUsed());
            setBuffer(buffer(), 0);
            writeFile(data, offset, size);
        }
    }

    @Override
    protected void doFlush() {
        writeFile(buffer(), 0, bufferUsed());
        setBuffer(buffer(), 0);
    }

    @Override
    protected void doClose() {
        try {
            writeFile(buffer(), 0, bufferUsed());
        } catch (OeException e) {
            try {
                handle.close();
            } catch (IOException suppressed) {
                e.addSuppressed(suppressed);
            }
            throw e;
        } finally {
            bufSize = 0;
            writeFailed = false;
        }

        try {
            handle.close();
        } catch (IOException e) {
            throw OeException.fromIoException(e, displayPath());
        }
    }

    private void writeFile(byte[] data, int offset, int size) {
        if (writeFailed)
            throw new OeException("Cannot write into '{}': an earlier write failed", displayPath());

        ByteBuffer source = ByteBuffer.wrap(data, offset, size);
        try {
            while (source.hasRemaining())
                handle.write(source);
        } catch (IOException e) {
            // A failed write can leave a part of the data in the file, writing it again would duplicate that.
            writeFailed = true;
            throw OeException.fromIoException(e, displayPath());
        }
    }
}
