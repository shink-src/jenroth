package org.jenroth.library.filesystem.dump;

import java.util.Arrays;
import java.util.Objects;

import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.system.FileType;

public final class FileSystemDumpEntry {
    private final String _path;
    private final FileType _type;
    private final Blob _content; // If it's a regular file.

    public FileSystemDumpEntry(String path, FileType type) {
        this(path, type, new Blob());
    }

    public FileSystemDumpEntry(String path, FileType type, Blob content) {
        assert type == FileType.FILE_REGULAR || type == FileType.FILE_DIRECTORY;
        assert content.isEmpty() || type == FileType.FILE_REGULAR;
        _path = path;
        _type = type;
        _content = content;
    }

    public FileSystemDumpEntry(String path, FileType type, String content) {
        this(path, type, content.isEmpty() ? new Blob() : Blob.fromString(content));
    }

    public String path() {
        return _path;
    }

    public FileType type() {
        return _type;
    }

    public Blob content() {
        return _content;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof FileSystemDumpEntry entry && _path.equals(entry._path) && _type == entry._type
                && Arrays.equals(_content.toByteArray(), entry._content.toByteArray());
    }

    @Override
    public int hashCode() {
        return Objects.hash(_path, _type, Arrays.hashCode(_content.toByteArray()));
    }

    @Override
    public String toString() {
        String result = "\"" + _path + "\"";
        if (_type == FileType.FILE_REGULAR)
            result += ": \"" + _content.str() + "\"";
        return result;
    }
}
