package org.jenroth.library.filesystem;

import java.util.List;

import org.jenroth.utility.system.OePath;

/**
 * A path in the normal form the file system layer works in. It comes from a {@link NormalPath}, a tail of another
 * {@code NormalPathView} or {@link #fromNormalSegment}, so a method that takes one can rely on it being normal. It can
 * be inaccessible, see {@link #isAccessible}. An empty view names the root.
 */
public class NormalPathView {
    private final OePath _path;

    public NormalPathView() {
        _path = OePath.EMPTY;
    }

    NormalPathView(OePath path) {
        _path = path;
    }

    /**
     * @param segment                       A single segment of a normal path, so not {@code .} or {@code ..}, and
     *                                      without separators.
     * @return                              View over {@code segment}.
     */
    public static NormalPathView fromNormalSegment(String segment) {
        assert !segment.isEmpty() && !segment.equals(".") && !segment.equals("..");
        assert segment.indexOf('/') < 0 && segment.indexOf('\\') < 0;
        return new NormalPathView(OePath.of(segment));
    }

    public OePath path() {
        return _path;
    }

    public String str() {
        return _path.str();
    }

    public boolean isEmpty() {
        return _path.isEmpty();
    }

    public String displayString() {
        return _path.displayString();
    }

    /**
     * @return                              Whether a file system can reach this path. It can't if the path has a root
     *                                      of its own, as {@code "/a"} does. On Windows it also can't if a segment starts
     *                                      with a drive, as in {@code "a/c:b"}, because the tail at that segment has a
     *                                      root of its own.
     */
    public boolean isAccessible() {
        if (!_path.root().isEmpty())
            return false;

        if (OePath.IS_WINDOWS)
            for (OePath.Segment segment : split())
                if (!OePath.of(segment.value()).root().isEmpty())
                    return false;

        return true;
    }

    public List<OePath.Segment> split() {
        return _path.split();
    }

    public NormalPathView tailAt(OePath.Segment segment) {
        return new NormalPathView(_path.tailAt(segment));
    }

    public NormalPathView tailAfter(OePath.Segment segment) {
        return new NormalPathView(_path.tailAfter(segment));
    }

    /**
     * {@code operator/} in C++.
     *
     * @param tail                          Path to append, must be accessible. This path must be accessible too.
     * @return                              This path and {@code tail} joined, in normal form.
     */
    public NormalPath resolve(NormalPathView tail) {
        assert isAccessible() && tail.isAccessible();

        return new NormalPath(tail.isEmpty() ? _path : _path.resolve(tail._path)); // OePath gives "a/" for "a" / "".
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof NormalPathView view && _path.equals(view._path);
    }

    @Override
    public int hashCode() {
        return _path.hashCode();
    }

    @Override
    public String toString() {
        return _path.str();
    }
}
