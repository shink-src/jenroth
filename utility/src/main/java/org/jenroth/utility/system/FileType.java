package org.jenroth.utility.system;

public enum FileType {
    FILE_INVALID, // Returned by stat calls if the file doesn't exist, isn't a file or a directory, or can't be stat'ed.
    FILE_REGULAR,
    FILE_DIRECTORY,
}
