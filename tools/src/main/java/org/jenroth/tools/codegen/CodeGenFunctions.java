package org.jenroth.tools.codegen;

import java.io.PrintStream;
import java.util.List;

import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.string.Transformations;

public final class CodeGenFunctions {
    private CodeGenFunctions() {
    }

    public static String toUpperCaseEnum(String string) {
        StringBuilder result = new StringBuilder();
        for (char c : Transformations.trim(string).toCharArray()) {
            if (Ascii.isDigit(c) || Ascii.isLower(c) || Ascii.isUpper(c)) {
                result.append(Ascii.toUpper(c));
            } else if (Ascii.isSpace(c) || c == '/' || c == '-' || c == '_' || c == '.' || c == '=') {
                if (!result.isEmpty() && result.charAt(result.length() - 1) != '_')
                    result.append('_');
            }
        }
        if (!result.isEmpty() && result.charAt(result.length() - 1) == '_')
            result.setLength(result.length() - 1);
        return result.toString();
    }

    /**
     * Prints a table with its columns padded to the same width.
     *
     * @param out                           Stream to print to.
     * @param prefix                        Prefix of every line.
     * @param table                         Lines of the table, all with the same number of columns.
     */
    public static void dumpAligned(PrintStream out, String prefix, List<String[]> table) {
        if (table.isEmpty())
            return;

        int[] maxLengths = new int[table.getFirst().length];
        for (String[] line : table)
            for (int i = 0; i < line.length; i++)
                maxLengths[i] = Math.max(maxLengths[i], line[i].length());

        for (String[] line : table) {
            StringBuilder output = new StringBuilder(prefix);
            for (int i = 0; i < line.length; i++)
                output.append(line[i]).append(" ".repeat(maxLengths[i] - line[i].length()));
            while (!output.isEmpty() && output.charAt(output.length() - 1) == ' ') // We don't trim front.
                output.setLength(output.length() - 1);
            out.println(output);
        }
    }
}
