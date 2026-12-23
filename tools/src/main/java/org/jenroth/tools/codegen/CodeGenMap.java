package org.jenroth.tools.codegen;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiFunction;

import org.jenroth.utility.IntEnum;

/**
 * Names and comments of the constants of a generated enum, with duplicate names disambiguated by numeric suffixes.
 */
public final class CodeGenMap {
    private final Map<Integer, String> nameByValue = new TreeMap<>();
    private final Map<Integer, String> commentByValue = new HashMap<>();
    private final Map<String, Integer> valueByName = new HashMap<>();
    private final Map<String, Integer> countByName = new HashMap<>();

    public void insert(IntEnum enumValue, String name, String comment) {
        insert(enumValue.value(), name, comment);
    }

    public void insert(int value, String name, String comment) {
        assert !nameByValue.containsKey(value);

        if (name.isEmpty()) {
            insert(value, Integer.toString(value), comment);
            return;
        }

        commentByValue.put(value, comment);

        if (valueByName.containsKey(name)) {
            int count = countByName.merge(name, 1, Integer::sum);
            if (count == 2)
                nameByValue.put(valueByName.get(name), name + "_1");

            nameByValue.put(value, name + "_" + count);
        } else {
            nameByValue.put(value, name);
            valueByName.put(name, value);
            countByName.put(name, 1);
        }
    }

    /**
     * Prints the constants in the syntax of a Java enum.
     *
     * @param out                           Stream to print to.
     * @param prefix                        Prefix of every constant name.
     */
    public void dump(PrintStream out, String prefix) {
        dump(out, (name, value) -> prefix + name + "(" + value + "), ");
    }

    /**
     * Prints the constants as Java {@code int} constants, for the enums that are records.
     *
     * @param out                           Stream to print to.
     * @param prefix                        Prefix of every constant name.
     */
    public void dumpConstants(PrintStream out, String prefix) {
        dump(out, (name, value) -> "public static final int " + prefix + name + " = " + value + "; ");
    }

    private void dump(PrintStream out, BiFunction<String, Integer, String> formatter) {
        List<String[]> linesAndComments = new ArrayList<>();
        nameByValue.forEach((value, name) -> {
            String comment = commentByValue.get(value);
            if (!comment.isEmpty())
                comment = "// " + comment;

            linesAndComments.add(new String[] {formatter.apply(name, value), comment});
        });

        CodeGenFunctions.dumpAligned(out, "    ", linesAndComments);
    }
}
