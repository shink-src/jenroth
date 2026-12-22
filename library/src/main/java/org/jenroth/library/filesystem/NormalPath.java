package org.jenroth.library.filesystem;

import org.jenroth.utility.system.OePath;

/**
 * A path inside a {@link FileSystem}, in the normal form the file system layer works in. A backslash is a separator on
 * every platform, and {@code .}, {@code ..} and repeated separators are folded. The root is {@code ""}, so {@code "."}
 * and {@code "a/.."} normalize to it, and {@code ..} stops there, so {@code "../a"} is {@code "a"}.
 * <p>
 * This is the file system layer's own type, for {@link FileSystem} implementations. Code outside the layer passes and
 * stores an {@link OePath}.
 */
public final class NormalPath extends NormalPathView {
    public NormalPath() {
    }

    public NormalPath(OePath path) {
        super(normalize(path.str()));
    }

    public NormalPath(String path) {
        super(normalize(path));
    }

    private static OePath normalize(String string) {
        OePath path = OePath.of(string.replace('\\', '/'));
        if (!path.isNormalized())
            path = path.normalized();

        if (!path.root().isEmpty())
            return path;

        String rest = path.str();
        while (rest.equals("..") || rest.startsWith("../")) // After normalized() any ".." left is at the start.
            rest = rest.substring(rest.length() > 2 ? 3 : 2);
        if (rest.equals("."))
            rest = "";
        if (rest.length() != path.str().length()) {
            path = OePath.of(rest);

            if (OePath.IS_WINDOWS && !path.isNormalized())
                path = path.normalized(); // Dropping the ".." can expose a drive, as in "../C:.".
        }
        return path;
    }
}
