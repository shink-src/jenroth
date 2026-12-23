package org.jenroth.library.filesystem;

import org.jenroth.utility.IntEnum;

/**
 * Naming is {@code FS_<OP>_FAILED_<REASON>}. {@code *_PATH_NOT_ACCESSIBLE} means that
 * {@link NormalPathView#isAccessible} refused the path.
 */
public enum FileSystemError implements IntEnum {
    FS_LS_FAILED_PATH_DOESNT_EXIST(0),
    FS_LS_FAILED_PATH_IS_FILE(1),
    FS_LS_FAILED_PATH_NOT_ACCESSIBLE(2),

    FS_READ_FAILED_PATH_NOT_READABLE(3),
    FS_READ_FAILED_PATH_DOESNT_EXIST(4),
    FS_READ_FAILED_PATH_IS_DIR(5),
    FS_READ_FAILED_PATH_NOT_ACCESSIBLE(6),

    FS_WRITE_FAILED_PATH_NOT_WRITEABLE(7), // E.g. on a read-only filesystem.
    FS_WRITE_FAILED_FILE_IN_PATH(8), // Writing to "a/b.txt/c" where "a/b.txt" is an existing file.
    FS_WRITE_FAILED_PATH_IS_DIR(9),
    FS_WRITE_FAILED_PATH_NOT_ACCESSIBLE(10),

    FS_REMOVE_FAILED_PATH_NOT_WRITEABLE(11), // E.g. is root.
    FS_REMOVE_FAILED_PATH_NOT_ACCESSIBLE(12);

    private final int value;

    FileSystemError(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static FileSystemError of(int value) {
        return IntEnum.of(FileSystemError.class, value);
    }
}
