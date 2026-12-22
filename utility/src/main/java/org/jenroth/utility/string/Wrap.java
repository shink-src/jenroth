package org.jenroth.utility.string;

import java.util.ArrayList;
import java.util.List;

public final class Wrap {
    /**
     * Word-wraps the text. Line lengths are counted in characters.
     *
     * @param text                          Text to wrap.
     * @param size                          Maximal line length.
     * @return                              Lines.
     */
    public static List<String> wrapText(String text, int size) {
        List<String> result = new ArrayList<>();

        int breakablePos = 0;
        int lineLength = 0;
        int lineStart = 0;
        for (int i = 0; i <= text.length(); ++i) {
            lineLength++;

            char c = i == text.length() ? '\n' : text.charAt(i); // Simple hack to handle the end like a line break.
            if (Ascii.isSpace(c))
                breakablePos = i;

            int breakPos = -1;
            int startPos = 0;
            if (lineLength > size && breakablePos != 0) {
                /* OK to break! */
                breakPos = breakablePos;
                startPos = breakablePos + 1;
            } else if (lineLength > size && breakablePos == 0) {
                /* Nowhere to break, so break mid-word. */
                breakPos = i;
                startPos = i;
            } else if (c == '\n') {
                /* Forced break. */
                breakPos = i;
                startPos = i + 1;
            }

            if (breakPos != -1) {
                result.add(text.substring(lineStart, breakPos));
                breakablePos = 0;
                lineLength = i - startPos + 1;
                lineStart = startPos;
            }
        }

        return result;
    }

    private Wrap() {
    }
}
