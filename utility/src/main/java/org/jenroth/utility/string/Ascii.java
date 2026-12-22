package org.jenroth.utility.string;

import java.util.Comparator;

/**
 * ASCII-only case operations. Characters outside of ASCII are left alone and compare by code point, which orders
 * strings the same way as comparing their UTF-8 bytes.
 */
public final class Ascii {
    public static final Comparator<String> NO_CASE_LESS = Ascii::noCaseCompare;

    public static boolean isLower(int c) {
        return c >= 'a' && c <= 'z';
    }

    public static boolean isUpper(int c) {
        return c >= 'A' && c <= 'Z';
    }

    public static boolean isDigit(int c) {
        return c >= '0' && c <= '9';
    }

    public static boolean isSpace(int c) {
        return c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\f' || c == 0x0B;
    }

    public static char toLower(char c) {
        return isUpper(c) ? (char) (c - 'A' + 'a') : c;
    }

    public static char toUpper(char c) {
        return isLower(c) ? (char) (c - 'a' + 'A') : c;
    }

    public static int toLower(int c) {
        return isUpper(c) ? c - 'A' + 'a' : c;
    }

    public static String toLower(String text) {
        char[] result = text.toCharArray();
        for (int i = 0; i < result.length; i++)
            result[i] = toLower(result[i]);
        return new String(result);
    }

    public static String toUpper(String text) {
        char[] result = text.toCharArray();
        for (int i = 0; i < result.length; i++)
            result[i] = toUpper(result[i]);
        return new String(result);
    }

    public static boolean noCaseStartsWith(String s, String prefix) {
        if (s.length() < prefix.length())
            return false;
        for (int i = 0; i < prefix.length(); i++)
            if (toLower(s.charAt(i)) != toLower(prefix.charAt(i)))
                return false;
        return true;
    }

    public static boolean noCaseEquals(String a, String b) {
        return a.length() == b.length() && noCaseStartsWith(a, b);
    }

    public static int noCaseCompare(String a, String b) {
        int i = 0;
        int j = 0;
        while (i < a.length() && j < b.length()) {
            int ca = a.codePointAt(i);
            int cb = b.codePointAt(j);
            int result = toLower(ca) - toLower(cb);
            if (result != 0)
                return Integer.signum(result);
            i += Character.charCount(ca);
            j += Character.charCount(cb);
        }
        return i < a.length() ? 1 : j < b.length() ? -1 : 0;
    }

    public static boolean noCaseLess(String a, String b) {
        return noCaseCompare(a, b) < 0;
    }

    /**
     * @param s                             String to transform.
     * @param placeholder                   Replacement for every character outside of printable ASCII.
     * @return                              Transformed string.
     */
    public static String toPrintable(String s, char placeholder) {
        char[] result = s.toCharArray();
        for (int i = 0; i < result.length; i++)
            if (result[i] < 0x20 || result[i] > 0x7E)
                result[i] = placeholder;
        return new String(result);
    }

    public static String toPrintable(String s) {
        return toPrintable(s, ' ');
    }

    private Ascii() {
    }
}
