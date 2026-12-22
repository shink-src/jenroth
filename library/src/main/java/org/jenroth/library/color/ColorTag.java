package org.jenroth.library.color;

import org.jenroth.utility.string.Format;

/**
 * Color introducer, printed with the {@code {::}} format spec as {@code \f} followed by the 5-digit 16-bit color.
 *
 * @see Color#tag()
 */
public record ColorTag(Color color) implements Format.Custom {
    @Override
    public String formatSpec(String spec) {
        if (!spec.equals(":"))
            throw new IllegalArgumentException("ColorTag needs {::} format specifier");
        return Format.format("\f{:05}", color.c16());
    }
}
