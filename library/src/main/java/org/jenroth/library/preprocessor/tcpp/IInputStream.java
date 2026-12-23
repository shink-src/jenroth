package org.jenroth.library.preprocessor.tcpp;

/**
 * The interface describes the functionality that all input streams should provide.
 *
 * <p>Translated from <a href="https://github.com/bnoazx005/tcpp">tcpp</a> by Ildar Kasimov, licensed under the Apache
 * License 2.0, see the {@code LICENSE} resource of this package. Streams carry bytes as ISO-8859-1 chars.
 */
public interface IInputStream {
    String readLine();

    boolean hasNextLine();
}
