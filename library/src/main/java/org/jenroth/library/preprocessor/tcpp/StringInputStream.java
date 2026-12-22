package org.jenroth.library.preprocessor.tcpp;

/**
 * The simplest implementation of the input stream, which is a simple string.
 *
 * <p>Translated from tcpp.
 */
public class StringInputStream implements IInputStream {
    private final String mSourceStr;
    private int mPos = 0;

    public StringInputStream(String source) {
        mSourceStr = source;
    }

    @Override
    public String ReadLine() {
        int pos = mSourceStr.indexOf('\n', mPos);
        int end = pos == -1 ? mSourceStr.length() : pos + 1;

        String currLine = mSourceStr.substring(mPos, end);
        mPos = end;

        return currLine;
    }

    @Override
    public boolean HasNextLine() {
        return mPos < mSourceStr.length();
    }
}
