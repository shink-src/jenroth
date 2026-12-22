package org.jenroth.tools.codegen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.memory.Blob;

public class CodeGenTest {
    private static List<String> lines(Consumer<PrintStream> generator) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        generator.accept(new PrintStream(bytes, true, StandardCharsets.UTF_8));
        return bytes.toString(StandardCharsets.UTF_8).lines().toList();
    }

    @Test
    public void enumNames() {
        assertEquals("ROD_OF_THE_AGES_2", CodeGenFunctions.toUpperCaseEnum("  Rod of the Ages - 2. "));
        assertEquals("ZOKARRS_TOMB", CodeGenFunctions.toUpperCaseEnum("Zokarr's Tomb"));
    }

    @Test
    public void duplicateNamesGetSuffixes() {
        CodeGenMap map = new CodeGenMap();
        map.insert(10, "B", "");
        map.insert(1, "A", "first");
        map.insert(2, "A", "");
        map.insert(3, "", "Unused.");

        assertEquals(List.of(
                "    X_A_1(1), // first",
                "    X_A_2(2),",
                "    X_3(3),   // Unused.",
                "    X_B(10),"), lines(out -> map.dump(out, "X_")));
    }

    @Test
    public void localizationStrings() {
        Blob txt = Blob.fromString("header\r\n101\t\"Elf\"\r\n\r\n200\tDay\r\n201\tday\r\n");

        assertEquals(List.of(
                "    LSTR_RACE_ELF(101),        // \"Elf\"",
                "    LSTR_DAY_CAPITALIZED(200), // \"Day\"",
                "    LSTR_DAY_LOWERCASE(201),   // \"day\""), lines(out -> CodeGen.runLstrCodeGen(out, txt)));
    }

    @Test
    public void speechPortraits() {
        List<String> lines = lines(CodeGen::runSpeechPortraitsCodeGen);

        assertTrue(lines.getFirst().startsWith("    .put(SPEECH_"), lines.getFirst());
        assertTrue(lines.getFirst().endsWith("))"), lines.getFirst());
    }

    @Test
    public void monsterNames() {
        assertEquals("UNUSED_CAT_MALE_A", CodeGen.cleanupMonsterIdEnumName("ZCAT_MALEA"));
        assertEquals("ULTRA_DRAGON", CodeGen.cleanupMonsterTypeEnumName("ZULTRA_DRAGON_A"));
    }
}
