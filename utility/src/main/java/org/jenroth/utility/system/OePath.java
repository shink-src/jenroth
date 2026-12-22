package org.jenroth.utility.system;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.jenroth.utility.string.Ascii;

/**
 * The vocabulary type for native paths, corresponds to {@code Path} and {@code PathView} in the C++ code. All lexical
 * operations are implemented here, everything that asks the OS lives in {@link Fs}.
 * <p>
 * On Windows both slashes separate components, and a path keeps whichever it was given until {@link #normalized} spells
 * them all as {@code /}. On POSIX a backslash is an ordinary character in a file name. An empty path names nothing.
 *
 * @param str                               Path string.
 */
public record OePath(String str) implements Comparable<OePath> {
    public static final boolean IS_WINDOWS = System.getProperty("os.name").startsWith("Windows");
    public static final OePath EMPTY = new OePath("");

    private static final char SEPARATOR = '/'; // How normalized() and the joins spell a separator.

    /**
     * A segment of a path, as handed out by {@link #split}.
     *
     * @param value                         Segment text.
     * @param start                         Offset of the segment in the path string.
     */
    public record Segment(String value, int start) {
        public int end() {
            return start + value.length();
        }

        @Override
        public String toString() {
            return value;
        }
    }

    private enum RootKind {
        PATH_ROOT_NONE, // No root name, as in "x" and "/x", and every path on POSIX.
        PATH_ROOT_DRIVE, // A drive letter, "C:".
        PATH_ROOT_UNC, // A network share, "//server/share".
        PATH_ROOT_EXTENDED, // An extended-length or device prefix, "//?/C:", "//?/UNC/server/share" or "//./COM1".
    }

    // "size" is that of the root name alone, rootEnd() adds the root directory.
    private record Root(RootKind kind, boolean hasRootDirectory, int size) {
        boolean isAbsolute() {
            if (IS_WINDOWS)
                return kind == RootKind.PATH_ROOT_DRIVE ? hasRootDirectory : kind != RootKind.PATH_ROOT_NONE;
            return hasRootDirectory; // "C:x" and "/x" are relative on Windows.
        }

        int rootEnd() {
            return size + (hasRootDirectory ? 1 : 0);
        }
    }

    public static OePath of(String path) {
        return path.isEmpty() ? EMPTY : new OePath(path);
    }

    public static OePath fromNio(Path path) {
        return of(path.toString());
    }

    /**
     * @return                              This path as a {@link Path}. Throws {@code InvalidPathException} for strings
     *                                      the OS can't represent.
     */
    public Path toNio() {
        // Win32 only recognizes a literal "\\?\", and Java's parser rejects the forward slash spelling.
        if (IS_WINDOWS && isExtended(str))
            return Path.of(str.replace('/', '\\'));
        return Path.of(str);
    }

    public boolean isEmpty() {
        return str.isEmpty();
    }

    /** This path with unpaired surrogates replaced with U+FFFD, for displaying to the user. */
    public String displayString() {
        StringBuilder result = new StringBuilder(str.length());
        str.codePoints().forEach(c -> result.appendCodePoint(c >= 0xD800 && c <= 0xDFFF ? 0xFFFD : c));
        return result.toString();
    }

    /**
     * @param extension                     New extension, with or without the leading dot. Pass an empty string to drop
     *                                      the extension.
     * @return                              This path with the last extension replaced. A dotfile such as
     *                                      {@code ".bashrc"}, or a name like {@code "..."} whose stem would be all
     *                                      dots, has no extension.
     */
    public OePath withExtension(String extension) {
        Root root = parseRoot(str);
        int nameOffset = fileNameOffset(str, root);

        int extensionOffset = extensionOffset(str, nameOffset);
        StringBuilder result = new StringBuilder(extensionOffset < 0 ? str : str.substring(0, extensionOffset));
        if (extension.isEmpty())
            return of(result.toString());

        if (nameOffset == str.length() && !str.isEmpty() && !isPathSeparator(str.charAt(str.length() - 1)))
            result.append(SEPARATOR); // A bare root name like "C:" has no file name, so this starts one.
        if (extension.charAt(0) != '.')
            result.append('.');
        result.append(extension);
        return of(result.toString());
    }

    /** The root name and root directory this path starts with, empty if there are none. */
    public String root() {
        return str.substring(0, parseRoot(str).rootEnd());
    }

    /**
     * @return                              This path in lexical normal form: separators spelled {@code /}, single and
     *                                      with no trailing one past the root, no {@code .} segments, and {@code ..}
     *                                      collapsed where it can be. A path that collapses to nothing becomes
     *                                      {@code "."}, and only the empty path stays empty.
     */
    public OePath normalized() {
        return of(normalizePath(str));
    }

    public boolean isNormalized() {
        return isNormalizedPath(str);
    }

    /** What follows the last separator and the root. */
    public String name() {
        return str.substring(fileNameOffset(str, parseRoot(str)));
    }

    /** The extension of the file name with its leading dot, empty if there is none. */
    public String extension() {
        int offset = extensionOffset(str, fileNameOffset(str, parseRoot(str)));
        return offset < 0 ? "" : str.substring(offset);
    }

    public String stem() {
        String name = name();
        return name.substring(0, name.length() - extension().length());
    }

    /**
     * Lexical parent, which keeps the root. The parent of {@code "a"} and of {@code ".."} is {@code "."}, of
     * {@code "a/"} is {@code "a"}, and of {@code "/a"} and {@code "/"} is {@code "/"}.
     */
    public OePath parent() {
        String result = str.substring(0, parentEnd(str));
        if (result.isEmpty() && !str.isEmpty())
            return of(".");
        return of(result);
    }

    /** The segments after the root. Runs of separators count as one, so there are no empty segments. */
    public List<Segment> split() {
        return split(str, parseRoot(str).rootEnd());
    }

    /** The rest of this path, starting at {@code segment}. */
    public OePath tailAt(Segment segment) {
        return of(str.substring(segment.start()));
    }

    /**
     * @param segment                       Segment of this path, or null.
     * @return                              The rest of this path after {@code segment} and the separators that follow
     *                                      it, or all of it after the root for a null {@code segment}.
     */
    public OePath tailAfter(Segment segment) {
        int from = segment == null ? parseRoot(str).rootEnd() : segment.end();
        return of(str.substring(skipPathSeparators(str, from)));
    }

    /**
     * @param segment                       Segment of this path, or null.
     * @return                              This path up to the end of {@code segment}, or just the root for a null
     *                                      {@code segment}.
     */
    public OePath headAt(Segment segment) {
        return of(segment == null ? root() : str.substring(0, segment.end()));
    }

    /**
     * @return                              This path up to {@code segment}, without the separators before it, but never
     *                                      shorter than the root.
     */
    public OePath headBefore(Segment segment) {
        int rootSize = root().length();
        int end = segment.start();
        while (end > rootSize && isPathSeparator(str.charAt(end - 1)))
            end--;
        return of(str.substring(0, end));
    }

    /**
     * Joins two paths, {@code operator/} in C++. Adds exactly one separator between them, so {@code "a"} joined with
     * {@code "b"} is {@code "a/b"}, and {@code "a"} joined with {@code ""} is {@code "a/"}. An empty head adds none. A
     * tail that is absolute or names another root replaces the head, and one like {@code "/b"} keeps only the root name
     * of the head.
     */
    public OePath resolve(OePath tail) {
        return joinPaths(str, tail.str);
    }

    public OePath resolve(String tail) {
        return joinPaths(str, tail);
    }

    @Override
    public int compareTo(OePath other) {
        // Code point order, which is the byte order of the UTF-8 spelling.
        int length = Math.min(str.length(), other.str.length());
        for (int i = 0; i < length;) {
            int l = str.codePointAt(i);
            int r = other.str.codePointAt(i);
            if (l != r)
                return Integer.compare(l, r);
            i += Character.charCount(l);
        }
        return Integer.compare(str.length(), other.str.length());
    }

    @Override
    public String toString() {
        return str;
    }

    public static boolean isPathSeparator(char c) {
        return c == '/' || (IS_WINDOWS && c == '\\');
    }

    private static int findPathSeparator(String path, int from) {
        for (int i = from; i < path.length(); i++)
            if (isPathSeparator(path.charAt(i)))
                return i;
        return path.length();
    }

    private static int findLastPathSeparator(String path) {
        for (int i = path.length() - 1; i >= 0; i--)
            if (isPathSeparator(path.charAt(i)))
                return i;
        return -1;
    }

    private static int skipPathSeparators(String path, int from) {
        while (from < path.length() && isPathSeparator(path.charAt(from)))
            from++;
        return from;
    }

    private static List<Segment> split(String path, int from) {
        List<Segment> result = new ArrayList<>();
        int start = skipPathSeparators(path, from);
        while (start < path.length()) {
            int end = findPathSeparator(path, start);
            result.add(new Segment(path.substring(start, end), start));
            start = skipPathSeparators(path, end);
        }
        return result;
    }

    private static boolean isExtended(String path) {
        return path.length() >= 4 && isPathSeparator(path.charAt(0)) && isPathSeparator(path.charAt(1))
                && (path.charAt(2) == '?' || path.charAt(2) == '.') && isPathSeparator(path.charAt(3));
    }

    // Win32 roots a UNC path at the share, so "//server/share" is one root name. POSIX has no root names.
    private static Root parseRoot(String path) {
        RootKind kind = RootKind.PATH_ROOT_NONE;
        int size = 0;
        if (IS_WINDOWS) {
            if (path.length() >= 2 && isAsciiAlpha(path.charAt(0)) && path.charAt(1) == ':') {
                kind = RootKind.PATH_ROOT_DRIVE;
                size = 2;
            } else if (path.length() >= 3 && isPathSeparator(path.charAt(0)) && isPathSeparator(path.charAt(1))
                    && !isPathSeparator(path.charAt(2))) {
                boolean isExtended = isExtended(path);
                kind = isExtended ? RootKind.PATH_ROOT_EXTENDED : RootKind.PATH_ROOT_UNC;

                // The extended-length spelling of a share, "//?/UNC/server/share", is two components longer. Win32
                // takes it after "//./" as well, and reads "UNC" in any case.
                boolean isExtendedUnc = isExtended && path.length() >= 8
                        && Ascii.noCaseStartsWith(path.substring(4), "UNC") && isPathSeparator(path.charAt(7));
                int components = isExtendedUnc ? 4 : 2;

                int end = 1; // The second leading slash, which is the separator before the first component.
                for (int i = 0; i < components; i++) {
                    int start = end + 1;
                    while (!isExtended && start < path.length() && isPathSeparator(path.charAt(start)))
                        start++; // Win32 collapses doubled separators in a plain UNC root, but not after "//?/".
                    if (start >= path.length())
                        break; // A missing component ends the root name early, as in a bare "//server".
                    end = findPathSeparator(path, start);
                }
                size = end;
            }
        }
        boolean hasRootDirectory = path.length() > size && isPathSeparator(path.charAt(size));
        return new Root(kind, hasRootDirectory, size);
    }

    private static boolean isAsciiAlpha(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    private static int fileNameOffset(String path, Root root) {
        int separatorPos = findLastPathSeparator(path);
        return Math.max(separatorPos + 1, root.size);
    }

    // Offset of the extension's dot, or -1 if there is none.
    private static int extensionOffset(String path, int nameOffset) {
        String fileName = path.substring(nameOffset);

        int dotPos = fileName.lastIndexOf('.');
        if (dotPos <= 0)
            return -1; // A leading dot doesn't start an extension, as in ".bashrc".

        if (fileName.substring(0, dotPos).chars().allMatch(c -> c == '.'))
            return -1; // A name like "..." has none, dropping one would leave "..".

        return nameOffset + dotPos;
    }

    // Win32 collapses doubled separators in a plain UNC root, so "//server//x" gives "//server/x", but not after
    // "//?/".
    private static String normalRootName(String path, Root root) {
        String name = path.substring(0, root.size);
        if (root.kind == RootKind.PATH_ROOT_UNC)
            return "//" + String.join("/", split(name, 2).stream().map(Segment::value).toList());
        return IS_WINDOWS ? name.replace('\\', SEPARATOR) : name;
    }

    private static String normalizePath(String path) {
        String result;
        String input = path;
        List<String> segments = new ArrayList<>();
        while (true) {
            Root root = parseRoot(input);

            segments.clear();
            for (Segment segment : split(input, root.rootEnd())) {
                String value = segment.value();
                if (value.equals("."))
                    continue;

                if (value.equals("..")) {
                    if (!segments.isEmpty() && !segments.getLast().equals("..")) {
                        segments.removeLast();
                        continue;
                    }
                    if (root.hasRootDirectory)
                        continue; // Nothing is above a root directory, so "/.." is "/".
                }

                segments.add(value);
            }

            StringBuilder normal = new StringBuilder(normalRootName(input, root));
            int normalRootEnd = normal.length() + (root.hasRootDirectory ? 1 : 0);
            if (root.hasRootDirectory)
                normal.append(SEPARATOR);
            normal.append(String.join("/", segments));

            // Dropping the leading segments can turn the first remaining one into a drive, and "./C:." becomes "C:.",
            // whose "." only goes away on another pass.
            result = normal.toString();
            if (parseRoot(result).rootEnd() == normalRootEnd)
                break;
            input = result;
        }

        if (result.isEmpty() && !path.isEmpty())
            return "."; // An empty path names nothing, while this one names the current directory.
        return result;
    }

    private static boolean isNormalizedPath(String path) {
        if (path.equals("."))
            return true;

        if (IS_WINDOWS && path.indexOf('\\') >= 0)
            return false;

        Root root = parseRoot(path);
        if (root.kind == RootKind.PATH_ROOT_UNC && path.substring(2, root.size).contains("//"))
            return false;

        String tail = path.substring(root.rootEnd());
        if (tail.isEmpty())
            return true;
        if (tail.charAt(tail.length() - 1) == SEPARATOR)
            return false;

        boolean leading = true;
        for (String segment : tail.split("/", -1)) {
            if (segment.isEmpty() || segment.equals("."))
                return false;

            if (segment.equals("..")) {
                if (root.hasRootDirectory || !leading)
                    return false;
            } else {
                leading = false;
            }
        }
        return true;
    }

    private static int parentEnd(String path) {
        Root root = parseRoot(path);
        int end = fileNameOffset(path, root);
        while (end > root.rootEnd() && isPathSeparator(path.charAt(end - 1)))
            end--;
        return end;
    }

    // How much of "head" a join keeps. A run of trailing separators shrinks to its first one, or to the root directory
    // if it reaches it, so that "//" joined with "x" doesn't become the "//x" of a UNC root on Windows.
    private static int joinedHeadSize(String head) {
        Root root = parseRoot(head);
        int end = head.length();
        while (end > root.rootEnd() && isPathSeparator(head.charAt(end - 1)))
            end--;
        if (end < head.length() && end > 0 && !isPathSeparator(head.charAt(end - 1)))
            end++; // Keep the first separator of the run, spelled as given.
        return end;
    }

    private static OePath joinPaths(String head, String tail) {
        Root headRoot = parseRoot(head);
        Root tailRoot = parseRoot(tail);
        String headRootName = head.substring(0, headRoot.size);
        String tailRootName = tail.substring(0, tailRoot.size);
        boolean tailNamesAnotherRoot = !tailRootName.isEmpty()
                && !Ascii.noCaseEquals(tailRootName, headRootName); // "c:" is "C:".

        if (tailRoot.isAbsolute() || tailNamesAnotherRoot)
            return of(tail);

        StringBuilder result = new StringBuilder(head.length() + 1 + tail.length());
        if (tailRoot.hasRootDirectory) {
            assert tailRootName.isEmpty();
            result.append(headRootName); // Win32 resolves "/b" on the current drive, so it keeps the head's root name.
        } else {
            result.append(head, 0, joinedHeadSize(head));
            if (!result.isEmpty() && !isPathSeparator(result.charAt(result.length() - 1)))
                result.append(SEPARATOR); // "C:" joined with "x" is "C:/x" and not the drive-relative "C:x".
        }

        result.append(tail, tailRoot.size, tail.length());
        return of(result.toString());
    }
}
