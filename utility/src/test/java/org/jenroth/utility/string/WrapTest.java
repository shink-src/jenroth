package org.jenroth.utility.string;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class WrapTest {
    private static void check(String text, int width, String... expected) {
        assertEquals(List.of(expected), Wrap.wrapText(text, width));
    }

    @Test
    void BasicSentence() {
        check("This is a simple test", 10, "This is a", "simple", "test");
    }

    @Test
    void EmptyString() {
        check("", 10, "");
    }

    @Test
    void SingleShortWord() {
        check("Hello", 10, "Hello");
    }

    @Test
    void SingleLongWord() {
        check("Supercalifragilisticexpialidocious", 10, "Supercalif", "ragilistic", "expialidoc", "ious");
    }

    @Test
    void WordsLongerThanWidth() {
        check("Hello Supercalifragilisticexpialidocious World", 10,
                "Hello", "Supercalif", "ragilistic", "expialidoc", "ious World");
    }

    @Test
    void ExactFitWidth() {
        check("1234567890 12345", 10, "1234567890", "12345");
    }

    @Test
    void LeadingTrailingSpaces() {
        check("   Hello world  ", 10, "   Hello", "world  ");
    }

    @Test
    void WidthGreaterThanTextLength() {
        check("Hello world", 20, "Hello world");
    }

    @Test
    void WidthEqualToTextLength() {
        check("Hello world", 11, "Hello world");
    }

    @Test
    void WidthOne() {
        check("AB CD EFGH", 1, "A", "B", "C", "D", "E", "F", "G", "H");
    }

    @Test
    void AllSpaces() {
        check("     ", 10, "     ");
    }

    @Test
    void ForcedLineBreak() {
        check("Hello\nWorld", 10, "Hello", "World");
    }

    @Test
    void ForcedLineBreakWrap() {
        check("This is a\ntest with forced\nline breaks.", 15, "This is a", "test with", "forced", "line breaks.");
    }

    @Test
    void ForcedLineBreakRepeated() {
        check("Hello\n\nWorld", 10, "Hello", "", "World");
    }

    @Test
    void NewlineWithLongWordExceedingWidth() {
        check("Hello\nSupercalifragilisticexpialidocious\nWorld", 10,
                "Hello", "Supercalif", "ragilistic", "expialidoc", "ious", "World");
    }

    @Test
    void NewlineAtEndOfText() {
        check("This is a test\n", 15, "This is a test", "");
    }

    @Test
    void NewlineAtStartOfText() {
        check("\nThis is a test", 10, "", "This is a", "test");
    }

    @Test
    void MultipleNewlinesOnly() {
        check("\n\n\n", 10, "", "", "", "");
    }
}
