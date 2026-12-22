package org.jenroth.library.config;

import java.util.Map;
import java.util.TreeMap;

import org.jenroth.utility.OeException;

/**
 * Ini decoding, following the {@code inicpp} library with {@code ;} as the comment character. A backslash escapes a
 * comment character. Sections and fields are sorted by name, and duplicate fields overwrite.
 */
final class IniFile {
    private static final char COMMENT = ';';
    private static final char ESCAPE = '\\';
    private static final String WHITESPACE = " \t\n\r\f\13";

    private IniFile() {}

    /**
     * @param content                       Ini file contents.
     * @return                              Field values by section and field name.
     * @throws OeException                  If {@code content} can't be parsed.
     */
    static Map<String, Map<String, String>> decode(String content) {
        Map<String, Map<String, String>> result = new TreeMap<>();
        Map<String, String> currentSection = null;

        int lineNo = 0;
        for (String rawLine : content.split("\n", -1)) {
            String line = trim(eraseComments(rawLine));
            ++lineNo;

            if (line.isEmpty())
                continue;

            if (line.charAt(0) == '[') {
                int pos = line.indexOf(']');
                if (pos == -1)
                    throw new OeException("l.{}: ini parsing failed, section not closed", lineNo);
                if (pos == 1)
                    throw new OeException("l.{}: ini parsing failed, section is empty", lineNo);
                currentSection = result.computeIfAbsent(line.substring(1, pos), k -> new TreeMap<>());
            } else {
                if (currentSection == null)
                    throw new OeException("l.{}: ini parsing failed, field has no section or ini file in use by "
                            + "another application", lineNo);
                int pos = line.indexOf('=');
                if (pos == -1)
                    throw new OeException("l.{}: ini parsing failed, no '=' found", lineNo);
                currentSection.put(trim(line.substring(0, pos)), trim(line.substring(pos + 1)));
            }
        }

        return result;
    }

    private static String eraseComments(String line) {
        StringBuilder result = new StringBuilder(line);
        int start = 0;
        while (true) {
            int pos = result.indexOf(String.valueOf(COMMENT), start);
            if (pos == -1)
                break;
            if (pos != 0 && result.charAt(pos - 1) == ESCAPE) {
                result.deleteCharAt(pos - 1);
                start = pos;
            } else {
                result.setLength(pos);
                break;
            }
        }
        return result.toString();
    }

    private static String trim(String s) {
        int begin = 0;
        int end = s.length();
        while (begin < end && WHITESPACE.indexOf(s.charAt(begin)) != -1)
            begin++;
        while (end > begin && WHITESPACE.indexOf(s.charAt(end - 1)) != -1)
            end--;
        return s.substring(begin, end);
    }
}
