package org.jenroth.library.preprocessor.tcpp;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Splits the input into tokens.
 *
 * <p>Translated from tcpp. Chars of the input are bytes, classified like in the C locale.
 */
public final class Lexer {
    private static final char EOF_CHAR = '\u00FF'; // static_cast<char>(EOF).
    private static final TToken mEOFToken = new TToken(TokenType.END);

    private record Directive(String name, TokenType type) {}

    private static final List<Directive> mDirectivesTable = List.of(
            new Directive("define", TokenType.DEFINE),
            new Directive("ifdef", TokenType.IFDEF),
            new Directive("ifndef", TokenType.IFNDEF),
            new Directive("if", TokenType.IF),
            new Directive("else", TokenType.ELSE),
            new Directive("elif", TokenType.ELIF),
            new Directive("undef", TokenType.UNDEF),
            new Directive("endif", TokenType.ENDIF),
            new Directive("include", TokenType.INCLUDE),
            new Directive("defined", TokenType.DEFINED));

    private static final Set<String> keywordsMap = Set.of(
            "auto", "double", "int", "struct",
            "break", "else", "long", "switch",
            "case", "enum", "register", "typedef",
            "char", "extern", "return", "union",
            "const", "float", "short", "unsigned",
            "continue", "for", "signed", "void",
            "default", "goto", "sizeof", "volatile",
            "do", "if", "static", "while");

    private static final String separators = ",()[]<>\"+-*/&|!=;{}";

    private final Deque<TToken> mTokensQueue = new ArrayDeque<>();
    private final StringBuilder mCurrLine = new StringBuilder();
    private long mCurrLineIndex = 0;
    private long mCurrPos = 0;
    private final Deque<IInputStream> mStreamsContext = new ArrayDeque<>();
    private final Set<String> mCustomDirectivesMap = new LinkedHashSet<>();

    public Lexer(IInputStream inputStream) {
        pushStream(inputStream);
    }

    public boolean addCustomDirective(String directive) {
        return mCustomDirectivesMap.add(directive);
    }

    public TToken getNextToken() {
        return getNextTokenInternal(false);
    }

    public TToken peekNextToken() {
        return peekNextToken(1);
    }

    /**
     * The method allows to peek token without changing current pointer.
     *
     * @param offset                        Distance of overlooking, passing 0 is equivalent to invoking
     *                                      {@code GetNextToken()}.
     * @return                              The token.
     */
    public TToken peekNextToken(int offset) {
        if (!mTokensQueue.isEmpty() && offset < mTokensQueue.size()) {
            Iterator<TToken> it = mTokensQueue.iterator();
            for (int i = 0; i < offset; i++)
                it.next();
            return it.next();
        }

        int count = offset - mTokensQueue.size();
        for (int i = 0; i < count; i++)
            mTokensQueue.addLast(getNextTokenInternal(true));

        if (mTokensQueue.isEmpty())
            return getNextToken();

        return mTokensQueue.peekLast();
    }

    public boolean hasNextToken() {
        IInputStream currInputStream = getActiveStream();
        return (currInputStream != null && currInputStream.hasNextLine()) || !mCurrLine.isEmpty()
                || !mTokensQueue.isEmpty();
    }

    public void appendFront(List<TToken> tokens) {
        for (int i = tokens.size() - 1; i >= 0; i--)
            mTokensQueue.addFirst(tokens.get(i));
    }

    public void pushStream(IInputStream stream) {
        assert stream != null;

        if (stream == null)
            return;

        mStreamsContext.push(stream);
    }

    public void popStream() {
        if (mStreamsContext.isEmpty())
            return;

        mStreamsContext.pop();
    }

    public long getCurrLineIndex() {
        return mCurrLineIndex;
    }

    public long getCurrPos() {
        return mCurrPos;
    }

    private static boolean isspace(char ch) {
        return ch == ' ' || (ch >= '\t' && ch <= '\r');
    }

    private static boolean isdigit(char ch) {
        return ch >= '0' && ch <= '9';
    }

    private static boolean isalpha(char ch) {
        return (ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z');
    }

    private static boolean isalnum(char ch) {
        return isalpha(ch) || isdigit(ch);
    }

    private static boolean startsWith(StringBuilder str, String prefix) {
        return str.length() >= prefix.length() && str.substring(0, prefix.length()).equals(prefix);
    }

    private char eatNextChar(StringBuilder str, int count) {
        str.delete(0, Math.min(count, str.length()));
        mCurrPos += count;
        return str.isEmpty() ? EOF_CHAR : str.charAt(0);
    }

    private char eatNextChar(StringBuilder str) {
        return eatNextChar(str, 1);
    }

    private static char peekNextChar(CharSequence str, int step) {
        return step < str.length() ? str.charAt(step) : EOF_CHAR;
    }

    private static String extractSingleLineComment(StringBuilder currInput) {
        int end = currInput.indexOf("\n");
        return end == -1 ? currInput.toString() : currInput.substring(0, end);
    }

    private String extractMultiLineComments(StringBuilder currInput) {
        StringBuilder commentStr = new StringBuilder();

        int pos = currInput.indexOf("/*");
        if (pos != -1) {
            StringBuilder restStr = new StringBuilder(currInput.substring(pos));
            enterCommentBlock(restStr, commentStr);

            currInput.setLength(0);
            currInput.append(commentStr).append(restStr);
        }

        return commentStr.toString();
    }

    private void enterCommentBlock(StringBuilder input, StringBuilder commentStr) {
        moveFront(input, commentStr, 2); // Remove /*.

        while (!startsWith(input, "*/") && !input.isEmpty()) {
            moveFront(input, commentStr, 1);

            if (startsWith(input, "//"))
                moveFront(input, commentStr, 2);

            if (startsWith(input, "/*"))
                enterCommentBlock(input, commentStr);

            if (input.isEmpty())
                input.append(requestSourceLine());
        }

        moveFront(input, commentStr, 2); // Remove */.
    }

    private static void moveFront(StringBuilder from, StringBuilder to, int count) {
        int size = Math.min(count, from.length());
        to.append(from, 0, size);
        from.delete(0, size);
    }

    private TToken getNextTokenInternal(boolean ignoreQueue) {
        if (!ignoreQueue && !mTokensQueue.isEmpty())
            return mTokensQueue.pollFirst();

        if (mCurrLine.isEmpty()) {
            // If it's still empty then we've reached the end of the source.
            mCurrLine.append(requestSourceLine());
            if (mCurrLine.isEmpty())
                return mEOFToken;
        }

        return scanTokens(mCurrLine);
    }

    private TToken scanTokens(StringBuilder inputLine) {
        StringBuilder currStr = new StringBuilder();

        while (!inputLine.isEmpty()) {
            char ch = inputLine.charAt(0);

            if (ch == '.' && peekNextChar(inputLine, 1) == '.' && peekNextChar(inputLine, 2) == '.') {
                if (!currStr.isEmpty())
                    return blob(currStr);

                eatNextChar(inputLine, 3);
                return token(TokenType.ELLIPSIS, "...");
            }

            if (ch == '/') {
                String commentStr = "";

                if (peekNextChar(inputLine, 1) == '/') { // Found a single line C++ style comment.
                    commentStr = extractSingleLineComment(inputLine);
                } else if (peekNextChar(inputLine, 1) == '*') { // Multi-line commentary.
                    commentStr = extractMultiLineComments(inputLine);
                }

                if (!commentStr.isEmpty()) {
                    eatNextChar(inputLine, commentStr.length());
                    return token(TokenType.COMMENTARY, commentStr);
                }
            }

            if (ch == '\n' || ch == '\r') {
                if (!currStr.isEmpty())
                    return new TToken(TokenType.BLOB, currStr.toString(), mCurrLineIndex);

                String separatorStr = String.valueOf(ch);

                char nextCh = peekNextChar(inputLine, 1);
                if (ch == '\r' && nextCh == '\n')
                    separatorStr += nextCh;

                eatNextChar(inputLine, separatorStr.length());
                return token(TokenType.NEWLINE, separatorStr);
            }

            if (isspace(ch)) {
                if (!currStr.isEmpty())
                    return blob(currStr);

                String separatorStr = String.valueOf(inputLine.charAt(0));

                eatNextChar(inputLine);
                return token(TokenType.SPACE, separatorStr);
            }

            if (ch == '#') { // It could be # operator or a directive.
                if (!currStr.isEmpty())
                    return blob(currStr);

                // Skip whitespaces if there're exist.
                do {
                    eatNextChar(inputLine);
                } while (isspace(peekNextChar(inputLine, 0)));

                for (Directive currDirective : mDirectivesTable) {
                    if (startsWith(inputLine, currDirective.name())) {
                        inputLine.delete(0, currDirective.name().length());
                        mCurrPos += currDirective.name().length();

                        return token(currDirective.type(), "");
                    }
                }

                // Custom directives.
                for (String currDirectiveStr : mCustomDirectivesMap) {
                    if (startsWith(inputLine, currDirectiveStr)) {
                        inputLine.delete(0, currDirectiveStr.length());
                        mCurrPos += currDirectiveStr.length();

                        return token(TokenType.CUSTOM_DIRECTIVE, currDirectiveStr);
                    }
                }

                // If we've reached this line it's # operator not directive.
                if (!inputLine.isEmpty()) {
                    char nextCh = inputLine.charAt(0);
                    if (nextCh == '#') { // Concatenation operator.
                        inputLine.delete(0, 1);
                        ++mCurrPos;
                        return token(TokenType.CONCAT_OP, "");
                    }

                    if (nextCh != ' ') // Stringification operator.
                        return token(TokenType.STRINGIZE_OP, "");

                    return token(TokenType.BLOB, "#");
                }
            }

            if (isdigit(ch)) {
                if (!currStr.isEmpty())
                    return blob(currStr);

                StringBuilder number = new StringBuilder();

                if (ch == '0' && !inputLine.isEmpty()) {
                    eatNextChar(inputLine);

                    number.append(ch);

                    char nextCh = inputLine.isEmpty() ? '\0' : inputLine.charAt(0);
                    if (nextCh == 'x' || isdigit(nextCh)) {
                        inputLine.delete(0, 1);
                        ++mCurrPos;

                        number.append(nextCh);
                    } else {
                        return token(TokenType.NUMBER, number.toString());
                    }
                }

                int charsToRemove = 0;

                for (int i = 0; i < inputLine.length() && isdigit(ch = inputLine.charAt(i)); i++) {
                    number.append(ch);
                    ++charsToRemove;
                }

                inputLine.delete(0, charsToRemove);
                mCurrPos += charsToRemove;

                return token(TokenType.NUMBER, number.toString());
            }

            if (ch == '_' || isalpha(ch)) { // Parse identifier.
                if (!currStr.isEmpty())
                    return new TToken(TokenType.BLOB, currStr.toString(), mCurrLineIndex);

                StringBuilder identifier = new StringBuilder();

                do {
                    identifier.append(ch);
                    eatNextChar(inputLine);
                } while (!inputLine.isEmpty() && (isalnum(ch = inputLine.charAt(0)) || ch == '_'));

                String name = identifier.toString();
                return token(keywordsMap.contains(name) ? TokenType.KEYWORD : TokenType.IDENTIFIER, name);
            }

            eatNextChar(inputLine);

            if (separators.indexOf(ch) != -1) {
                if (!currStr.isEmpty()) {
                    TToken separatingToken = scanSeparatorTokens(ch, inputLine);
                    if (separatingToken.mType() != mEOFToken.mType())
                        mTokensQueue.addFirst(separatingToken);

                    return blob(currStr); // Flush current blob.
                }

                TToken separatingToken = scanSeparatorTokens(ch, inputLine);
                if (separatingToken.mType() != mEOFToken.mType())
                    return separatingToken;
            }

            currStr.append(ch);
        }

        if (!currStr.isEmpty())
            return blob(currStr);

        popStream();

        // Try to continue preprocessing if there is at least one input stream.
        if (!mStreamsContext.isEmpty())
            return getNextToken();

        return mEOFToken;
    }

    private TToken token(TokenType type, String rawView) {
        return new TToken(type, rawView, mCurrLineIndex, mCurrPos);
    }

    private TToken blob(StringBuilder currStr) {
        return token(TokenType.BLOB, currStr.toString());
    }

    private static boolean isEscapeSequenceAtPos(CharSequence str, int pos) {
        if (pos + 1 >= str.length() || str.charAt(pos) != '\\')
            return false;

        return "'\\n\"abfrtv".indexOf(str.charAt(pos + 1)) != -1;
    }

    private String requestSourceLine() {
        IInputStream currInputStream = getActiveStream();

        if (currInputStream == null || !currInputStream.hasNextLine())
            return "";

        StringBuilder sourceLine = new StringBuilder(currInputStream.readLine());
        ++mCurrLineIndex;

        // Join lines that were split with backslash sign.
        int pos;
        while ((pos = sourceLine.indexOf("\\")) != -1
                && (isspace(peekNextChar(sourceLine, pos + 1)) || peekNextChar(sourceLine, pos + 1) == EOF_CHAR)
                && !isEscapeSequenceAtPos(sourceLine, pos)) {
            if (currInputStream.hasNextLine()) {
                sourceLine.setLength(pos > 0 ? pos - 1 : 0);
                sourceLine.append(currInputStream.readLine());
                ++mCurrLineIndex;

                continue;
            }

            sourceLine.setLength(pos);
        }

        return sourceLine.toString();
    }

    private TToken scanSeparatorTokens(char ch, StringBuilder inputLine) {
        return switch (ch) {
            case ',' -> token(TokenType.COMMA, ",");
            case '(' -> token(TokenType.OPEN_BRACKET, "(");
            case ')' -> token(TokenType.CLOSE_BRACKET, ")");
            case '[' -> token(TokenType.OPEN_SQUARE_BRACKET, "[");
            case ']' -> token(TokenType.CLOSE_SQUARE_BRACKET, "]");
            case '{' -> token(TokenType.OPEN_BRACE, "{");
            case '}' -> token(TokenType.CLOSE_BRACE, "}");
            case '<' -> {
                if (eat(inputLine, '<'))
                    yield token(TokenType.LSHIFT, "<<");
                if (eat(inputLine, '='))
                    yield token(TokenType.LE, "<=");
                yield token(TokenType.LESS, "<");
            }
            case '>' -> {
                if (eat(inputLine, '>'))
                    yield token(TokenType.RSHIFT, ">>");
                if (eat(inputLine, '='))
                    yield token(TokenType.GE, ">=");
                yield token(TokenType.GREATER, ">");
            }
            case '"' -> token(TokenType.QUOTES, "\"");
            case '+' -> token(TokenType.PLUS, "+");
            case '-' -> token(TokenType.MINUS, "-");
            case '*' -> token(TokenType.STAR, "*");
            case '/' -> token(TokenType.SLASH, "/");
            case '&' -> eat(inputLine, '&') ? token(TokenType.AND, "&&") : token(TokenType.AMPERSAND, "&");
            case '|' -> eat(inputLine, '|') ? token(TokenType.OR, "||") : token(TokenType.VLINE, "|");
            case '!' -> eat(inputLine, '=') ? token(TokenType.NE, "!=") : token(TokenType.NOT, "!");
            case '=' -> eat(inputLine, '=') ? token(TokenType.EQ, "==") : token(TokenType.BLOB, "=");
            case ';' -> token(TokenType.SEMICOLON, ";");
            default -> mEOFToken;
        };
    }

    // Consumes the next char if it's the expected one.
    private boolean eat(StringBuilder inputLine, char expected) {
        if (inputLine.isEmpty() || inputLine.charAt(0) != expected)
            return false;

        inputLine.delete(0, 1);
        ++mCurrPos;
        return true;
    }

    private IInputStream getActiveStream() {
        return mStreamsContext.peek();
    }
}
