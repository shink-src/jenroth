package org.jenroth.library.preprocessor.tcpp;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.jenroth.utility.OeException;

/**
 * The class implements main functionality of C preprocessor. To preprocess some source code string, create an
 * instance of this class and call {@link #process}.
 *
 * <p>Translated from tcpp. Errors are reported through the error callback and processing goes on. Where tcpp never
 * returns or has undefined behavior on malformed input, an error is reported or an exception is thrown instead.
 */
public class Preprocessor {
    /**
     * @param mOnErrorCallback              Invoked for every error.
     * @param mOnIncludeCallback            Returns the stream for an include path, the flag is set for {@code <>}
     *                                      includes. Includes are ignored if {@code null}.
     * @param mSkipComments                 Whether to drop comments from the output.
     */
    public record TPreprocessorConfigInfo(Consumer<TErrorInfo> mOnErrorCallback,
            BiFunction<String, Boolean, IInputStream> mOnIncludeCallback, boolean mSkipComments) {}

    @FunctionalInterface
    public interface TDirectiveHandler {
        TToken apply(Preprocessor preprocessor, Lexer lexer);
    }

    private static final class TIfStackEntry {
        private boolean mShouldBeSkipped;
        private boolean mHasElseBeenFound = false;
        private boolean mHasIfBlockBeenEntered;
        private final boolean mIsParentBlockActive;

        private TIfStackEntry(boolean shouldBeSkipped, boolean isParentBlockActive) {
            mShouldBeSkipped = shouldBeSkipped;
            mHasIfBlockBeenEntered = !shouldBeSkipped;
            mIsParentBlockActive = isParentBlockActive;
        }
    }

    private static final List<String> BuiltInDefines = List.of("__LINE__", "__VA_ARGS__");

    // tcpp never returns on macros that expand into each other, these turn that into an exception.
    private static final int MAX_MACRO_EXPANSIONS = 1 << 20;
    private static final int MAX_EXPRESSION_DEPTH = 256;

    private int macroExpansions = 0;
    private int expressionDepth = 0;

    private final Lexer mpLexer;
    private final Consumer<TErrorInfo> mOnErrorCallback;
    private final BiFunction<String, Boolean, IInputStream> mOnIncludeCallback;
    private final boolean mSkipCommentsTokens;
    private final Map<String, TDirectiveHandler> mCustomDirectivesHandlersMap = new HashMap<>();
    private final List<TMacroDesc> mSymTable = new ArrayList<>();
    private final List<String> mContextStack = new ArrayList<>();
    private final Deque<TIfStackEntry> mConditionalBlocksStack = new ArrayDeque<>();

    public Preprocessor(Lexer lexer, TPreprocessorConfigInfo config) {
        mpLexer = lexer;
        mOnErrorCallback = config.mOnErrorCallback();
        mOnIncludeCallback = config.mOnIncludeCallback();
        mSkipCommentsTokens = config.mSkipComments();

        for (String currSystemDefine : BuiltInDefines)
            mSymTable.add(new TMacroDesc(currSystemDefine));
    }

    public boolean addCustomDirectiveHandler(String directive, TDirectiveHandler handler) {
        if (mCustomDirectivesHandlersMap.containsKey(directive) || !mpLexer.addCustomDirective(directive))
            return false;

        mCustomDirectivesHandlersMap.put(directive, handler);
        return true;
    }

    public List<TToken> process() {
        List<TToken> processedTokens = new ArrayList<>();

        // First stage of preprocessing, expand macros and include directives.
        while (mpLexer.hasNextToken()) {
            TToken currToken = mpLexer.getNextToken();

            switch (currToken.mType()) {
                case DEFINE -> createMacroDefinition();
                case UNDEF -> {
                    currToken = mpLexer.getNextToken();
                    expect(TokenType.SPACE, currToken.mType());

                    currToken = mpLexer.getNextToken();
                    expect(TokenType.IDENTIFIER, currToken.mType());

                    removeMacroDefinition(currToken.mRawView());
                }
                case IF -> mConditionalBlocksStack.push(processIfConditional());
                case IFNDEF -> mConditionalBlocksStack.push(processIfndefConditional());
                case IFDEF -> mConditionalBlocksStack.push(processIfdefConditional());
                case ELIF -> processElifConditional(mConditionalBlocksStack.element());
                case ELSE -> processElseConditional(mConditionalBlocksStack.element());
                case ENDIF -> {
                    if (mConditionalBlocksStack.isEmpty())
                        error(ErrorType.UNBALANCED_ENDIF);
                    else
                        mConditionalBlocksStack.pop();
                }
                case INCLUDE -> processInclusion();
                case IDENTIFIER -> { // Try to expand some macro here.
                    TMacroDesc macro = findMacro(currToken.mRawView());

                    if (macro != null && !mContextStack.contains(currToken.mRawView())) {
                        if (++macroExpansions > MAX_MACRO_EXPANSIONS)
                            throw new OeException("Macro '{}' expands without end", macro.mName);
                        mpLexer.appendFront(expandMacroDefinition(macro, currToken, mpLexer::getNextToken));
                    } else {
                        appendToken(processedTokens, currToken);
                    }
                }
                case REJECT_MACRO -> mContextStack.removeIf(currToken.mRawView()::equals);
                case CONCAT_OP -> processConcatenation(processedTokens);
                case STRINGIZE_OP -> {
                    if (mContextStack.isEmpty()) {
                        error(ErrorType.INCORRECT_OPERATION_USAGE);
                        continue;
                    }

                    appendToken(processedTokens, new TToken(TokenType.QUOTES, "\""));
                    appendToken(processedTokens, mpLexer.getNextToken());
                    appendToken(processedTokens, new TToken(TokenType.QUOTES, "\""));
                }
                case CUSTOM_DIRECTIVE -> {
                    TDirectiveHandler handler = mCustomDirectivesHandlersMap.get(currToken.mRawView());
                    if (handler != null)
                        appendToken(processedTokens, handler.apply(this, mpLexer));
                    else
                        error(ErrorType.UNDEFINED_DIRECTIVE);
                }
                default -> {
                    if (currToken.mType() != TokenType.COMMENTARY || !mSkipCommentsTokens)
                        appendToken(processedTokens, currToken);
                }
            }

            if (!mpLexer.hasNextToken())
                mpLexer.popStream();
        }

        return processedTokens;
    }

    public static String toString(Collection<TToken> tokens) {
        StringBuilder output = new StringBuilder();

        for (TToken currToken : tokens)
            output.append(currToken.mRawView());

        return output.toString();
    }

    public List<TMacroDesc> getSymbolsTable() {
        return mSymTable.stream().map(TMacroDesc::new).toList();
    }

    private void appendToken(List<TToken> processedTokens, TToken token) {
        if (!shouldTokenBeSkipped())
            processedTokens.add(token);
    }

    private void processConcatenation(List<TToken> processedTokens) {
        while (!processedTokens.isEmpty() && processedTokens.getLast().mType() == TokenType.SPACE)
            processedTokens.removeLast();

        TToken currToken = trySkipWhitespaceTokensSequence(mpLexer::getNextToken, mpLexer.getNextToken());

        if (shouldTokenBeSkipped())
            return;

        if (processedTokens.isEmpty()) {
            error(ErrorType.INCORRECT_OPERATION_USAGE);
            return;
        }

        TToken last = processedTokens.getLast();
        processedTokens.set(processedTokens.size() - 1, last.withRawView(last.mRawView() + currToken.mRawView()));
    }

    private void error(ErrorType type) {
        mOnErrorCallback.accept(new TErrorInfo(type, mpLexer.getCurrLineIndex()));
    }

    private TMacroDesc findMacro(String name) {
        for (TMacroDesc macro : mSymTable)
            if (macro.mName.equals(name))
                return macro;
        return null;
    }

    // Eats all whitespace tokens and returns the first token which is not a space.
    private static TToken trySkipWhitespaceTokensSequence(Supplier<TToken> getNextToken, TToken initialToken) {
        TToken currToken = initialToken;

        while (currToken.mType() == TokenType.SPACE)
            currToken = getNextToken.get();

        return currToken;
    }

    private static Supplier<TToken> tokensReader(Iterable<TToken> tokens) {
        Iterator<TToken> it = tokens.iterator();
        return () -> it.hasNext() ? it.next() : new TToken(TokenType.END);
    }

    private TToken nextSignificantToken() {
        return trySkipWhitespaceTokensSequence(mpLexer::getNextToken, mpLexer.getNextToken());
    }

    private void createMacroDefinition() {
        TMacroDesc macroDesc = new TMacroDesc();

        TToken currToken = mpLexer.getNextToken();
        expect(TokenType.SPACE, currToken.mType());

        currToken = mpLexer.getNextToken();
        expect(TokenType.IDENTIFIER, currToken.mType());

        macroDesc.mName = currToken.mRawView();

        currToken = mpLexer.getNextToken();

        switch (currToken.mType()) {
            case SPACE -> extractMacroValue(macroDesc); // Object like macro.
            case NEWLINE, END ->
                macroDesc.mValue.add(new TToken(TokenType.NUMBER, "1", mpLexer.getCurrLineIndex()));
            case OPEN_BRACKET -> { // Function like macro.
                while (true) {
                    currToken = nextSignificantToken();

                    switch (currToken.mType()) {
                        case IDENTIFIER -> macroDesc.mArgsNames.add(currToken.mRawView());
                        case ELLIPSIS -> {
                            macroDesc.mArgsNames.add("__VA_ARGS__");
                            macroDesc.mVariadic = true;
                        }
                        default -> error(ErrorType.UNEXPECTED_TOKEN);
                    }

                    currToken = nextSignificantToken();
                    if (macroDesc.mVariadic) {
                        expect(TokenType.CLOSE_BRACKET, currToken.mType());
                        break;
                    }
                    if (currToken.mType() == TokenType.CLOSE_BRACKET)
                        break;

                    expect(TokenType.COMMA, currToken.mType());
                    if (currToken.mType() == TokenType.END)
                        break;
                }

                extractMacroValue(macroDesc);
            }
            default -> error(ErrorType.INVALID_MACRO_DEFINITION);
        }

        if (shouldTokenBeSkipped())
            return;

        if (findMacro(macroDesc.mName) != null) {
            error(ErrorType.MACRO_ALREADY_DEFINED);
            return;
        }

        mSymTable.add(macroDesc);
    }

    private void extractMacroValue(TMacroDesc desc) {
        TToken currToken = nextSignificantToken();

        if (currToken.mType() != TokenType.NEWLINE) {
            desc.mValue.add(currToken);

            boolean isStringificationOperator = currToken.mType() == TokenType.STRINGIZE_OP;

            while ((currToken = mpLexer.getNextToken()).mType() != TokenType.NEWLINE
                    && currToken.mType() != TokenType.END) {
                if (currToken.mType() == TokenType.IDENTIFIER && currToken.mRawView().equals(desc.mName)) {
                    desc.mValue.add(new TToken(TokenType.BLOB, currToken.mRawView())); // Prevent self recursion.
                    continue;
                }

                if (currToken.mType() == TokenType.IDENTIFIER && isStringificationOperator
                        && !desc.mArgsNames.contains(currToken.mRawView())) // Validate argument of the operator.
                    error(ErrorType.INCORRECT_STRINGIFY_OPERATOR_USAGE);

                desc.mValue.add(currToken);
            }
        }

        if (desc.mValue.isEmpty())
            desc.mValue.add(new TToken(TokenType.NUMBER, "1", mpLexer.getCurrLineIndex()));

        expect(TokenType.NEWLINE, currToken.mType());
    }

    private void removeMacroDefinition(String macroName) {
        if (shouldTokenBeSkipped())
            return;

        TMacroDesc macro = findMacro(macroName);
        if (macro == null) {
            error(ErrorType.UNDEFINED_MACRO);
            return;
        }

        mSymTable.remove(macro);

        TToken currToken = mpLexer.getNextToken();
        expect(TokenType.NEWLINE, currToken.mType());
    }

    private List<TToken> expandMacroDefinition(TMacroDesc macroDesc, TToken idToken,
            Supplier<TToken> getNextTokenCallback) {
        // Expand object like macro with simple replacement.
        if (macroDesc.mArgsNames.isEmpty()) {
            // If an argument is stringized or concatenated, the prescan does not occur.
            if (mpLexer.peekNextToken().mType() == TokenType.CONCAT_OP)
                return List.of(new TToken(TokenType.BLOB, macroDesc.mName)); // BLOB prevents an infinite loop.

            if (macroDesc.mName.equals(BuiltInDefines.get(0))) // __LINE__
                return List.of(new TToken(TokenType.BLOB, Long.toString(idToken.mLineId())));
            if (macroDesc.mName.equals(BuiltInDefines.get(1))) // __VA_ARGS__
                return List.of(new TToken(TokenType.BLOB, idToken.mRawView()));

            return new ArrayList<>(macroDesc.mValue);
        }

        mContextStack.add(macroDesc.mName);

        // Function like macro's case.
        TToken currToken = trySkipWhitespaceTokensSequence(getNextTokenCallback, getNextTokenCallback.get());

        if (currToken.mType() != TokenType.OPEN_BRACKET) // Function like macro without brackets is not expanded.
            return List.of(new TToken(TokenType.BLOB, macroDesc.mName), currToken);

        List<List<TToken>> processingTokens = new ArrayList<>();
        int currNestingLevel = 0;

        // Read all arguments values.
        while (true) {
            List<TToken> currArgTokens = new ArrayList<>();

            boolean hasAnySpace = false;
            while ((currToken = getNextTokenCallback.get()).mType() == TokenType.SPACE) // Skip space tokens.
                hasAnySpace = true;

            if (currToken.mType() == TokenType.CLOSE_BRACKET || currToken.mType() == TokenType.COMMA) {
                if (!hasAnySpace)
                    break; // There should be at least one space for empty argument.
                currArgTokens.add(new TToken(TokenType.SPACE, " "));
            } else {
                currArgTokens.add(currToken);
            }

            if (currToken.mType() != TokenType.CLOSE_BRACKET) {
                if (currToken.mType() == TokenType.OPEN_BRACKET)
                    ++currNestingLevel;

                currToken = trySkipWhitespaceTokensSequence(getNextTokenCallback, getNextTokenCallback.get());

                while (currToken.mType() != TokenType.END && (currNestingLevel != 0
                        || (currToken.mType() != TokenType.COMMA && currToken.mType() != TokenType.NEWLINE
                                && currToken.mType() != TokenType.CLOSE_BRACKET))) {
                    if (currToken.mType() == TokenType.OPEN_BRACKET)
                        ++currNestingLevel;
                    else if (currToken.mType() == TokenType.CLOSE_BRACKET)
                        --currNestingLevel;

                    currArgTokens.add(currToken);
                    currToken = getNextTokenCallback.get();
                }

                if (currToken.mType() != TokenType.COMMA && currToken.mType() != TokenType.CLOSE_BRACKET)
                    expect(TokenType.COMMA, currToken.mType());
            }

            processingTokens.add(currArgTokens);

            if (currToken.mType() == TokenType.CLOSE_BRACKET || currToken.mType() == TokenType.END)
                break;
        }

        List<String> argsList = macroDesc.mArgsNames;
        if (macroDesc.mVariadic ? processingTokens.size() + 1 < argsList.size()
                : processingTokens.size() != argsList.size())
            error(ErrorType.INCONSISTENT_MACRO_ARITY);

        // Execute macro's expansion.
        List<TToken> replacementList = new ArrayList<>(macroDesc.mValue);
        List<TToken> currExpandedArgTokens = List.of();

        for (int currArgIndex = 0; currArgIndex < Math.min(processingTokens.size(), argsList.size()); ++currArgIndex) {
            boolean variadics = macroDesc.mVariadic && currArgIndex == argsList.size() - 1;
            String currArgName = argsList.get(currArgIndex);

            StringBuilder replacement = new StringBuilder(toString(processingTokens.get(currArgIndex)));
            if (variadics)
                for (int i = currArgIndex + 1; i < processingTokens.size(); ++i)
                    replacement.append(",").append(toString(processingTokens.get(i)));
            String replacementValue = replacement.toString();

            for (int currTokenIndex = 0; currTokenIndex < replacementList.size(); ++currTokenIndex) {
                TToken token = replacementList.get(currTokenIndex);

                if (token.mType() != TokenType.IDENTIFIER || !token.mRawView().equals(currArgName))
                    continue;

                // Check whether argument is used as an operand of token-pasting or stringification operators.
                boolean isTokenPastingOperand =
                        isConcatOperator(replacementList, currTokenIndex + 1, 1)
                                || isConcatOperator(replacementList, currTokenIndex - 1, -1);
                boolean isStringifyOperand = currTokenIndex > 0
                        && replacementList.get(currTokenIndex - 1).mType() == TokenType.STRINGIZE_OP;

                if (isTokenPastingOperand || isStringifyOperand) {
                    replacementList.set(currTokenIndex, token.withRawView(replacementValue));
                    continue;
                }

                // An argument with an empty value reuses the previous expansion.
                if (!replacementValue.isEmpty())
                    currExpandedArgTokens = expandArg(tokensReader(processingTokens.get(currArgIndex)));

                replacementList.set(currTokenIndex, currExpandedArgTokens.getFirst());

                if (currExpandedArgTokens.size() > 1) {
                    replacementList.addAll(currTokenIndex + 1,
                            currExpandedArgTokens.subList(1, currExpandedArgTokens.size()));
                    currTokenIndex += currExpandedArgTokens.size() - 1;
                }
            }

            if (variadics)
                break;
        }

        replacementList.add(new TToken(TokenType.REJECT_MACRO, macroDesc.mName));
        return replacementList;
    }

    // Whether the first non-space token, looking from index in the direction of step, is ##.
    private static boolean isConcatOperator(List<TToken> tokens, int index, int step) {
        for (int i = index; i >= 0 && i < tokens.size(); i += step)
            if (tokens.get(i).mType() != TokenType.SPACE)
                return tokens.get(i).mType() == TokenType.CONCAT_OP;
        return false;
    }

    private List<TToken> expandArg(Supplier<TToken> getNextTokenCallback) {
        List<TToken> outputSequence = new ArrayList<>();

        TToken currToken;

        while ((currToken = getNextTokenCallback.get()).mType() != TokenType.END) {
            switch (currToken.mType()) {
                case IDENTIFIER -> { // Try to expand some macro here.
                    TMacroDesc macro = findMacro(currToken.mRawView());

                    if (macro != null && !mContextStack.contains(currToken.mRawView()))
                        outputSequence.addAll(0, expandMacroDefinition(macro, currToken, getNextTokenCallback));
                    else
                        outputSequence.add(currToken);
                }
                case REJECT_MACRO -> mContextStack.removeIf(currToken.mRawView()::equals);
                case CONCAT_OP -> {}
                case STRINGIZE_OP -> {
                    if (mContextStack.isEmpty()) {
                        error(ErrorType.INCORRECT_OPERATION_USAGE);
                        continue;
                    }

                    String raw = "\"" + mpLexer.getNextToken().mRawView() + "\"";
                    outputSequence.add(new TToken(TokenType.BLOB, raw, currToken.mLineId(), currToken.mPos()));
                }
                default -> {
                    if (currToken.mType() != TokenType.COMMENTARY || !mSkipCommentsTokens)
                        outputSequence.add(currToken);
                }
            }
        }

        assert !outputSequence.isEmpty();

        return outputSequence;
    }

    private void expect(TokenType expectedType, TokenType actualType) {
        if (expectedType != actualType)
            error(ErrorType.UNEXPECTED_TOKEN);
    }

    private void processInclusion() {
        if (shouldTokenBeSkipped())
            return;

        TToken currToken = nextSignificantToken();

        if (currToken.mType() != TokenType.LESS && currToken.mType() != TokenType.QUOTES) {
            while (mpLexer.getNextToken().mType() == TokenType.NEWLINE) {} // Skip to end of current line.

            error(ErrorType.INVALID_INCLUDE_DIRECTIVE);
            return;
        }

        boolean isSystemPathInclusion = currToken.mType() == TokenType.LESS;

        StringBuilder path = new StringBuilder();

        while (true) {
            currToken = mpLexer.getNextToken();
            if (currToken.mType() == TokenType.QUOTES || currToken.mType() == TokenType.GREATER)
                break;

            if (currToken.mType() == TokenType.NEWLINE || currToken.mType() == TokenType.END) {
                error(ErrorType.UNEXPECTED_END_OF_INCLUDE_PATH);
                break;
            }

            path.append(currToken.mRawView());
        }

        currToken = nextSignificantToken();

        if (currToken.mType() != TokenType.NEWLINE && currToken.mType() != TokenType.END)
            error(ErrorType.UNEXPECTED_TOKEN);

        if (mOnIncludeCallback != null)
            mpLexer.pushStream(mOnIncludeCallback.apply(path.toString(), isSystemPathInclusion));
    }

    private boolean isParentBlockActive() {
        TIfStackEntry top = mConditionalBlocksStack.peek();
        return top == null || (top.mIsParentBlockActive && !top.mShouldBeSkipped);
    }

    private TIfStackEntry processIfConditional() {
        TToken currToken = mpLexer.getNextToken();
        expect(TokenType.SPACE, currToken.mType());

        List<TToken> expressionTokens = new ArrayList<>();

        while ((currToken = mpLexer.getNextToken()).mType() != TokenType.NEWLINE
                && currToken.mType() != TokenType.END) {
            if (currToken.mType() != TokenType.SPACE)
                expressionTokens.add(currToken);
        }

        expect(TokenType.NEWLINE, currToken.mType());

        // The parent state is used to inherit disabled state for nested blocks.
        return new TIfStackEntry(evaluateExpression(expressionTokens) == 0, isParentBlockActive());
    }

    private String readConditionalMacroName() {
        TToken currToken = mpLexer.getNextToken();
        expect(TokenType.SPACE, currToken.mType());

        currToken = mpLexer.getNextToken();
        expect(TokenType.IDENTIFIER, currToken.mType());

        String macroIdentifier = currToken.mRawView();

        currToken = nextSignificantToken();
        expect(TokenType.NEWLINE, currToken.mType());

        return macroIdentifier;
    }

    private TIfStackEntry processIfdefConditional() {
        boolean skip = findMacro(readConditionalMacroName()) == null;
        return new TIfStackEntry(skip, isParentBlockActive());
    }

    private TIfStackEntry processIfndefConditional() {
        boolean skip = findMacro(readConditionalMacroName()) != null;
        return new TIfStackEntry(skip, isParentBlockActive());
    }

    private void processElseConditional(TIfStackEntry currStackEntry) {
        if (currStackEntry.mHasElseBeenFound) {
            error(ErrorType.ANOTHER_ELSE_BLOCK_FOUND);
            return;
        }

        currStackEntry.mShouldBeSkipped = currStackEntry.mHasIfBlockBeenEntered || !currStackEntry.mShouldBeSkipped;
        currStackEntry.mHasElseBeenFound = true;
    }

    private void processElifConditional(TIfStackEntry currStackEntry) {
        if (currStackEntry.mHasElseBeenFound) {
            error(ErrorType.ELIF_BLOCK_AFTER_ELSE_FOUND);
            return;
        }

        TToken currToken = mpLexer.getNextToken();
        expect(TokenType.SPACE, currToken.mType());

        List<TToken> expressionTokens = new ArrayList<>();

        while ((currToken = mpLexer.getNextToken()).mType() != TokenType.NEWLINE
                && currToken.mType() != TokenType.END)
            expressionTokens.add(currToken);

        expect(TokenType.NEWLINE, currToken.mType());

        currStackEntry.mShouldBeSkipped =
                currStackEntry.mHasIfBlockBeenEntered || evaluateExpression(expressionTokens) == 0;

        if (!currStackEntry.mShouldBeSkipped)
            currStackEntry.mHasIfBlockBeenEntered = true;
    }

    private int evaluateExpression(Collection<TToken> exprTokens) {
        if (++expressionDepth > MAX_EXPRESSION_DEPTH)
            throw new OeException("Preprocessor expression is nested too deeply");

        int result = new ExpressionEvaluator(exprTokens).evalOrExpr();
        expressionDepth--;
        return result;
    }

    private boolean shouldTokenBeSkipped() {
        TIfStackEntry top = mConditionalBlocksStack.peek();
        return top != null && (top.mShouldBeSkipped || !top.mIsParentBlockActive);
    }

    private static int atoi(String str) {
        int i = 0;
        while (i < str.length() && " \t\n\u000B\f\r".indexOf(str.charAt(i)) != -1)
            i++;

        int sign = 1;
        if (i < str.length() && (str.charAt(i) == '+' || str.charAt(i) == '-'))
            sign = str.charAt(i++) == '-' ? -1 : 1;

        long result = 0;
        for (; i < str.length() && str.charAt(i) >= '0' && str.charAt(i) <= '9'; i++)
            result = result * 10 + (str.charAt(i) - '0');

        return (int) (sign * result);
    }

    private static int stoi(String str) {
        int end = 0;
        while (end < str.length() && str.charAt(end) >= '0' && str.charAt(end) <= '9')
            end++;

        return Integer.parseInt(str.substring(0, end));
    }

    private final class ExpressionEvaluator {
        private final Deque<TToken> tokens;

        private ExpressionEvaluator(Collection<TToken> exprTokens) {
            tokens = new ArrayDeque<>(exprTokens);
            tokens.addLast(new TToken(TokenType.END));
        }

        private TokenType frontType() {
            return front().mType();
        }

        private TToken front() {
            TToken token = tokens.peekFirst();
            return token != null ? token : new TToken(TokenType.END);
        }

        private void erase() {
            tokens.pollFirst();
        }

        private void skipSpaces() {
            while (frontType() == TokenType.SPACE)
                erase();
        }

        private int evalPrimary() {
            skipSpaces();

            TToken currToken = front();

            switch (currToken.mType()) {
                case IDENTIFIER -> {
                    if (currToken.mRawView().equals("defined")) {
                        // defined ( X )
                        erase();
                        skipSpaces();
                        expect(TokenType.OPEN_BRACKET, frontType());

                        erase();
                        skipSpaces();
                        expect(TokenType.IDENTIFIER, frontType());

                        TToken identifierToken = front();

                        erase();
                        skipSpaces();
                        expect(TokenType.CLOSE_BRACKET, frontType());

                        return findMacro(identifierToken.mRawView()) != null ? 1 : 0;
                    }

                    erase();

                    // Try to expand macro's value.
                    TMacroDesc macro = findMacro(currToken.mRawView());
                    if (macro == null)
                        return atoi(currToken.mRawView());

                    if (macro.mArgsNames.isEmpty())
                        return evaluateExpression(macro.mValue); // Simple macro replacement.

                    // Macro function call so we should firstly expand that one.
                    return evaluateExpression(expandMacroDefinition(macro, currToken, tokensReader(tokens)));
                }
                case NUMBER -> {
                    erase();
                    return stoi(currToken.mRawView());
                }
                case OPEN_BRACKET -> {
                    erase();
                    return evaluateExpression(tokens);
                }
                default -> {
                    return 0;
                }
            }
        }

        private int evalUnary() {
            skipSpaces();

            boolean resultApply = false;
            while (frontType() == TokenType.NOT || frontType() == TokenType.MINUS) {
                if (frontType() == TokenType.MINUS)
                    error(ErrorType.INCORRECT_OPERATION_USAGE); // Unary minus is not supported.
                else
                    resultApply = !resultApply;
                erase();
            }

            // Even number of NOTs: false ^ false = false, false ^ true = true.
            // Odd number of NOTs: true ^ false = true (!false), true ^ true = false (!true).
            return (resultApply ? 1 : 0) ^ evalPrimary();
        }

        private int evalMultiplication() {
            int result = evalUnary();

            while (frontType() == TokenType.STAR || frontType() == TokenType.SLASH) {
                boolean isMultiplication = frontType() == TokenType.STAR;
                erase();

                if (isMultiplication) {
                    result = result * evalUnary();
                } else {
                    int secondOperand = evalUnary();
                    result = secondOperand != 0 ? result / secondOperand : 0; // Division by zero is false.
                }
            }

            return result;
        }

        private int evalAddition() {
            int result = evalMultiplication();

            while (frontType() == TokenType.PLUS || frontType() == TokenType.MINUS) {
                boolean isAddition = frontType() == TokenType.PLUS;
                erase();
                result = isAddition ? result + evalMultiplication() : result - evalMultiplication();
            }

            return result;
        }

        private int evalComparison() {
            int result = evalAddition();

            while (true) {
                TokenType type = frontType();
                switch (type) {
                    case LESS, GREATER, LE, GE -> erase();
                    default -> {
                        return result;
                    }
                }

                int rhs = evalAddition();
                result = switch (type) {
                    case LESS -> result < rhs ? 1 : 0;
                    case GREATER -> result > rhs ? 1 : 0;
                    case LE -> result <= rhs ? 1 : 0;
                    default -> result >= rhs ? 1 : 0;
                };
            }
        }

        private int evalEquality() {
            int result = evalComparison();

            while (frontType() == TokenType.EQ || frontType() == TokenType.NE) {
                boolean isEquality = frontType() == TokenType.EQ;
                erase();
                result = (result == evalComparison()) == isEquality ? 1 : 0;
            }

            return result;
        }

        private int evalAndExpr() {
            int result = evalEquality();

            skipSpaces();

            while (frontType() == TokenType.AND) {
                erase();
                result = result != 0 && evalEquality() != 0 ? 1 : 0;
            }

            return result;
        }

        private int evalOrExpr() {
            int result = evalAndExpr();

            while (frontType() == TokenType.OR) {
                erase();
                result = result != 0 || evalAndExpr() != 0 ? 1 : 0;
            }

            return result;
        }
    }
}
