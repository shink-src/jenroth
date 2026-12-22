package org.jenroth.library.cli;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * Reader of TOML and INI config files, the counterpart of {@code CLI::ConfigBase::from_config}.
 */
final class CliConfig {
    private static final char COMMENT = '#';
    private static final char DELIMITER = '=';
    private static final char SEPARATOR = ',';
    private static final String QUOTES = "\"'`";

    /**
     * @param parents                       Names of the subcommands that lead to the option.
     * @param name                          Name of the option, without dashes.
     * @param inputs                        Values of the option.
     */
    record Item(List<String> parents, String name, List<String> inputs) {}

    static List<Item> parse(List<String> lines) {
        List<Item> result = new ArrayList<>();
        List<String> section = List.of();

        for (Iterator<String> iterator = lines.iterator(); iterator.hasNext();) {
            String line = iterator.next().strip();
            if (line.length() < 3)
                continue;

            if (line.startsWith("[") && line.endsWith("]")) {
                String name = line.substring(1, line.length() - 1);
                if (name.length() > 1 && name.startsWith("[") && name.endsWith("]"))
                    name = name.substring(1, name.length() - 1); // A TOML array of tables.
                section = name.toLowerCase(Locale.ROOT).equals("default") ? List.of() : splitDots(name);
                continue;
            }

            if (line.charAt(0) == ';' || line.charAt(0) == COMMENT)
                continue;

            int delimiter = line.indexOf(DELIMITER);
            int comment = line.indexOf(COMMENT);
            if (comment >= 0 && comment < delimiter)
                delimiter = -1;

            String name;
            List<String> inputs;
            if (delimiter >= 0) {
                name = line.substring(0, delimiter).strip();
                String value = line.substring(delimiter + 1, comment < 0 ? line.length() : comment).strip();
                if (value.length() > 1 && value.startsWith("[")) {
                    StringBuilder array = new StringBuilder(value);
                    while (array.charAt(array.length() - 1) != ']' && iterator.hasNext())
                        array.append(iterator.next().strip());
                    inputs = splitUp(array.substring(1, array.length() - 1), SEPARATOR);
                } else if (value.indexOf(SEPARATOR) >= 0) {
                    inputs = splitUp(value, SEPARATOR);
                } else if (value.indexOf(' ') >= 0) {
                    inputs = splitUp(value, ' ');
                } else {
                    inputs = List.of(removeQuotes(value));
                }
            } else {
                name = line.substring(0, comment < 0 ? line.length() : comment).strip();
                inputs = List.of("true");
            }

            List<String> parents = new ArrayList<>(section);
            if (name.indexOf('.') >= 0) {
                List<String> parts = splitDots(name);
                name = parts.getLast();
                parents.addAll(parts.subList(0, parts.size() - 1));
            } else {
                name = removeQuotes(name);
            }

            Item last = result.isEmpty() ? null : result.getLast();
            if (last != null && last.name().equals(name) && last.parents().equals(parents)) {
                last.inputs().addAll(inputs);
            } else {
                result.add(new Item(parents, name, new ArrayList<>(inputs)));
            }
        }

        return result;
    }

    private static List<String> splitDots(String text) {
        return Arrays.stream(text.split("\\.")).map(part -> removeQuotes(part.strip())).toList();
    }

    private static String removeQuotes(String text) {
        boolean quoted = text.length() > 1 && QUOTES.indexOf(text.charAt(0)) >= 0
                && text.charAt(text.length() - 1) == text.charAt(0);
        return quoted ? text.substring(1, text.length() - 1) : text;
    }

    // A separator inside quotes doesn't separate.
    private static List<String> splitUp(String text, char separator) {
        List<String> result = new ArrayList<>();
        String rest = text.strip();
        while (!rest.isEmpty()) {
            int end;
            if (QUOTES.indexOf(rest.charAt(0)) >= 0) {
                char quote = rest.charAt(0);
                end = rest.indexOf(quote, 1);
                while (end > 0 && rest.charAt(end - 1) == '\\')
                    end = rest.indexOf(quote, end + 1);
                if (end < 0)
                    end = rest.length();
                result.add(rest.substring(1, end));
                end = Math.min(end + 1, rest.length());
                rest = rest.substring(end).strip();
                if (!rest.isEmpty() && rest.charAt(0) == separator)
                    rest = rest.substring(1).strip();
            } else {
                end = rest.indexOf(separator);
                if (end < 0)
                    end = rest.length();
                result.add(rest.substring(0, end).strip());
                rest = rest.substring(Math.min(end + 1, rest.length())).strip();
            }
        }
        return result;
    }

    private CliConfig() {}
}
