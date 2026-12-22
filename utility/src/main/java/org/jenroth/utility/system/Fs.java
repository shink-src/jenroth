package org.jenroth.utility.system;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.DosFileAttributeView;
import java.util.ArrayList;
import java.util.List;

import org.jenroth.utility.OeException;

/**
 * File system operations, {@code namespace fs} in the C++ code. Relative paths resolve against the directory the JVM
 * was started in.
 */
public final class Fs {
    /**
     * @param head                          The longest existing prefix of a walked path.
     * @param tail                          The part that doesn't exist, starting at its first segment.
     */
    public record WalkResult(OePath head, OePath tail) {}

    /** @return                             Whether {@code path} exists. Errors read as a missing path. */
    public static boolean exists(OePath path) {
        if (path.isEmpty())
            return false;

        try {
            return Files.exists(path.toNio());
        } catch (InvalidPathException e) {
            return false;
        }
    }

    /**
     * @param path                          Path to stat.
     * @return                              Stats for {@code path}, or {@link FileStat#INVALID} on errors, for an empty
     *                                      path, or if {@code path} is neither a file nor a directory.
     */
    public static FileStat stat(OePath path) {
        if (path.isEmpty())
            return FileStat.INVALID;

        try {
            BasicFileAttributes attributes = Files.readAttributes(path.toNio(), BasicFileAttributes.class);
            if (attributes.isRegularFile())
                return new FileStat(FileType.FILE_REGULAR, attributes.size());
            if (attributes.isDirectory())
                return new FileStat(FileType.FILE_DIRECTORY, 0);
            return FileStat.INVALID;
        } catch (IOException | InvalidPathException e) {
            return FileStat.INVALID;
        }
    }

    /**
     * Splits {@code path} into its longest existing prefix and the rest. Prefixes are checked one segment at a time, so
     * a file in the middle of {@code path} ends the prefix, and {@code "games.lod/d.odm"} splits into
     * {@code "games.lod"} and {@code "d.odm"}. Errors read as a missing path. Trailing separators are not checked.
     *
     * @param path                          Path to walk.
     * @return                              Existing prefix without trailing separators, and the rest. A root is taken
     *                                      to exist without a check.
     */
    public static WalkResult walk(OePath path) {
        OePath.Segment lastSegment = null;
        for (OePath.Segment segment : path.split()) {
            if (!exists(path.headAt(segment)))
                return new WalkResult(path.headBefore(segment), path.tailAt(segment));
            lastSegment = segment;
        }

        return new WalkResult(path.headAt(lastSegment), OePath.EMPTY);
    }

    /**
     * Lists a directory. Entries that can't be stat'ed are skipped, and a directory that can't be opened lists as
     * empty, so the result is always in sync with what {@link #stat} returns.
     *
     * @param path                          Path to a directory to list.
     * @return                              Directory entries, in unspecified order.
     * @throws OeException                  If {@code path} isn't a directory.
     */
    public static List<DirectoryEntry> ls(OePath path) {
        checkNotEmpty("list", path);

        List<DirectoryEntry> result = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(path.toNio())) {
            for (Path child : stream) {
                FileStat childStat = stat(OePath.fromNio(child));
                if (childStat.isValid())
                    result.add(new DirectoryEntry(child.getFileName().toString(), childStat.type()));
            }
        } catch (IOException | InvalidPathException e) {
            if (stat(path).type() != FileType.FILE_DIRECTORY)
                throw error("list", path, e);
        } catch (DirectoryIteratorException e) {
            // Errors past the first entry are most likely permissions-related, and stat and exists ignore them too.
        }
        return result;
    }

    /**
     * Removes the file or directory at {@code path}. A directory is removed with everything that's in it. Links are
     * removed, and not followed.
     *
     * @param path                          Path to remove.
     * @return                              Whether anything was removed. {@code false} for an empty path.
     * @throws OeException                  On errors, e.g. missing permissions.
     */
    public static boolean remove(OePath path) {
        if (path.isEmpty())
            return false;

        try {
            Path nioPath = path.toNio();
            if (!Files.exists(nioPath, LinkOption.NOFOLLOW_LINKS))
                return false;

            removeAll(nioPath);
            return true;
        } catch (NoSuchFileException e) {
            return false;
        } catch (IOException | InvalidPathException | DirectoryIteratorException e) {
            throw error("remove", path, e);
        }
    }

    /**
     * Creates the directory at {@code path}, along with all missing parents. Does nothing if it already exists.
     *
     * @param path                          Path to the directory to create.
     * @throws OeException                  On errors, and for an empty path.
     */
    public static void mkdirs(OePath path) {
        checkNotEmpty("create", path);

        try {
            Files.createDirectories(path.toNio());
        } catch (IOException | InvalidPathException e) {
            throw error("create", path, e);
        }
    }

    public static OePath cwd() {
        return OePath.of(System.getProperty("user.dir"));
    }

    public static OePath tmp() {
        return OePath.of(System.getProperty("java.io.tmpdir"));
    }

    /**
     * @param path                          Path to resolve.
     * @return                              Absolute copy of {@code path}. A drive-relative {@code "C:x"} resolves
     *                                      against the current directory of drive C.
     * @throws OeException                  On errors, and for an empty path.
     */
    public static OePath absolute(OePath path) {
        checkNotEmpty("resolve", path);

        try {
            return OePath.fromNio(path.toNio().toAbsolutePath());
        } catch (InvalidPathException | java.io.IOError e) {
            throw error("resolve", path, e);
        }
    }

    // Like std::filesystem::remove_all, removes links and junctions without following them.
    private static void removeAll(Path path) throws IOException {
        BasicFileAttributes attributes =
                Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        if (attributes.isDirectory()) {
            // A Windows junction reads as a directory with isOther() set, and deleting it removes only the junction.
            // Other reparse points, like cloud storage folders, fail to delete while they have entries.
            if (attributes.isOther()) {
                try {
                    delete(path);
                    return;
                } catch (DirectoryNotEmptyException e) {
                    // Not a junction.
                }
            }

            try (DirectoryStream<Path> children = Files.newDirectoryStream(path)) {
                for (Path child : children)
                    removeAll(child);
            }
        }
        delete(path);
    }

    private static void delete(Path path) throws IOException {
        try {
            Files.delete(path);
        } catch (AccessDeniedException e) {
            // Java refuses to delete read-only files on Windows, std::filesystem deletes them.
            DosFileAttributeView view =
                    Files.getFileAttributeView(path, DosFileAttributeView.class, LinkOption.NOFOLLOW_LINKS);
            if (view == null || !view.readAttributes().isReadOnly())
                throw e;
            view.setReadOnly(false);
            Files.delete(path);
        }
    }

    private static void checkNotEmpty(String action, OePath path) {
        if (path.isEmpty())
            throw new OeException("Couldn't {} '{}': Invalid argument", action, path.displayString());
    }

    private static OeException error(String action, OePath path, Throwable cause) {
        return new OeException(cause, "Couldn't {} '{}': {}", action, path.displayString(), cause.getMessage());
    }

    private Fs() {
    }
}
