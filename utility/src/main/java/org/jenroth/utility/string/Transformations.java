package org.jenroth.utility.string;

public final class Transformations {
    /**
     * Unquotes a string using CSV-style quoting rules. A double-quoted string loses the outer quotes and its doubled
     * inner quotes become single ones. Other strings are returned as is.
     *
     * @param str                           String to unquote.
     * @return                              Unquoted string.
     */
    //----- (0x00452C30)
    public static String unquote(String str) {
        if (!str.startsWith("\""))
            return str; // Not a quoted field, the `""` escaping doesn't apply.

        str = str.substring(1);
        if (str.endsWith("\""))
            str = str.substring(0, str.length() - 1);

        StringBuilder result = new StringBuilder(str.length());
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            result.append(c);
            if (c == '"' && i + 1 < str.length() && str.charAt(i + 1) == '"')
                i++; // Doubled quote, emit only one.
        }
        return result.toString();
    }

    public static String trimRemoveQuotes(String str) {
        int l = 0;
        int r = str.length();
        while (l < r && (str.charAt(l) == ' ' || str.charAt(l) == '"'))
            l++;
        while (l < r && (str.charAt(r - 1) == ' ' || str.charAt(r - 1) == '"'))
            r--;
        return str.substring(l, r);
    }

    /** Trims spaces only. */
    public static String trim(String s) {
        int l = 0;
        int r = s.length();
        while (l < r && s.charAt(l) == ' ')
            l++;
        while (l < r && s.charAt(r - 1) == ' ')
            r--;
        return s.substring(l, r);
    }

    /**
     * {@code toHexDump("0123".getBytes(), 2)} is {@code "3031 3233"}.
     *
     * @param data                          Bytes to convert.
     * @param groupSize                     Size of a single group in bytes, or 0 for no grouping.
     * @return                              Hex dump of the bytes.
     */
    public static String toHexDump(byte[] data, int groupSize) {
        StringBuilder result = new StringBuilder(data.length * 2);
        for (int i = 0; i < data.length; i++) {
            if (groupSize != 0 && i != 0 && i % groupSize == 0)
                result.append(' ');
            result.append(Character.toUpperCase(Character.forDigit((data[i] >> 4) & 0xF, 16)));
            result.append(Character.toUpperCase(Character.forDigit(data[i] & 0xF, 16)));
        }
        return result.toString();
    }

    public static String toHexDump(byte[] data) {
        return toHexDump(data, 0);
    }

    /**
     * @param text                          Text to search.
     * @param what                          Non-empty substring to replace.
     * @param replacement                   Its replacement.
     * @return                              Text with all non-overlapping occurrences replaced, left to right.
     */
    public static String replaceAll(String text, String what, String replacement) {
        assert !what.isEmpty();
        return text.replace(what, replacement);
    }

    public static String replaceAll(String text, char what, char replacement) {
        return text.replace(what, replacement);
    }

    private Transformations() {
    }
}
