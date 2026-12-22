package org.jenroth.utility.string;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of {@code split(s).by(sep)}. Empty chunks are kept, so the result is never empty. Splitting an empty string
 * produces a single empty chunk.
 */
public final class Split {
    public static List<String> by(String s, char separator) {
        return by(s, String.valueOf(separator));
    }

    public static List<String> by(String s, String separator) {
        assert !separator.isEmpty();
        List<String> result = new ArrayList<>();
        int pos = 0;
        while (true) {
            int next = s.indexOf(separator, pos);
            if (next < 0)
                break;
            result.add(s.substring(pos, next));
            pos = next + separator.length();
        }
        result.add(s.substring(pos));
        return result;
    }

    private Split() {
    }
}
