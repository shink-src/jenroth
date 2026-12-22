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
    private static final TToken mEOFToken = new TToken(E_TOKEN_TYPE.END);

    private record Directive(String name, E_TOKEN_TYPE type) {}

    private static final List<Directive> mDirectivesTable = List.of(
            new Directive("define", E_TOKEN_TYPE.DEFINE),
            new Directive("ifdef", E_TOKEN_TYPE.IFDEF),
            new Directive("ifndef", E_TOKEN_TYPE.IFNDEF),
            new Directive("if", E_TOKEN_TYPE.IF),
            new Directive("else", E_TOKEN_TYPE.ELSE),
            new Directive("elif", E_TOKEN_TYPE.ELIF),
            new Directive("undef", E_TOKEN_TYPE.UNDEF),
            new Directive("endif", E_TOKEN_TYPE.ENDIF),
            new Directive("include", E_TOKEN_TYPE.INCLUDE),
            new Directive("defined", E_TOKEN_TYPE.DEFINED));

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
        PushStream(inputStream);
    }

    public boolean AddCustomDirective(String directive) {
        return mCustomDirectivesMap.add(directive);
    }

    public TToken GetNextToken() {
        return _getNextTokenInternal(false);
    }

    public TToken PeekNextToken() {
        return PeekNextToken(1);
    }

    /**
     * The method allows to peek token without changing current pointer.
     *
     * @param offset                        Distance of overlooking, passing 0 is equivalent to invoking
     *                                      {@code GetNextToken()}.
     * @return                              The token.
     */
    public TToken PeekNextToken(int offset) {
        if (!mTokensQueue.isEmpty() && offset < mTokensQueue.size()) {
            Iterator<TToken> it = mTokensQueue.iterator();
            for (int i = 0; i < offset; i++)
                it.next();
            return it.next();
        }

        int count = offset - mTokensQueue.size();
        for (int i = 0; i < count; i++)
            mTokensQueue.addLast(_getNextTokenInternal(true));

        if (mTokensQueue.isEmpty())
            return GetNextToken();

        return mTokensQueue.peekLast();
    }

    public boolean HasNextToken() {
        IInputStream currInputStream = _getActiveStream();
        return (currInputStream != null && currInputStream.HasNextLine()) || !mCurrLine.isEmpty()
                || !mTokensQueue.isEmpty();
    }

    public void AppendFront(List<TToken> tokens) {
        for (int i = tokens.size() - 1; i >= 0; i--)
            mTokensQueue.addFirst(tokens.get(i));
    }

    public void PushStream(IInputStream stream) {
        assert stream != null;

        if (stream == null)
            return;

        mStreamsContext.push(stream);
    }

    public void PopStream() {
        if (mStreamsContext.isEmpty())
            return;

        mStreamsContext.pop();
    }

    public long GetCurrLineIndex() {
        return mCurrLineIndex;
    }

    public long GetCurrPos() {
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

    private char EatNextChar(StringBuilder str, int count) {
        str.delete(0, Math.min(count, str.length()));
        mCurrPos += count;
        return str.isEmpty() ? EOF_CHAR : str.charAt(0);
    }

    private char EatNextChar(StringBuilder str) {
        return EatNextChar(str, 1);
    }

    private static char PeekNextChar(CharSequence str, int step) {
        return step < str.length() ? str.charAt(step) : EOF_CHAR;
    }

    private static String ExtractSingleLineComment(StringBuilder currInput) {
        int end = currInput.indexOf("\n");
        return end == -1 ? currInput.toString() : currInput.substring(0, end);
    }

    private String ExtractMultiLineComments(StringBuilder currInput) {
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
                input.append(_requestSourceLine());
        }

        moveFront(input, commentStr, 2); // Remove */.
    }

    private static void moveFront(StringBuilder from, StringBuilder to, int count) {
        int size = Math.min(count, from.length());
        to.append(from, 0, size);
        from.delete(0, size);
    }

    private TToken _getNextTokenInternal(boolean ignoreQueue) {
        if (!ignoreQueue && !mTokensQueue.isEmpty())
            return mTokensQueue.pollFirst();

        if (mCurrLine.isEmpty()) {
            // If it's still empty then we've reached the end of the source.
            mCurrLine.append(_requestSourceLine());
            if (mCurrLine.isEmpty())
                return mEOFToken;
        }

        return _scanTokens(mCurrLine);
    }

    private TToken _scanTokens(StringBuilder inputLine) {
        StringBuilder currStr = new StringBuilder();

        while (!inputLine.isEmpty()) {
            char ch = inputLine.charAt(0);

            if (ch == '.' && PeekNextChar(inputLine, 1) == '.' && PeekNextChar(inputLine, 2) == '.') {
                if (!currStr.isEmpty())
                    return blob(currStr);

                EatNextChar(inputLine, 3);
                return token(E_TOKEN_TYPE.ELLIPSIS, "...");
            }

            if (ch == '/') {
                String commentStr = "";

                if (PeekNextChar(inputLine, 1) == '/') { // Found a single line C++ style comment.
                    commentStr = ExtractSingleLineComment(inputLine);
                } else if (PeekNextChar(inputLine, 1) == '*') { // Multi-line commentary.
                    commentStr = ExtractMultiLineComments(inputLine);
                }

                if (!commentStr.isEmpty()) {
                    EatNextChar(inputLine, commentStr.length());
                    return token(E_TOKEN_TYPE.COMMENTARY, commentStr);
                }
            }

            if (ch == '\n' || ch == '\r') {
                if (!currStr.isEmpty())
                    return new TToken(E_TOKEN_TYPE.BLOB, currStr.toString(), mCurrLineIndex);

                String separatorStr = String.valueOf(ch);

                char nextCh = PeekNextChar(inputLine, 1);
                if (ch == '\r' && nextCh == '\n')
                    separatorStr += nextCh;

                EatNextChar(inputLine, separatorStr.length());
                return token(E_TOKEN_TYPE.NEWLINE, separatorStr);
            }

            if (isspace(ch)) {
                if (!currStr.isEmpty())
                    return blob(currStr);

                String separatorStr = String.valueOf(inputLine.charAt(0));

                EatNextChar(inputLine);
                return token(E_TOKEN_TYPE.SPACE, separatorStr);
            }

            if (ch == '#') { // It could be # operator or a directive.
                if (!currStr.isEmpty())
                    return blob(currStr);

                // Skip whitespaces if there're exist.
                do {
                    EatNextChar(inputLine);
                } while (isspace(PeekNextChar(inputLine, 0)));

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

                        return token(E_TOKEN_TYPE.CUSTOM_DIRECTIVE, currDirectiveStr);
                    }
                }

                // If we've reached this line it's # operator not directive.
                if (!inputLine.isEmpty()) {
                    char nextCh = inputLine.charAt(0);
                    if (nextCh == '#') { // Concatenation operator.
                        inputLine.delete(0, 1);
                        ++mCurrPos;
                        return token(E_TOKEN_TYPE.CONCAT_OP, "");
                    }

                    if (nextCh != ' ') // Stringification operator.
                        return token(E_TOKEN_TYPE.STRINGIZE_OP, "");

                    return token(E_TOKEN_TYPE.BLOB, "#");
                }
            }

            if (isdigit(ch)) {
                if (!currStr.isEmpty())
                    return blob(currStr);

                StringBuilder number = new StringBuilder();

                if (ch == '0' && !inputLine.isEmpty()) {
                    EatNextChar(inputLine);

                    number.append(ch);

                    char nextCh = inputLine.isEmpty() ? '\0' : inputLine.charAt(0);
                    if (nextCh == 'x' || isdigit(nextCh)) {
                        inputLine.delete(0, 1);
                        ++mCurrPos;

                        number.append(nextCh);
                    } else {
                        return token(E_TOKEN_TYPE.NUMBER, number.toString());
                    }
                }

                int charsToRemove = 0;

                for (int i = 0; i < inputLine.length() && isdigit(ch = inputLine.charAt(i)); i++) {
                    number.append(ch);
                    ++charsToRemove;
                }

                inputLine.delete(0, charsToRemove);
                mCurrPos += charsToRemove;

                return token(E_TOKEN_TYPE.NUMBER, number.toString());
            }

            if (ch == '_' || isalpha(ch)) { // Parse identifier.
                if (!currStr.isEmpty())
                    return new TToken(E_TOKEN_TYPE.BLOB, currStr.toString(), mCurrLineIndex);

                StringBuilder identifier = new StringBuilder();

                do {
                    identifier.append(ch);
                    EatNextChar(inputLine);
                } while (!inputLine.isEmpty() && (isalnum(ch = inputLine.charAt(0)) || ch == '_'));

                String name = identifier.toString();
                return token(keywordsMap.contains(name) ? E_TOKEN_TYPE.KEYWORD : E_TOKEN_TYPE.IDENTIFIER, name);
            }

            EatNextChar(inputLine);

            if (separators.indexOf(ch) != -1) {
                if (!currStr.isEmpty()) {
                    TToken separatingToken = _scanSeparatorTokens(ch, inputLine);
                    if (separatingToken.mType() != mEOFToken.mType())
                        mTokensQueue.addFirst(separatingToken);

                    return blob(currStr); // Flush current blob.
                }

                TToken separatingToken = _scanSeparatorTokens(ch, inputLine);
                if (separatingToken.mType() != mEOFToken.mType())
                    return separatingToken;
            }

            currStr.append(ch);
        }

        if (!currStr.isEmpty())
            return blob(currStr);

        PopStream();

        // Try to continue preprocessing if there is at least one input stream.
        if (!mStreamsContext.isEmpty())
            return GetNextToken();

        return mEOFToken;
    }

    private TToken token(E_TOKEN_TYPE type, String rawView) {
        return new TToken(type, rawView, mCurrLineIndex, mCurrPos);
    }

    private TToken blob(StringBuilder currStr) {
        return token(E_TOKEN_TYPE.BLOB, currStr.toString());
    }

    private static boolean IsEscapeSequenceAtPos(CharSequence str, int pos) {
        if (pos + 1 >= str.length() || str.charAt(pos) != '\\')
            return false;

        return "'\\n\"abfrtv".indexOf(str.charAt(pos + 1)) != -1;
    }

    private String _requestSourceLine() {
        IInputStream currInputStream = _getActiveStream();

        if (currInputStream == null || !currInputStream.HasNextLine())
            return "";

        StringBuilder sourceLine = new StringBuilder(currInputStream.ReadLine());
        ++mCurrLineIndex;

        // Join lines that were split with backslash sign.
        int pos;
        while ((pos = sourceLine.indexOf("\\")) != -1
                && (isspace(PeekNextChar(sourceLine, pos + 1)) || PeekNextChar(sourceLine, pos + 1) == EOF_CHAR)
                && !IsEscapeSequenceAtPos(sourceLine, pos)) {
            if (currInputStream.HasNextLine()) {
                sourceLine.setLength(pos > 0 ? pos - 1 : 0);
                sourceLine.append(currInputStream.ReadLine());
                ++mCurrLineIndex;

                continue;
            }

            sourceLine.setLength(pos);
        }

        return sourceLine.toString();
    }

    private TToken _scanSeparatorTokens(char ch, StringBuilder inputLine) {
        return switch (ch) {
            case ',' -> token(E_TOKEN_TYPE.COMMA, ",");
            case '(' -> token(E_TOKEN_TYPE.OPEN_BRACKET, "(");
            case ')' -> token(E_TOKEN_TYPE.CLOSE_BRACKET, ")");
            case '[' -> token(E_TOKEN_TYPE.OPEN_SQUARE_BRACKET, "[");
            case ']' -> token(E_TOKEN_TYPE.CLOSE_SQUARE_BRACKET, "]");
            case '{' -> token(E_TOKEN_TYPE.OPEN_BRACE, "{");
            case '}' -> token(E_TOKEN_TYPE.CLOSE_BRACE, "}");
            case '<' -> {
                if (eat(inputLine, '<'))
                    yield token(E_TOKEN_TYPE.LSHIFT, "<<");
                if (eat(inputLine, '='))
                    yield token(E_TOKEN_TYPE.LE, "<=");
                yield token(E_TOKEN_TYPE.LESS, "<");
            }
            case '>' -> {
                if (eat(inputLine, '>'))
                    yield token(E_TOKEN_TYPE.RSHIFT, ">>");
                if (eat(inputLine, '='))
                    yield token(E_TOKEN_TYPE.GE, ">=");
                yield token(E_TOKEN_TYPE.GREATER, ">");
            }
            case '"' -> token(E_TOKEN_TYPE.QUOTES, "\"");
            case '+' -> token(E_TOKEN_TYPE.PLUS, "+");
            case '-' -> token(E_TOKEN_TYPE.MINUS, "-");
            case '*' -> token(E_TOKEN_TYPE.STAR, "*");
            case '/' -> token(E_TOKEN_TYPE.SLASH, "/");
            case '&' -> eat(inputLine, '&') ? token(E_TOKEN_TYPE.AND, "&&") : token(E_TOKEN_TYPE.AMPERSAND, "&");
            case '|' -> eat(inputLine, '|') ? token(E_TOKEN_TYPE.OR, "||") : token(E_TOKEN_TYPE.VLINE, "|");
            case '!' -> eat(inputLine, '=') ? token(E_TOKEN_TYPE.NE, "!=") : token(E_TOKEN_TYPE.NOT, "!");
            case '=' -> eat(inputLine, '=') ? token(E_TOKEN_TYPE.EQ, "==") : token(E_TOKEN_TYPE.BLOB, "=");
            case ';' -> token(E_TOKEN_TYPE.SEMICOLON, ";");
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

    private IInputStream _getActiveStream() {
        return mStreamsContext.peek();
    }
}
