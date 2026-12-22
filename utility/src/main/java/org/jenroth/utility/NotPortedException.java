package org.jenroth.utility;

/**
 * Thrown by every declaration that exists in Java but whose C++ body isn't ported yet.
 */
public class NotPortedException extends OeException {
    public NotPortedException(String what) {
        super("Not ported yet: {}", what);
    }
}
