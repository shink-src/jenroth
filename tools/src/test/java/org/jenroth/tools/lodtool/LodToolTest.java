package org.jenroth.tools.lodtool;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.jenroth.library.lod.LodInfo;
import org.jenroth.library.lod.LodWriter;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.system.OePath;

public class LodToolTest {
    @TempDir
    Path tmp;

    private String lod() {
        Path path = tmp.resolve("test.lod");
        LodInfo info = new LodInfo();
        info.version = org.jenroth.library.lod.LodVersion.LOD_VERSION_MM6;
        info.rootName = "root";
        try (LodWriter writer = new LodWriter(OePath.of(path.toString()), info)) {
            writer.write("b.txt", Blob.fromString("second"));
            writer.write("a.txt", Blob.fromString("first"));
        }
        return path.toString();
    }

    private static String run(int expectedCode, String... args) {
        PrintStream oldOut = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        System.setOut(new PrintStream(bytes, true, StandardCharsets.UTF_8));
        try {
            assertEquals(expectedCode, LodTool.run(args));
        } finally {
            System.setOut(oldOut);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    @Test
    public void listAndCat() {
        String lod = lod();

        assertEquals(List.of("a.txt", "b.txt"), run(0, "ls", lod).lines().toList());
        assertEquals("first", run(0, "cat", lod + "/a.txt"));
        run(1, "cat", lod + "/c.txt");
    }

    @Test
    public void extract() throws IOException {
        Path output = tmp.resolve("out");

        run(0, "extract", lod(), output.toString());

        assertEquals("first", Files.readString(output.resolve("a.txt")));
        assertEquals("second", Files.readString(output.resolve("b.txt")));
    }

    @Test
    public void convertRejectsNonPngOutput() {
        String output = tmp.resolve("a.bmp").toString();

        run(1, "convert", lod() + "/a.txt", output);

        assertEquals(false, Files.exists(Path.of(output)));
    }
}
