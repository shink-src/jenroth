package org.jenroth.library.filesystem.trie;

import org.jenroth.library.filesystem.NormalPathView;
import org.jenroth.utility.system.OePath;

/**
 * Trie map from an accessible {@link NormalPathView} to {@code T}. An empty path names {@code base}, or the root when
 * no {@code base} is given.
 * <p>
 * Each node can contain a value, even if it's not a leaf node. If the user needs a trie that only contains values in
 * the leaf nodes, then it's up to the user to maintain this invariant.
 * <p>
 * The only invariant maintained by {@code FileSystemTrie} is that it automatically drops all nodes that don't lie on a
 * path to a value node. This means, for example, that the following code will leave the trie empty:
 * <pre>{@code
 * FileSystemTrie<Boolean> trie = new FileSystemTrie<>();
 * trie.insertOrAssign(new NormalPath("a/b/c"), true);
 * trie.erase(new NormalPath("a/b"));
 * // trie is now empty, trie.find(new NormalPath("a")) will return null.
 * }</pre>
 * <p>
 * Note that the interface of {@code FileSystemTrie} is a bit different from what one would expect a map-like class to
 * offer. We are directly exposing the fact that {@code FileSystemTrie} is a tree. For example, {@code erase} removes
 * subtrees. A more STL-like interface would expose something like {@code equal_range} to get a subtree, and a two-arg
 * {@code erase} to drop it, but that's just adding complexity where it's not warranted.
 */
public final class FileSystemTrie<T> {
    /**
     * @param node                          Deepest existing node on the walked path.
     * @param tail                          The part of the walked path that's missing, empty if nothing is.
     */
    public record WalkResult<T>(FileSystemTrieNode<T> node, NormalPathView tail) {}

    private final FileSystemTrieNode<T> _root = new FileSystemTrieNode<>(null, "");

    public FileSystemTrieNode<T> root() {
        return _root;
    }

    public FileSystemTrieNode<T> find(FileSystemTrieNode<T> base, NormalPathView relativePath) {
        assert base != null && relativePath.isAccessible();

        for (OePath.Segment segment : relativePath.split()) {
            base = base.child(segment.value());
            if (base == null)
                return null;
        }

        return base;
    }

    public FileSystemTrieNode<T> find(NormalPathView path) {
        return find(root(), path);
    }

    /**
     * @param base                          Node to start at.
     * @param relativePath                  Path to follow from {@code base}.
     * @return                              Deepest existing node on {@code relativePath}, and what's missing.
     */
    public WalkResult<T> walk(FileSystemTrieNode<T> base, NormalPathView relativePath) {
        assert base != null && relativePath.isAccessible();

        for (OePath.Segment segment : relativePath.split()) {
            FileSystemTrieNode<T> child = base.child(segment.value());
            if (child == null)
                return new WalkResult<>(base, relativePath.tailAt(segment));
            base = child;
        }

        return new WalkResult<>(base, new NormalPathView());
    }

    public WalkResult<T> walk(NormalPathView path) {
        return walk(root(), path);
    }

    /**
     * @param base                          Node to start at.
     * @param relativePath                  Path of the node to erase, relative to {@code base}.
     * @return                              Whether the node existed.
     */
    public boolean erase(FileSystemTrieNode<T> base, NormalPathView relativePath) {
        assert base != null;

        base = find(base, relativePath);
        if (base == null)
            return false;

        base._children.clear();
        base._value = null;
        base._hasValue = false;
        prune(base);
        return true;
    }

    public boolean erase(FileSystemTrieNode<T> node) {
        return erase(node, new NormalPathView());
    }

    public boolean erase(NormalPathView path) {
        return erase(root(), path);
    }

    /**
     * Drops everything below the node at {@code relativePath}, keeping its value.
     *
     * @param base                          Node to start at.
     * @param relativePath                  Path of the node to chop, relative to {@code base}.
     */
    public void chop(FileSystemTrieNode<T> base, NormalPathView relativePath) {
        assert base != null;

        base = find(base, relativePath);
        if (base == null)
            return;

        base._children.clear();
        prune(base);
    }

    public void chop(FileSystemTrieNode<T> node) {
        chop(node, new NormalPathView());
    }

    public void chop(NormalPathView path) {
        chop(root(), path);
    }

    public FileSystemTrieNode<T> insertOrAssign(FileSystemTrieNode<T> base, NormalPathView relativePath, T value) {
        assert base != null;

        base = grow(base, relativePath);
        base._value = value;
        base._hasValue = true;
        return base;
    }

    public FileSystemTrieNode<T> insertOrAssign(NormalPathView path, T value) {
        return insertOrAssign(root(), path, value);
    }

    public void clear() {
        erase(root());
    }

    public boolean isEmpty() {
        return !root().hasValue() && root().children().isEmpty();
    }

    private void prune(FileSystemTrieNode<T> node) {
        while (node._children.isEmpty() && !node._hasValue && node != _root) {
            FileSystemTrieNode<T> parent = node._parent;
            parent._children.remove(node._key);
            node = parent;
        }
    }

    private FileSystemTrieNode<T> grow(FileSystemTrieNode<T> base, NormalPathView relativePath) {
        assert base != null && relativePath.isAccessible();

        for (OePath.Segment segment : relativePath.split()) {
            FileSystemTrieNode<T> child = base.child(segment.value());
            if (child == null) {
                child = new FileSystemTrieNode<>(base, segment.value());
                base._children.put(segment.value(), child);
            }
            base = child;
        }

        return base;
    }
}
