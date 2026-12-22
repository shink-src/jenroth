package org.jenroth.utility.system;

/**
 * @param type                              Type of the file.
 * @param size                              Size in bytes, always zero for directories.
 */
public record FileStat(FileType type, long size) {
    public static final FileStat INVALID = new FileStat(FileType.FILE_INVALID, 0);

    public boolean isValid() {
        return type != FileType.FILE_INVALID;
    }
}
