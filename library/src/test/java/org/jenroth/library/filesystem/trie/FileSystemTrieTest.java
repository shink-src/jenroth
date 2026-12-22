package org.jenroth.library.filesystem.trie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.jenroth.library.filesystem.NormalPath;

class FileSystemTrieTest {
    @Test
    void AddRemove() {
        FileSystemTrie<Integer> trie = new FileSystemTrie<>();

        trie.insertOrAssign(new NormalPath("a/b/c"), 10);
        trie.insertOrAssign(new NormalPath("a/b/e/f/g"), 20);
        assertTrue(trie.erase(new NormalPath("a/b/e/f")));
        assertFalse(trie.erase(new NormalPath("a/b/e/f")));

        assertNotNull(trie.find(new NormalPath("a")));
        assertFalse(trie.find(new NormalPath("a")).hasValue());

        assertNotNull(trie.find(new NormalPath("a/b")));
        assertFalse(trie.find(new NormalPath("a/b")).hasValue());

        assertNotNull(trie.find(new NormalPath("a/b/c")));
        assertTrue(trie.find(new NormalPath("a/b/c")).hasValue());
        assertEquals(10, trie.find(new NormalPath("a/b/c")).value());

        assertNull(trie.find(new NormalPath("a/b/e")));

        assertTrue(trie.erase(new NormalPath("a/b/c")));
        assertFalse(trie.erase(new NormalPath("a/b/c")));
        assertNull(trie.find(new NormalPath("a")));
    }

    @Test
    void EmptyWalk() {
        FileSystemTrie<Boolean> trie = new FileSystemTrie<>();
        NormalPath path = new NormalPath("a/b/c");
        FileSystemTrie.WalkResult<Boolean> walk = trie.walk(path);

        assertSame(trie.root(), walk.node());
        assertEquals("a/b/c", walk.tail().str());
    }

    @Test
    void NonEmptyWalk() {
        FileSystemTrie<Integer> trie = new FileSystemTrie<>();
        trie.insertOrAssign(new NormalPath("a/b"), 10);

        FileSystemTrie.WalkResult<Integer> walk = trie.walk(new NormalPath("a/b/c"));
        assertSame(trie.find(new NormalPath("a/b")), walk.node());
        assertEquals("c", walk.tail().str());

        walk = trie.walk(new NormalPath("a/b"));
        assertSame(trie.find(new NormalPath("a/b")), walk.node());
        assertTrue(walk.tail().isEmpty());

        walk = trie.walk(new NormalPath());
        assertSame(trie.root(), walk.node());
        assertTrue(walk.tail().isEmpty());
    }

    @Test
    void WalkClearsTail() {
        FileSystemTrie<Integer> trie = new FileSystemTrie<>();
        trie.insertOrAssign(new NormalPath("a/b"), 10);

        NormalPath path = new NormalPath("a/b");
        assertTrue(trie.walk(path).tail().isEmpty());
        assertTrue(trie.walk(new NormalPath()).tail().isEmpty());
    }
}
