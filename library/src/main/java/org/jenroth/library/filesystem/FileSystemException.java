package org.jenroth.library.filesystem;

import org.jenroth.utility.OeException;
import org.jenroth.utility.string.Format;

public class FileSystemException extends OeException {
    /**
     * @param fs                            File system that failed.
     * @param error                         What failed.
     * @param path                          Path that failed, which may be inaccessible in {@code fs}.
     * @return                              Never returns, the return type lets callers write {@code throw raise(...)}.
     */
    public static FileSystemException raise(FileSystem fs, FileSystemError error, NormalPathView path) {
        throw new FileSystemException(fs, error, path);
    }

    private FileSystemException(FileSystem fs, FileSystemError error, NormalPathView path) {
        super("{}", formatMessage(fs, error, path));
    }

    private static String formatMessage(FileSystem fs, FileSystemError error, NormalPathView path) {
        String displayPath = fs.displayPath(path);
        return switch (error) {
            case FS_LS_FAILED_PATH_DOESNT_EXIST ->
                    Format.format("Could not list '{}' because the provided path doesn't exist.", displayPath);
            case FS_LS_FAILED_PATH_IS_FILE ->
                    Format.format("Could not list '{}' because the provided path is not a directory.", displayPath);
            case FS_LS_FAILED_PATH_NOT_ACCESSIBLE ->
                    Format.format("Could not list '{}' because the provided path is not accessible in '{}'.",
                            displayPath, fs.displayPath(new NormalPathView()));

            case FS_READ_FAILED_PATH_NOT_READABLE ->
                    Format.format("Could not read '{}' because the provided path is not readable.", displayPath);
            case FS_READ_FAILED_PATH_DOESNT_EXIST ->
                    Format.format("Could not read '{}' because the provided path doesn't exist.", displayPath);
            case FS_READ_FAILED_PATH_IS_DIR ->
                    Format.format("Could not read '{}' because the provided path is a directory.", displayPath);
            case FS_READ_FAILED_PATH_NOT_ACCESSIBLE ->
                    Format.format("Could not read '{}' because the provided path is not accessible in '{}'.",
                            displayPath, fs.displayPath(new NormalPathView()));

            case FS_WRITE_FAILED_PATH_NOT_WRITEABLE ->
                    Format.format("Could not write to '{}' because the provided path is not writeable.", displayPath);
            case FS_WRITE_FAILED_FILE_IN_PATH ->
                    Format.format("Could not write to '{}' because the provided path goes through an existing file.",
                            displayPath);
            case FS_WRITE_FAILED_PATH_IS_DIR ->
                    Format.format("Could not write to '{}' because the provided path is a directory.", displayPath);
            case FS_WRITE_FAILED_PATH_NOT_ACCESSIBLE ->
                    Format.format("Could not write to '{}' because the provided path is not accessible in '{}'.",
                            displayPath, fs.displayPath(new NormalPathView()));

            case FS_REMOVE_FAILED_PATH_NOT_WRITEABLE ->
                    Format.format("Could not remove '{}' because the provided path is not writeable.", displayPath);
            case FS_REMOVE_FAILED_PATH_NOT_ACCESSIBLE ->
                    Format.format("Could not remove '{}' because the provided path is not accessible in '{}'.",
                            displayPath, fs.displayPath(new NormalPathView()));
        };
    }
}
