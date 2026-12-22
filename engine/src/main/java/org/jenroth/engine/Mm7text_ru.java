package org.jenroth.engine;

import static java.nio.charset.StandardCharsets.ISO_8859_1;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

import org.jenroth.library.logger.Logger;
import org.jenroth.library.serialization.CommonSerialization;
import org.jenroth.utility.string.Ascii;

/**
 * Reimplementation of {@code _sprintfex} from {@code mm7text.dll} that shipped with the Russian (Buka) localization
 * of MM7. Strings here are Windows-1251 bytes stored one per {@code char}, like all in-game text.
 *
 * <p>Expands the {@code ^}-tokens that Buka format strings pick Russian word forms with:
 * <ul>
 * <li>{@code ^I[<number>]} prints the number and remembers it for {@code ^L}.
 * <li>{@code ^L[a;b;c]} / {@code ^L<n>[a;b;c]} picks a plural form by the n-th remembered number:
 * {@code 5 д^L[ень;ня;ней]} =&gt; {@code 5 дней}.
 * <li>{@code ^P<c>[<name>]} prints a name and remembers its gender for {@code ^R}. {@code <c>} is a grammatical case
 * letter ({@code IRDVTP}), only honored for a few special names.
 * <li>{@code ^R[m;f;n]} picks an ending by the last {@code ^P} gender: {@code ^Pi[Анна] учитель^R[;ница;]} =&gt;
 * {@code Анна учительница}.
 * </ul>
 * Malformed tokens are copied through verbatim.
 */
public final class Mm7text_ru {
    private static final Charset WINDOWS_1251 = Charset.forName("windows-1251");

    /**
     * Name the DLL special-cased, the only kind whose {@code ^P} case letter is honored.
     *
     * @param cases                         Forms of the name in the I, R, D, V, T and P cases.
     */
    private record SpecialName(String name, int gender, List<String> cases) {}

    // Two deviations from the original mm7text.dll table, both clear bugs there: it returned masculine for
    // "Стены тумана", and it used the genitive "Врат в Бездну" for the accusative. Both names are inanimate
    // plurals, so the accusative matches the nominative, as the DLL's own "Стены тумана" row correctly shows
    // ("Вы хотите покинуть Врат в Бездну?" was what Buka players actually saw).
    private static final List<SpecialName> SPECIAL_NAMES = List.of(
            specialName("Мэри Джо", 1),
            specialName("Ли Энн", 1),
            specialName("Врата в Бездну", 1, "Врата в Бездну", "Врат в Бездну", "Вратам в Бездну", "Врата в Бездну",
                    "Вратами в Бездну", "Вратах в Бездну"),
            specialName("Стены тумана", 1, "Стены тумана", "Стен тумана", "Стенам тумана", "Стены тумана",
                    "Стенами тумана", "Стенах тумана"));

    private static final NavigableMap<String, Integer> CAPS_GENDERS = genderTable(Mm7textRuGenderTables.CAPS);
    private static final NavigableMap<String, Integer> LOWER_GENDERS = genderTable(Mm7textRuGenderTables.LOWER);

    private static final Set<String> reported = new HashSet<>();

    // State of one sprintfex call.
    private static final class Expansion {
        final StringBuilder result = new StringBuilder();
        final List<Integer> numbers = new ArrayList<>(); // Numbers seen in ^I tokens so far.
        int gender = -1; // Gender of the last ^P name, -1 if none yet.
    }

    private Mm7text_ru() {}

    /**
     * @param str                           Formatted string.
     * @return                              String with all valid {@code ^}-tokens expanded.
     */
    public static String sprintfex(String str) {
        Expansion expansion = new Expansion();

        int pos = 0;
        while (true) {
            int next = str.indexOf('^', pos);
            if (next < 0) {
                expansion.result.append(str, pos, str.length());
                break;
            }
            expansion.result.append(str, pos, next);
            pos = next;

            int consumed = expandToken(str, pos, expansion);
            if (consumed != 0) {
                pos += consumed;
            } else {
                if (shouldWarnAbout(str))
                    Logger.MM_WARNING("sprintfex: malformed token in \"{}\"", toUtf8(str));
                expansion.result.append('^');
                pos++;
            }
        }

        return expansion.result.toString();
    }

    private static String encode(String utf8) {
        return new String(utf8.getBytes(WINDOWS_1251), ISO_8859_1);
    }

    private static String toUtf8(String str) {
        return new String(str.getBytes(ISO_8859_1), WINDOWS_1251);
    }

    private static SpecialName specialName(String name, int gender, String... cases) {
        String encoded = encode(name);
        List<String> forms = new ArrayList<>();
        for (int i = 0; i < 6; i++)
            forms.add(cases.length == 0 ? encoded : encode(cases[i])); // No forms means indeclinable.
        return new SpecialName(encoded, gender, forms);
    }

    private static NavigableMap<String, Integer> genderTable(String entries) {
        NavigableMap<String, Integer> result = new TreeMap<>();
        for (String entry : entries.strip().split("\\s+")) {
            int colon = entry.indexOf(':');
            result.merge(encode(entry.substring(0, colon)), entry.charAt(colon + 1) - '0', Math::min);
        }
        return result;
    }

    /**
     * Some of the strings we're called on are re-formatted every frame, so each warning is logged once per distinct
     * offender.
     *
     * @param key                           Offending name or string.
     * @return                              Whether {@code key} is seen for the first time.
     */
    private static boolean shouldWarnAbout(String key) {
        return reported.add(key);
    }

    /**
     * @param name                          Name to look up.
     * @return                              Grammatical gender of {@code name}, as an index into the {@code ^R} forms:
     *                                      0 for masculine, 1 for feminine, 2 for neuter. Masculine if not
     *                                      recognized.
     */
    private static int genderOf(String name) {
        if (name.isEmpty())
            return 0;

        NavigableMap<String, Integer> table;
        char first = name.charAt(0);
        if (first >= 0xE0) { // Windows-1251 'а'-'я'.
            table = LOWER_GENDERS;
        } else if (first >= 0xC0) { // Windows-1251 'А'-'Я'.
            table = CAPS_GENDERS;
        } else {
            return 0;
        }

        // Same semantics as the original mm7text.dll: a table entry matches if it starts with the looked-up name.
        Map.Entry<String, Integer> entry = table.ceilingEntry(name);
        if (entry != null && entry.getKey().startsWith(name))
            return entry.getValue();

        if (shouldWarnAbout(name))
            Logger.MM_WARNING("sprintfex: unknown gender: {}", toUtf8(name));
        return 0;
    }

    /**
     * @param c                             Grammatical case letter from a {@code ^P} token, {@code IRDVTP} upper- or
     *                                      lowercase.
     * @return                              Index of the case into {@link SpecialName#cases}, or -1 if {@code c} is not
     *                                      a case letter.
     */
    private static int caseIndex(char c) {
        return switch (Ascii.toLower(c)) {
            case 'i' -> 0; // Nominative.
            case 'r' -> 1; // Genitive.
            case 'd' -> 2; // Dative.
            case 'v' -> 3; // Accusative.
            case 't' -> 4; // Instrumental.
            case 'p' -> 5; // Prepositional.
            default -> -1;
        };
    }

    /**
     * @param n                             Number to pick a plural form for.
     * @return                              Russian plural form index for {@code n}, as an index into the {@code ^L}
     *                                      forms: 0 for "1 день", 1 for "2 дня", 2 for "5 дней".
     */
    private static int pluralFormIndex(int n) {
        n = Math.abs(n % 100);
        if (n >= 11 && n <= 14) // The original mm7text.dll missed this and produced "11 день".
            return 2;
        n %= 10;
        if (n == 1)
            return 0;
        if (n >= 2 && n <= 4)
            return 1;
        return 2;
    }

    /**
     * Splits {@code ^L} / {@code ^R} token contents like "ень;ня;ней" into three word forms. Extra semicolons end up
     * in the third form, like in the original DLL.
     *
     * @param forms                         Token contents to split.
     * @return                              Three forms, or empty if there were fewer.
     */
    private static Optional<String[]> splitForms(String forms) {
        String[] result = forms.split(";", 3);
        return result.length == 3 ? Optional.of(result) : Optional.empty();
    }

    /**
     * Expands a single {@code ^}-token.
     *
     * @param str                           String being expanded, with a {@code ^} at {@code pos}.
     * @param pos                           Position of the token.
     * @param expansion                     State that the expansion is appended to.
     * @return                              Number of characters consumed, 0 if the token is malformed.
     */
    private static int expandToken(String str, int pos, Expansion expansion) {
        assert pos < str.length() && str.charAt(pos) == '^';
        if (pos + 3 >= str.length())
            return 0; // Need kind + brackets, so at least three chars.

        char kind = str.charAt(pos + 1);

        int open = pos + 2; // Expected position of '['.
        int numberIndex = 0; // Index into numbers for ^L.
        int nameCase = 0; // Case index for ^P.
        if (kind == 'L' && str.charAt(open) >= '1' && str.charAt(open) <= '9') {
            numberIndex = str.charAt(open) - '1';
            open++;
        } else if (kind == 'P') {
            nameCase = caseIndex(str.charAt(open));
            if (nameCase == -1)
                return 0;
            open++;
        }
        if (str.charAt(open) != '[')
            return 0;
        int close = str.indexOf(']', open);
        if (close < 0)
            return 0;
        String contents = str.substring(open + 1, close);

        switch (kind) {
            case 'I' -> {
                // Like the DLL: contents are printed verbatim either way, but only a successfully parsed number
                // occupies a registry slot.
                CommonSerialization.INT.tryDeserialize(contents).ifPresent(expansion.numbers::add);
                expansion.result.append(contents);
            }

            case 'L' -> {
                Optional<String[]> forms = splitForms(contents);
                if (forms.isEmpty())
                    return 0;
                // No matching ^I means zero, like in the DLL. Buka data has standalone strings that rely on this.
                int number = numberIndex < expansion.numbers.size() ? expansion.numbers.get(numberIndex) : 0;
                expansion.result.append(forms.get()[pluralFormIndex(number)]);
            }

            case 'R' -> {
                Optional<String[]> forms = splitForms(contents);
                if (forms.isEmpty())
                    return 0;
                // No preceding ^P means masculine, like in the DLL. Buka data relies on this: profession and class
                // names like "охотни^R[к;ца;]" are gendered by a ^P name when formatted into a sentence, and fall
                // back to masculine when displayed standalone.
                expansion.result.append(forms.get()[expansion.gender == -1 ? 0 : expansion.gender]);
            }

            case 'P' -> {
                SpecialName special = null;
                for (SpecialName candidate : SPECIAL_NAMES) {
                    if (contents.startsWith(candidate.name())) {
                        special = candidate;
                        break;
                    }
                }
                if (special != null) {
                    expansion.gender = special.gender();
                    expansion.result.append(special.cases().get(nameCase));

                    // TODO(captainurist): this is sus!
                    expansion.result.append(contents.substring(special.name().length())); // Keep the unmatched tail.
                } else {
                    // Regular names are not declined, the case letter is ignored - that's what the original DLL
                    // did, so Buka players saw "наносит удар Гоблин" instead of "Гоблину".
                    // TODO(captainurist): #2562 auto-decline regular names here. A big table of endings per
                    //                     grammatical case would probably do - names and monster nouns decline
                    //                     regularly enough.
                    expansion.gender = genderOf(contents);
                    expansion.result.append(contents);
                }
            }

            default -> {
                return 0;
            }
        }

        return close + 1 - pos;
    }
}
