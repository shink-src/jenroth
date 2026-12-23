package org.jenroth.utility.string;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class WrapTest {
    private static void check(String text, int width, String... expected) {
        assertEquals(List.of(expected), Wrap.wrapText(text, width));
    }

    @Test
    void basicSentence() {
        check("This is a simple test", 10, "This is a", "simple", "test");
    }

    @Test
    void emptyString() {
        check("", 10, "");
    }

    @Test
    void singleShortWord() {
        check("Hello", 10, "Hello");
    }

    @Test
    void singleLongWord() {
        check("Supercalifragilisticexpialidocious", 10, "Supercalif", "ragilistic", "expialidoc", "ious");
    }

    @Test
    void wordsLongerThanWidth() {
        check("Hello Supercalifragilisticexpialidocious World", 10,
                "Hello", "Supercalif", "ragilistic", "expialidoc", "ious World");
    }

    @Test
    void exactFitWidth() {
        check("1234567890 12345", 10, "1234567890", "12345");
    }

    @Test
    void leadingTrailingSpaces() {
        check("   Hello world  ", 10, "   Hello", "world  ");
    }

    @Test
    void widthGreaterThanTextLength() {
        check("Hello world", 20, "Hello world");
    }

    @Test
    void widthEqualToTextLength() {
        check("Hello world", 11, "Hello world");
    }

    @Test
    void widthOne() {
        check("AB CD EFGH", 1, "A", "B", "C", "D", "E", "F", "G", "H");
    }

    @Test
    void allSpaces() {
        check("     ", 10, "     ");
    }

    @Test
    void forcedLineBreak() {
        check("Hello\nWorld", 10, "Hello", "World");
    }

    @Test
    void forcedLineBreakWrap() {
        check("This is a\ntest with forced\nline breaks.", 15, "This is a", "test with", "forced", "line breaks.");
    }

    @Test
    void forcedLineBreakRepeated() {
        check("Hello\n\nWorld", 10, "Hello", "", "World");
    }

    @Test
    void newlineWithLongWordExceedingWidth() {
        check("Hello\nSupercalifragilisticexpialidocious\nWorld", 10,
                "Hello", "Supercalif", "ragilistic", "expialidoc", "ious", "World");
    }

    @Test
    void newlineAtEndOfText() {
        check("This is a test\n", 15, "This is a test", "");
    }

    @Test
    void newlineAtStartOfText() {
        check("\nThis is a test", 10, "", "This is a", "test");
    }

    @Test
    void multipleNewlinesOnly() {
        check("\n\n\n", 10, "", "", "", "");
    }
}
