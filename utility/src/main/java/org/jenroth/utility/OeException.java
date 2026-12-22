package org.jenroth.utility;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;

import org.jenroth.utility.string.Format;

/**
 * The port of C++ {@code Exception}. The message is formatted with {@link Format}.
 */
public class OeException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public OeException(String format, Object... args) {
        super(Format.format(format, args));
    }

    public OeException(Throwable cause, String format, Object... args) {
        super(Format.format(format, args), cause);
    }

    /**
     * @param error                         I/O error.
     * @param arg                           What the error is about, usually a path.
     * @return                              Exception with the message {@code "arg: reason"}.
     */
    public static OeException fromIoException(IOException error, String arg) {
        String reason = switch (error) {
            case NoSuchFileException e -> "No such file or directory";
            case AccessDeniedException e -> "Permission denied";
            case FileAlreadyExistsException e -> "File exists";
            case DirectoryNotEmptyException e -> "Directory not empty";
            case NotDirectoryException e -> "Not a directory";
            default -> error.getMessage();
        };
        return new OeException(error, "{}: {}", arg, reason);
    }
}
