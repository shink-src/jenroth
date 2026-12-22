package org.jenroth.utility.system;

import java.util.Comparator;

/**
 * Entry of a directory listing. Entries sort by name, and files go before directories of the same name.
 *
 * @param name                              File name.
 * @param type                              File type, never invalid when returned from {@link Fs#ls}.
 */
public record DirectoryEntry(String name, FileType type) implements Comparable<DirectoryEntry> {
    private static final Comparator<DirectoryEntry> COMPARATOR =
            Comparator.comparing((DirectoryEntry e) -> OePath.of(e.name)).thenComparing(DirectoryEntry::type);

    @Override
    public int compareTo(DirectoryEntry other) {
        return COMPARATOR.compare(this, other);
    }
}
