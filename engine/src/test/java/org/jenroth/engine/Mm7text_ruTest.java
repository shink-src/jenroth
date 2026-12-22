package org.jenroth.engine;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.Charset;

import org.junit.jupiter.api.Test;

class Mm7text_ruTest {
    // sprintfex operates on Windows-1251 bytes, and this file is UTF-8.
    private static String ru(String utf8) {
        return new String(utf8.getBytes(Charset.forName("windows-1251")), ISO_8859_1);
    }

    private static void check(String input, String expected) {
        assertEquals(ru(expected), Mm7text_ru.sprintfex(ru(input)), input);
    }

    @Test
    void passThrough() {
        check("", "");
        check("no tokens here", "no tokens here");
        check("Привет, мир!", "Привет, мир!");
    }

    @Test
    void plurals() {
        check("^I[1] д^L[ень;ня;ней]", "1 день");
        check("^I[2] д^L[ень;ня;ней]", "2 дня");
        check("^I[5] д^L[ень;ня;ней]", "5 дней");
        check("^I[21] д^L[ень;ня;ней]", "21 день");
        check("^I[100] д^L[ень;ня;ней]", "100 дней");

        // The original mm7text.dll only looked at the last digit and would produce "11 день" here.
        check("^I[11] д^L[ень;ня;ней]", "11 дней");
        check("^I[14] д^L[ень;ня;ней]", "14 дней");

        // Negative numbers are numbers too, not a "no ^I yet" marker.
        check("^I[-1] д^L[ень;ня;ней]", "-1 день");
        check("^I[-2147483648] д^L[ень;ня;ней]", "-2147483648 дней");

        // Unparsable ^I contents are printed but don't occupy a number slot, like in the original DLL.
        check("^I[?]^I[2] штук^L[а;и;]", "?2 штуки");
    }

    @Test
    void numberedPlurals() {
        // An actual string from the Buka global.txt, "Buy food for %d days for %d gold".
        check("Купить еды на ^I[3] д^L1[ень;ня;ней] за ^I[22] золот^L2[ой;ых;ых]",
                "Купить еды на 3 дня за 22 золотых");
        check("Купить еды на ^I[1] д^L1[ень;ня;ней] за ^I[5] золот^L2[ой;ых;ых]", "Купить еды на 1 день за 5 золотых");
    }

    @Test
    void gender() {
        // Capitalized names come from one table...
        check("^Pi[Анна] - учитель^R[;ница;]", "Анна - учительница");
        check("^Pi[Адам] - учитель^R[;ница;]", "Адам - учитель");

        // ...common nouns from another.
        check("^Pi[гидра] был^R[;а;о] здесь", "гидра была здесь");
        check("^Pi[голем] был^R[;а;о] здесь", "голем был здесь");
        check("^Pi[училище] закрыт^R[;а;о]", "училище закрыто");

        // Same expansion as NameAndTitle() does for a Buka LSTR_S_THE_S of "^Pi[%s] %s".
        check("^Pi[Валерия] портн^R[ой;иха;]", "Валерия портниха");

        // Unknown names default to masculine.
        check("^Pi[Xyzzy] боец^R[; WAT;]", "Xyzzy боец");
    }

    @Test
    void specialNames() {
        // String 126 of the Buka global.txt. The DLL used the genitive here - "покинуть Врат в Бездну".
        check("Вы хотите покинуть ^Pv[Врата в Бездну]?", "Вы хотите покинуть Врата в Бездну?");
        check("Вы не нашли ^Pr[Врата в Бездну]", "Вы не нашли Врат в Бездну");
        check("к ^Pd[Врата в Бездну]", "к Вратам в Бездну");
        check("о ^Pp[Стены тумана]", "о Стенах тумана");
        check("^Pi[Мэри Джо] ушл^R[;а;о]", "Мэри Джо ушла");

        // A name that merely starts with a special name isn't truncated to it.
        check("^Pi[Мэри Джонсон]", "Мэри Джонсон");
    }

    @Test
    void pluralBoundaries() {
        check("^I[0] д^L[ень;ня;ней]", "0 дней");
        check("^I[22] д^L[ень;ня;ней]", "22 дня");
        check("^I[25] д^L[ень;ня;ней]", "25 дней");
        check("^I[101] д^L[ень;ня;ней]", "101 день");
        check("^I[111] д^L[ень;ня;ней]", "111 дней");
    }

    @Test
    void numberIndexing() {
        // Explicit ^L<n> indices address the n-th recorded number.
        check("^I[1] ^I[2] ^I[5] очк^L3[о;а;ов]", "1 2 5 очков");

        // An index past the recorded numbers means zero, not the last recorded number.
        check("^I[1] д^L2[ень;ня;ней]", "1 дней");

        // An unparsable ^I doesn't occupy a slot, so later explicit indices shift.
        check("^I[x]^I[3] ^L1[a;b;c] ^L2[a;b;c]", "x3 b c");
    }

    @Test
    void genderState() {
        // One ^P gender drives all following ^R tokens...
        check("^Pi[Анна] пришл^R[;а;о] и ушл^R[;а;о]", "Анна пришла и ушла");
        // ...until the next ^P overwrites it.
        check("^Pi[Адам] и ^Pi[Анна] - последн^R[ий;яя;ее] ушл^R[;а;о]", "Адам и Анна - последняя ушла");

        // Neuter from the capitalized table, not just the common-noun one.
        check("^Pi[Солнце] взошл^R[;а;о]", "Солнце взошло");

        // Unknown Cyrillic names default to masculine, same as Latin ones.
        check("^Pi[Зорг] был^R[;а;о] здесь", "Зорг был здесь");

        // A table entry matches if it starts with the looked-up name, like in the original DLL.
        check("^Pi[Валери] - портн^R[ой;иха;]", "Валери - портниха");

        // The case letter is ignored for regular names - they're printed undeclined.
        // String 164 of the Buka global.txt.
        check("Скелет наносит удар ^Pd[Гоблин], отбирая 5 ед. здоровья",
                "Скелет наносит удар Гоблин, отбирая 5 ед. здоровья");

        // Empty forms and empty names are not an error.
        check("^R[;;]", "");
        check("^Pi[]", "");
        check("^Pi[]: ^R[он;она;оно]", ": он");
    }

    @Test
    void specialNamesDeclension() {
        // The remaining cases of a declined special name - v/r/d are covered in specialNames.
        check("^Pi[Врата в Бездну] закрыт^R[;а;о]", "Врата в Бездну закрыта");
        check("перед ^Pt[Врата в Бездну]", "перед Вратами в Бездну");
        check("о ^Pp[Врата в Бездну]", "о Вратах в Бездну");

        // The case letter is ASCII case-insensitive.
        check("^PR[Врата в Бездну]", "Врат в Бездну");

        // Indeclinable special names print the same in every case, and still carry a gender.
        check("к ^Pd[Ли Энн]", "к Ли Энн");
        check("^Pi[Ли Энн] ушл^R[;а;о]", "Ли Энн ушла");

        // A prefix match keeps the tail verbatim and still records the gender...
        check("^Pi[Мэри Джонсон] ушл^R[;а;о]", "Мэри Джонсон ушла");
        // ...and a declined prefix declines while the tail stays as is.
        check("^Pd[Врата в Бездну снов]", "Вратам в Бездну снов");
    }

    @Test
    void realData() {
        // String 302 of the Buka global.txt, all four token kinds in one string.
        check("^Pi[Анна] украл^R[;а;] ^I[41] золот^L[ой;ых;ых]!", "Анна украла 41 золотой!");

        // String 311, a token in the middle of a word.
        check("охотни^R[к;ца;]-следопыт", "охотник-следопыт");
        check("^Pi[Анна] - охотни^R[к;ца;]-следопыт", "Анна - охотница-следопыт");
    }

    @Test
    void idempotency() {
        // Expansion removes every well-formed token, so a second pass is a no-op.
        String expanded = Mm7text_ru.sprintfex(ru("^Pi[Анна] украл^R[;а;] ^I[41] золот^L[ой;ых;ых]!"));
        assertEquals(expanded, Mm7text_ru.sprintfex(expanded));

        // Malformed tokens survive verbatim and keep surviving.
        String malformed = Mm7text_ru.sprintfex(ru("^L[только;две]"));
        assertEquals(malformed, Mm7text_ru.sprintfex(malformed));
    }

    @Test
    void malformed() {
        // Malformed tokens are copied through verbatim, not a reason to crash.
        check("^", "^");
        check("100^500", "100^500");
        check("^I[unclosed", "^I[unclosed");
        check("^Z[what]", "^Z[what]");
        check("^L[только;две]", "^L[только;две]");
        check("^I[5]^L[a;b;c;d]", "5c;d"); // Extra semicolons fold into the third form.
        check("^R[к;ца]", "^R[к;ца]"); // ^R needs three forms too.
        check("^L0[a;b;c]", "^L0[a;b;c]"); // ^L indices start at 1.
        check("^Px[Анна]", "^Px[Анна]"); // 'x' is not a case letter.
        check("^P[Анна]", "^P[Анна]"); // ^P requires a case letter.

        // A '^' inside token contents is consumed with the token, not parsed as a new one.
        check("^I[5^] x", "5^ x");
    }

    @Test
    void standaloneFallbacks() {
        // ^R with no ^P name and ^L with no ^I number fall back to masculine/zero, like in the original DLL.
        // This is how Buka profession names render when displayed outside of a sentence.
        check("охотни^R[к;ца;]", "охотник");
        check("д^L[ень;ня;ней]", "дней");
        check("^L9[a;b;c]", "c");
    }
}
