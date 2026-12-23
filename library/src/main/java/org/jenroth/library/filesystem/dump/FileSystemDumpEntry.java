package org.jenroth.library.filesystem.dump;

import java.util.Arrays;
import java.util.Objects;

import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.system.FileType;

public final class FileSystemDumpEntry {
    private final String path;
    private final FileType type;
    private final Blob content; // If it's a regular file.

    public FileSystemDumpEntry(String path, FileType type) {
        this(path, type, new Blob());
    }

    public FileSystemDumpEntry(String path, FileType type, Blob content) {
        assert type == FileType.FILE_REGULAR || type == FileType.FILE_DIRECTORY;
        assert content.isEmpty() || type == FileType.FILE_REGULAR;
        this.path = path;
        this.type = type;
        this.content = content;
    }

    public FileSystemDumpEntry(String path, FileType type, String content) {
        this(path, type, content.isEmpty() ? new Blob() : Blob.fromString(content));
    }

    public String path() {
        return path;
    }

    public FileType type() {
        return type;
    }

    public Blob content() {
        return content;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof FileSystemDumpEntry entry && path.equals(entry.path) && type == entry.type
                && Arrays.equals(content.toByteArray(), entry.content.toByteArray());
    }

    @Override
    public int hashCode() {
        return Objects.hash(path, type, Arrays.hashCode(content.toByteArray()));
    }

    @Override
    public String toString() {
        String result = "\"" + path + "\"";
        if (type == FileType.FILE_REGULAR)
            result += ": \"" + content.str() + "\"";
        return result;
    }
}
