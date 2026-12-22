package org.jenroth.library.preprocessor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;

class PreprocessorTest {
    private static void assertContains(String str, String substr) {
        assertTrue(str.contains(substr), str);
    }

    private static void assertMisses(String str, String substr) {
        assertFalse(str.contains(substr), str);
    }

    private static Blob glsl(String source) {
        return Blob.fromString(source).withDisplayPath("test.glsl");
    }

    @Test
    void NoIncludes() {
        MemoryFileSystem fs = new MemoryFileSystem("memfs");

        Blob result = Preprocessor.preprocess(glsl("int x = 1;"), fs);

        assertContains(result.str(), "int x = 1");
    }

    @Test
    void SimpleInclude() {
        MemoryFileSystem fs = new MemoryFileSystem("memfs");
        fs.write("common.glsl", Blob.fromString("float PI = 3.14;"));

        Blob result = Preprocessor.preprocess(glsl("#include \"common.glsl\"\nint x = 1;"), fs);

        assertContains(result.str(), "float PI = 3.14");
        assertContains(result.str(), "int x = 1");
    }

    @Test
    void DefineAndIfdef() {
        MemoryFileSystem fs = new MemoryFileSystem("memfs");

        Blob result = Preprocessor.preprocess(glsl("#define FOO\n#ifdef FOO\nint x = 1;\n#endif"), fs);

        assertContains(result.str(), "int x = 1");
    }

    @Test
    void IfdefNotDefined() {
        MemoryFileSystem fs = new MemoryFileSystem("memfs");

        Blob result = Preprocessor.preprocess(glsl("#ifdef FOO\nint x = 1;\n#endif\nint y = 2;"), fs);

        assertMisses(result.str(), "int x = 1");
        assertContains(result.str(), "int y = 2");
    }

    @Test
    void IncludeNotFound() {
        // The error named the including file where the missing one should be, and didn't name the missing one at all.
        MemoryFileSystem fs = new MemoryFileSystem("memfs");
        Blob source = glsl("#include \"missing.glsl\"");

        OeException e = assertThrows(OeException.class, () -> Preprocessor.preprocess(source, fs));

        assertEquals("test.glsl: include file 'missing.glsl' not found", e.getMessage());
    }

    @Test
    void DirectiveError() {
        // The error put the file name where the line number should be, and dropped what the error was.
        MemoryFileSystem fs = new MemoryFileSystem("memfs");
        Blob source = glsl("int x = 1;\n#endif\n");

        OeException e = assertThrows(OeException.class, () -> Preprocessor.preprocess(source, fs));

        assertEquals("test.glsl:2: Unbalanced endif", e.getMessage());
    }

    @Test
    void NestedInclude() {
        MemoryFileSystem fs = new MemoryFileSystem("memfs");
        fs.write("a.glsl", Blob.fromString("#include \"b.glsl\"\nint a = 1;"));
        fs.write("b.glsl", Blob.fromString("int b = 2;"));

        Blob result = Preprocessor.preprocess(glsl("#include \"a.glsl\""), fs);

        assertContains(result.str(), "int a = 1");
        assertContains(result.str(), "int b = 2");
    }

    @Test
    void Preamble() {
        MemoryFileSystem fs = new MemoryFileSystem("memfs");
        Blob source = glsl("#ifdef GL_ES\nint x = 1;\n#endif");

        // Without preamble, GL_ES is not defined.
        Blob resultWithout = Preprocessor.preprocess(source, fs);
        assertMisses(resultWithout.str(), "int x = 1");

        // With preamble defining GL_ES.
        Blob resultWith = Preprocessor.preprocess(source, fs, "#define GL_ES\n");
        assertContains(resultWith.str(), "int x = 1");
    }

    @Test
    void EndlessExpansion() {
        // Object-like macros that expand into each other never finish expanding.
        MemoryFileSystem fs = new MemoryFileSystem("memfs");

        for (String source : List.of("#define SELF SELF + 1\nint x = SELF;", "#define A B\n#define B A\nint x = A;",
                "#define A A\n#if A\n#endif\n"))
            assertThrows(OeException.class, () -> Preprocessor.preprocess(glsl(source), fs));
    }

    @Test
    void GlslDirectivesPassThrough() {
        // GLSL-specific directives like #version and #extension should pass through unchanged
        // when registered as passthrough directives.
        MemoryFileSystem fs = new MemoryFileSystem("memfs");
        Blob source = glsl("#version 410 core\n#extension GL_ARB_foo : enable\nvoid main() {}");

        Blob result = Preprocessor.preprocess(source, fs, "", List.of("version", "extension"));

        assertContains(result.str(), "#version 410 core");
        assertContains(result.str(), "#extension GL_ARB_foo : enable");
        assertContains(result.str(), "void main()");
    }
}
