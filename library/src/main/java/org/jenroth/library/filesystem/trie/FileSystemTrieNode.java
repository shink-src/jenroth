package org.jenroth.library.filesystem.trie;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Node of a {@link FileSystemTrie}. */
public final class FileSystemTrieNode<T> {
    final FileSystemTrieNode<T> _parent;

    /** Key in the parent node. It's only used for node removal, and is not exposed through getters. */
    final String _key;

    T _value;
    boolean _hasValue = false;

    final Map<String, FileSystemTrieNode<T>> _children = new LinkedHashMap<>();

    FileSystemTrieNode(FileSystemTrieNode<T> parent, String key) {
        _parent = parent;
        _key = key;
    }

    public boolean hasValue() {
        return _hasValue;
    }

    public T value() {
        assert _hasValue;
        return _value;
    }

    /** Replaces the value of a node that has one. */
    public void setValue(T value) {
        assert _hasValue;
        _value = value;
    }

    public Map<String, FileSystemTrieNode<T>> children() {
        return Collections.unmodifiableMap(_children);
    }

    public FileSystemTrieNode<T> child(String name) {
        return _children.get(name);
    }

    public FileSystemTrieNode<T> parent() {
        return _parent;
    }
}
