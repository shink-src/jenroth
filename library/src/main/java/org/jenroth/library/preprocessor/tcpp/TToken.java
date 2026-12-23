package org.jenroth.library.preprocessor.tcpp;

/**
 * All information about a single token.
 */
public record TToken(TokenType mType, String mRawView, long mLineId, long mPos) {
    public TToken(TokenType type) {
        this(type, "", 0, 0);
    }

    public TToken(TokenType type, String rawView) {
        this(type, rawView, 0, 0);
    }

    public TToken(TokenType type, String rawView, long lineId) {
        this(type, rawView, lineId, 0);
    }

    public TToken withRawView(String rawView) {
        return new TToken(mType, rawView, mLineId, mPos);
    }
}
