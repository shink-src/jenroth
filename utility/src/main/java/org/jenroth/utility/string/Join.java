package org.jenroth.utility.string;

public final class Join {
    public static String join(Object... joinables) {
        StringBuilder result = new StringBuilder();
        for (Object joinable : joinables)
            result.append(joinable);
        return result.toString();
    }

    public static String join(Iterable<? extends CharSequence> strings, char sep) {
        StringBuilder result = new StringBuilder();
        boolean first = true;
        for (CharSequence string : strings) {
            if (!first)
                result.append(sep);
            result.append(string);
            first = false;
        }
        return result.toString();
    }

    private Join() {
    }
}
