package org.jenroth.utility;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.AccessDeniedException;

import org.junit.jupiter.api.Test;

class ExceptionTest {
    @Test
    void ThrowFromErrno() {
        // An access error should give the path, then permission denied.
        OeException e = OeException.fromIoException(new AccessDeniedException("file.txt"), "file.txt");
        assertTrue(e.getMessage().contains("file.txt: Permission denied"), e.getMessage());
    }
}
