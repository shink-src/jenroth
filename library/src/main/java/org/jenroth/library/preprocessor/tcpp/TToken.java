package org.jenroth.library.preprocessor.tcpp;

/**
 * All information about a single token.
 */
public record TToken(E_TOKEN_TYPE mType, String mRawView, long mLineId, long mPos) {
    public TToken(E_TOKEN_TYPE type) {
        this(type, "", 0, 0);
    }

    public TToken(E_TOKEN_TYPE type, String rawView) {
        this(type, rawView, 0, 0);
    }

    public TToken(E_TOKEN_TYPE type, String rawView, long lineId) {
        this(type, rawView, lineId, 0);
    }

    public TToken withRawView(String rawView) {
        return new TToken(mType, rawView, mLineId, mPos);
    }
}
