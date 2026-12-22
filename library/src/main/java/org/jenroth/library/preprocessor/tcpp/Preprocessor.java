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
 * instance of this class and call {@link #Process}.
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

    private int _macroExpansions = 0;
    private int _expressionDepth = 0;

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

    public boolean AddCustomDirectiveHandler(String directive, TDirectiveHandler handler) {
        if (mCustomDirectivesHandlersMap.containsKey(directive) || !mpLexer.AddCustomDirective(directive))
            return false;

        mCustomDirectivesHandlersMap.put(directive, handler);
        return true;
    }

    public List<TToken> Process() {
        List<TToken> processedTokens = new ArrayList<>();

        // First stage of preprocessing, expand macros and include directives.
        while (mpLexer.HasNextToken()) {
            TToken currToken = mpLexer.GetNextToken();

            switch (currToken.mType()) {
                case DEFINE -> _createMacroDefinition();
                case UNDEF -> {
                    currToken = mpLexer.GetNextToken();
                    _expect(E_TOKEN_TYPE.SPACE, currToken.mType());

                    currToken = mpLexer.GetNextToken();
                    _expect(E_TOKEN_TYPE.IDENTIFIER, currToken.mType());

                    _removeMacroDefinition(currToken.mRawView());
                }
                case IF -> mConditionalBlocksStack.push(_processIfConditional());
                case IFNDEF -> mConditionalBlocksStack.push(_processIfndefConditional());
                case IFDEF -> mConditionalBlocksStack.push(_processIfdefConditional());
                case ELIF -> _processElifConditional(mConditionalBlocksStack.element());
                case ELSE -> _processElseConditional(mConditionalBlocksStack.element());
                case ENDIF -> {
                    if (mConditionalBlocksStack.isEmpty())
                        _error(E_ERROR_TYPE.UNBALANCED_ENDIF);
                    else
                        mConditionalBlocksStack.pop();
                }
                case INCLUDE -> _processInclusion();
                case IDENTIFIER -> { // Try to expand some macro here.
                    TMacroDesc macro = _findMacro(currToken.mRawView());

                    if (macro != null && !mContextStack.contains(currToken.mRawView())) {
                        if (++_macroExpansions > MAX_MACRO_EXPANSIONS)
                            throw new OeException("Macro '{}' expands without end", macro.mName);
                        mpLexer.AppendFront(_expandMacroDefinition(macro, currToken, mpLexer::GetNextToken));
                    } else {
                        _appendToken(processedTokens, currToken);
                    }
                }
                case REJECT_MACRO -> mContextStack.removeIf(currToken.mRawView()::equals);
                case CONCAT_OP -> _processConcatenation(processedTokens);
                case STRINGIZE_OP -> {
                    if (mContextStack.isEmpty()) {
                        _error(E_ERROR_TYPE.INCORRECT_OPERATION_USAGE);
                        continue;
                    }

                    _appendToken(processedTokens, new TToken(E_TOKEN_TYPE.QUOTES, "\""));
                    _appendToken(processedTokens, mpLexer.GetNextToken());
                    _appendToken(processedTokens, new TToken(E_TOKEN_TYPE.QUOTES, "\""));
                }
                case CUSTOM_DIRECTIVE -> {
                    TDirectiveHandler handler = mCustomDirectivesHandlersMap.get(currToken.mRawView());
                    if (handler != null)
                        _appendToken(processedTokens, handler.apply(this, mpLexer));
                    else
                        _error(E_ERROR_TYPE.UNDEFINED_DIRECTIVE);
                }
                default -> {
                    if (currToken.mType() != E_TOKEN_TYPE.COMMENTARY || !mSkipCommentsTokens)
                        _appendToken(processedTokens, currToken);
                }
            }

            if (!mpLexer.HasNextToken())
                mpLexer.PopStream();
        }

        return processedTokens;
    }

    public static String ToString(Collection<TToken> tokens) {
        StringBuilder output = new StringBuilder();

        for (TToken currToken : tokens)
            output.append(currToken.mRawView());

        return output.toString();
    }

    public List<TMacroDesc> GetSymbolsTable() {
        return mSymTable.stream().map(TMacroDesc::new).toList();
    }

    private void _appendToken(List<TToken> processedTokens, TToken token) {
        if (!_shouldTokenBeSkipped())
            processedTokens.add(token);
    }

    private void _processConcatenation(List<TToken> processedTokens) {
        while (!processedTokens.isEmpty() && processedTokens.getLast().mType() == E_TOKEN_TYPE.SPACE)
            processedTokens.removeLast();

        TToken currToken = TrySkipWhitespaceTokensSequence(mpLexer::GetNextToken, mpLexer.GetNextToken());

        if (_shouldTokenBeSkipped())
            return;

        if (processedTokens.isEmpty()) {
            _error(E_ERROR_TYPE.INCORRECT_OPERATION_USAGE);
            return;
        }

        TToken last = processedTokens.getLast();
        processedTokens.set(processedTokens.size() - 1, last.withRawView(last.mRawView() + currToken.mRawView()));
    }

    private void _error(E_ERROR_TYPE type) {
        mOnErrorCallback.accept(new TErrorInfo(type, mpLexer.GetCurrLineIndex()));
    }

    private TMacroDesc _findMacro(String name) {
        for (TMacroDesc macro : mSymTable)
            if (macro.mName.equals(name))
                return macro;
        return null;
    }

    // Eats all whitespace tokens and returns the first token which is not a space.
    private static TToken TrySkipWhitespaceTokensSequence(Supplier<TToken> getNextToken, TToken initialToken) {
        TToken currToken = initialToken;

        while (currToken.mType() == E_TOKEN_TYPE.SPACE)
            currToken = getNextToken.get();

        return currToken;
    }

    private static Supplier<TToken> _tokensReader(Iterable<TToken> tokens) {
        Iterator<TToken> it = tokens.iterator();
        return () -> it.hasNext() ? it.next() : new TToken(E_TOKEN_TYPE.END);
    }

    private TToken _nextSignificantToken() {
        return TrySkipWhitespaceTokensSequence(mpLexer::GetNextToken, mpLexer.GetNextToken());
    }

    private void _createMacroDefinition() {
        TMacroDesc macroDesc = new TMacroDesc();

        TToken currToken = mpLexer.GetNextToken();
        _expect(E_TOKEN_TYPE.SPACE, currToken.mType());

        currToken = mpLexer.GetNextToken();
        _expect(E_TOKEN_TYPE.IDENTIFIER, currToken.mType());

        macroDesc.mName = currToken.mRawView();

        currToken = mpLexer.GetNextToken();

        switch (currToken.mType()) {
            case SPACE -> _extractMacroValue(macroDesc); // Object like macro.
            case NEWLINE, END ->
                macroDesc.mValue.add(new TToken(E_TOKEN_TYPE.NUMBER, "1", mpLexer.GetCurrLineIndex()));
            case OPEN_BRACKET -> { // Function like macro.
                while (true) {
                    currToken = _nextSignificantToken();

                    switch (currToken.mType()) {
                        case IDENTIFIER -> macroDesc.mArgsNames.add(currToken.mRawView());
                        case ELLIPSIS -> {
                            macroDesc.mArgsNames.add("__VA_ARGS__");
                            macroDesc.mVariadic = true;
                        }
                        default -> _error(E_ERROR_TYPE.UNEXPECTED_TOKEN);
                    }

                    currToken = _nextSignificantToken();
                    if (macroDesc.mVariadic) {
                        _expect(E_TOKEN_TYPE.CLOSE_BRACKET, currToken.mType());
                        break;
                    }
                    if (currToken.mType() == E_TOKEN_TYPE.CLOSE_BRACKET)
                        break;

                    _expect(E_TOKEN_TYPE.COMMA, currToken.mType());
                    if (currToken.mType() == E_TOKEN_TYPE.END)
                        break;
                }

                _extractMacroValue(macroDesc);
            }
            default -> _error(E_ERROR_TYPE.INVALID_MACRO_DEFINITION);
        }

        if (_shouldTokenBeSkipped())
            return;

        if (_findMacro(macroDesc.mName) != null) {
            _error(E_ERROR_TYPE.MACRO_ALREADY_DEFINED);
            return;
        }

        mSymTable.add(macroDesc);
    }

    private void _extractMacroValue(TMacroDesc desc) {
        TToken currToken = _nextSignificantToken();

        if (currToken.mType() != E_TOKEN_TYPE.NEWLINE) {
            desc.mValue.add(currToken);

            boolean isStringificationOperator = currToken.mType() == E_TOKEN_TYPE.STRINGIZE_OP;

            while ((currToken = mpLexer.GetNextToken()).mType() != E_TOKEN_TYPE.NEWLINE
                    && currToken.mType() != E_TOKEN_TYPE.END) {
                if (currToken.mType() == E_TOKEN_TYPE.IDENTIFIER && currToken.mRawView().equals(desc.mName)) {
                    desc.mValue.add(new TToken(E_TOKEN_TYPE.BLOB, currToken.mRawView())); // Prevent self recursion.
                    continue;
                }

                if (currToken.mType() == E_TOKEN_TYPE.IDENTIFIER && isStringificationOperator
                        && !desc.mArgsNames.contains(currToken.mRawView())) // Validate argument of the operator.
                    _error(E_ERROR_TYPE.INCORRECT_STRINGIFY_OPERATOR_USAGE);

                desc.mValue.add(currToken);
            }
        }

        if (desc.mValue.isEmpty())
            desc.mValue.add(new TToken(E_TOKEN_TYPE.NUMBER, "1", mpLexer.GetCurrLineIndex()));

        _expect(E_TOKEN_TYPE.NEWLINE, currToken.mType());
    }

    private void _removeMacroDefinition(String macroName) {
        if (_shouldTokenBeSkipped())
            return;

        TMacroDesc macro = _findMacro(macroName);
        if (macro == null) {
            _error(E_ERROR_TYPE.UNDEFINED_MACRO);
            return;
        }

        mSymTable.remove(macro);

        TToken currToken = mpLexer.GetNextToken();
        _expect(E_TOKEN_TYPE.NEWLINE, currToken.mType());
    }

    private List<TToken> _expandMacroDefinition(TMacroDesc macroDesc, TToken idToken,
            Supplier<TToken> getNextTokenCallback) {
        // Expand object like macro with simple replacement.
        if (macroDesc.mArgsNames.isEmpty()) {
            // If an argument is stringized or concatenated, the prescan does not occur.
            if (mpLexer.PeekNextToken().mType() == E_TOKEN_TYPE.CONCAT_OP)
                return List.of(new TToken(E_TOKEN_TYPE.BLOB, macroDesc.mName)); // BLOB prevents an infinite loop.

            if (macroDesc.mName.equals(BuiltInDefines.get(0))) // __LINE__
                return List.of(new TToken(E_TOKEN_TYPE.BLOB, Long.toString(idToken.mLineId())));
            if (macroDesc.mName.equals(BuiltInDefines.get(1))) // __VA_ARGS__
                return List.of(new TToken(E_TOKEN_TYPE.BLOB, idToken.mRawView()));

            return new ArrayList<>(macroDesc.mValue);
        }

        mContextStack.add(macroDesc.mName);

        // Function like macro's case.
        TToken currToken = TrySkipWhitespaceTokensSequence(getNextTokenCallback, getNextTokenCallback.get());

        if (currToken.mType() != E_TOKEN_TYPE.OPEN_BRACKET) // Function like macro without brackets is not expanded.
            return List.of(new TToken(E_TOKEN_TYPE.BLOB, macroDesc.mName), currToken);

        List<List<TToken>> processingTokens = new ArrayList<>();
        int currNestingLevel = 0;

        // Read all arguments values.
        while (true) {
            List<TToken> currArgTokens = new ArrayList<>();

            boolean hasAnySpace = false;
            while ((currToken = getNextTokenCallback.get()).mType() == E_TOKEN_TYPE.SPACE) // Skip space tokens.
                hasAnySpace = true;

            if (currToken.mType() == E_TOKEN_TYPE.CLOSE_BRACKET || currToken.mType() == E_TOKEN_TYPE.COMMA) {
                if (!hasAnySpace)
                    break; // There should be at least one space for empty argument.
                currArgTokens.add(new TToken(E_TOKEN_TYPE.SPACE, " "));
            } else {
                currArgTokens.add(currToken);
            }

            if (currToken.mType() != E_TOKEN_TYPE.CLOSE_BRACKET) {
                if (currToken.mType() == E_TOKEN_TYPE.OPEN_BRACKET)
                    ++currNestingLevel;

                currToken = TrySkipWhitespaceTokensSequence(getNextTokenCallback, getNextTokenCallback.get());

                while (currToken.mType() != E_TOKEN_TYPE.END && (currNestingLevel != 0
                        || (currToken.mType() != E_TOKEN_TYPE.COMMA && currToken.mType() != E_TOKEN_TYPE.NEWLINE
                                && currToken.mType() != E_TOKEN_TYPE.CLOSE_BRACKET))) {
                    if (currToken.mType() == E_TOKEN_TYPE.OPEN_BRACKET)
                        ++currNestingLevel;
                    else if (currToken.mType() == E_TOKEN_TYPE.CLOSE_BRACKET)
                        --currNestingLevel;

                    currArgTokens.add(currToken);
                    currToken = getNextTokenCallback.get();
                }

                if (currToken.mType() != E_TOKEN_TYPE.COMMA && currToken.mType() != E_TOKEN_TYPE.CLOSE_BRACKET)
                    _expect(E_TOKEN_TYPE.COMMA, currToken.mType());
            }

            processingTokens.add(currArgTokens);

            if (currToken.mType() == E_TOKEN_TYPE.CLOSE_BRACKET || currToken.mType() == E_TOKEN_TYPE.END)
                break;
        }

        List<String> argsList = macroDesc.mArgsNames;
        if (macroDesc.mVariadic ? processingTokens.size() + 1 < argsList.size()
                : processingTokens.size() != argsList.size())
            _error(E_ERROR_TYPE.INCONSISTENT_MACRO_ARITY);

        // Execute macro's expansion.
        List<TToken> replacementList = new ArrayList<>(macroDesc.mValue);
        List<TToken> currExpandedArgTokens = List.of();

        for (int currArgIndex = 0; currArgIndex < Math.min(processingTokens.size(), argsList.size()); ++currArgIndex) {
            boolean variadics = macroDesc.mVariadic && currArgIndex == argsList.size() - 1;
            String currArgName = argsList.get(currArgIndex);

            StringBuilder replacement = new StringBuilder(ToString(processingTokens.get(currArgIndex)));
            if (variadics)
                for (int i = currArgIndex + 1; i < processingTokens.size(); ++i)
                    replacement.append(",").append(ToString(processingTokens.get(i)));
            String replacementValue = replacement.toString();

            for (int currTokenIndex = 0; currTokenIndex < replacementList.size(); ++currTokenIndex) {
                TToken token = replacementList.get(currTokenIndex);

                if (token.mType() != E_TOKEN_TYPE.IDENTIFIER || !token.mRawView().equals(currArgName))
                    continue;

                // Check whether argument is used as an operand of token-pasting or stringification operators.
                boolean isTokenPastingOperand =
                        _isConcatOperator(replacementList, currTokenIndex + 1, 1)
                                || _isConcatOperator(replacementList, currTokenIndex - 1, -1);
                boolean isStringifyOperand = currTokenIndex > 0
                        && replacementList.get(currTokenIndex - 1).mType() == E_TOKEN_TYPE.STRINGIZE_OP;

                if (isTokenPastingOperand || isStringifyOperand) {
                    replacementList.set(currTokenIndex, token.withRawView(replacementValue));
                    continue;
                }

                // An argument with an empty value reuses the previous expansion.
                if (!replacementValue.isEmpty())
                    currExpandedArgTokens = _expandArg(_tokensReader(processingTokens.get(currArgIndex)));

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

        replacementList.add(new TToken(E_TOKEN_TYPE.REJECT_MACRO, macroDesc.mName));
        return replacementList;
    }

    // Whether the first non-space token, looking from index in the direction of step, is ##.
    private static boolean _isConcatOperator(List<TToken> tokens, int index, int step) {
        for (int i = index; i >= 0 && i < tokens.size(); i += step)
            if (tokens.get(i).mType() != E_TOKEN_TYPE.SPACE)
                return tokens.get(i).mType() == E_TOKEN_TYPE.CONCAT_OP;
        return false;
    }

    private List<TToken> _expandArg(Supplier<TToken> getNextTokenCallback) {
        List<TToken> outputSequence = new ArrayList<>();

        TToken currToken;

        while ((currToken = getNextTokenCallback.get()).mType() != E_TOKEN_TYPE.END) {
            switch (currToken.mType()) {
                case IDENTIFIER -> { // Try to expand some macro here.
                    TMacroDesc macro = _findMacro(currToken.mRawView());

                    if (macro != null && !mContextStack.contains(currToken.mRawView()))
                        outputSequence.addAll(0, _expandMacroDefinition(macro, currToken, getNextTokenCallback));
                    else
                        outputSequence.add(currToken);
                }
                case REJECT_MACRO -> mContextStack.removeIf(currToken.mRawView()::equals);
                case CONCAT_OP -> {}
                case STRINGIZE_OP -> {
                    if (mContextStack.isEmpty()) {
                        _error(E_ERROR_TYPE.INCORRECT_OPERATION_USAGE);
                        continue;
                    }

                    String raw = "\"" + mpLexer.GetNextToken().mRawView() + "\"";
                    outputSequence.add(new TToken(E_TOKEN_TYPE.BLOB, raw, currToken.mLineId(), currToken.mPos()));
                }
                default -> {
                    if (currToken.mType() != E_TOKEN_TYPE.COMMENTARY || !mSkipCommentsTokens)
                        outputSequence.add(currToken);
                }
            }
        }

        assert !outputSequence.isEmpty();

        return outputSequence;
    }

    private void _expect(E_TOKEN_TYPE expectedType, E_TOKEN_TYPE actualType) {
        if (expectedType != actualType)
            _error(E_ERROR_TYPE.UNEXPECTED_TOKEN);
    }

    private void _processInclusion() {
        if (_shouldTokenBeSkipped())
            return;

        TToken currToken = _nextSignificantToken();

        if (currToken.mType() != E_TOKEN_TYPE.LESS && currToken.mType() != E_TOKEN_TYPE.QUOTES) {
            while (mpLexer.GetNextToken().mType() == E_TOKEN_TYPE.NEWLINE) {} // Skip to end of current line.

            _error(E_ERROR_TYPE.INVALID_INCLUDE_DIRECTIVE);
            return;
        }

        boolean isSystemPathInclusion = currToken.mType() == E_TOKEN_TYPE.LESS;

        StringBuilder path = new StringBuilder();

        while (true) {
            currToken = mpLexer.GetNextToken();
            if (currToken.mType() == E_TOKEN_TYPE.QUOTES || currToken.mType() == E_TOKEN_TYPE.GREATER)
                break;

            if (currToken.mType() == E_TOKEN_TYPE.NEWLINE || currToken.mType() == E_TOKEN_TYPE.END) {
                _error(E_ERROR_TYPE.UNEXPECTED_END_OF_INCLUDE_PATH);
                break;
            }

            path.append(currToken.mRawView());
        }

        currToken = _nextSignificantToken();

        if (currToken.mType() != E_TOKEN_TYPE.NEWLINE && currToken.mType() != E_TOKEN_TYPE.END)
            _error(E_ERROR_TYPE.UNEXPECTED_TOKEN);

        if (mOnIncludeCallback != null)
            mpLexer.PushStream(mOnIncludeCallback.apply(path.toString(), isSystemPathInclusion));
    }

    private boolean _isParentBlockActive() {
        TIfStackEntry top = mConditionalBlocksStack.peek();
        return top == null || (top.mIsParentBlockActive && !top.mShouldBeSkipped);
    }

    private TIfStackEntry _processIfConditional() {
        TToken currToken = mpLexer.GetNextToken();
        _expect(E_TOKEN_TYPE.SPACE, currToken.mType());

        List<TToken> expressionTokens = new ArrayList<>();

        while ((currToken = mpLexer.GetNextToken()).mType() != E_TOKEN_TYPE.NEWLINE
                && currToken.mType() != E_TOKEN_TYPE.END) {
            if (currToken.mType() != E_TOKEN_TYPE.SPACE)
                expressionTokens.add(currToken);
        }

        _expect(E_TOKEN_TYPE.NEWLINE, currToken.mType());

        // The parent state is used to inherit disabled state for nested blocks.
        return new TIfStackEntry(_evaluateExpression(expressionTokens) == 0, _isParentBlockActive());
    }

    private String _readConditionalMacroName() {
        TToken currToken = mpLexer.GetNextToken();
        _expect(E_TOKEN_TYPE.SPACE, currToken.mType());

        currToken = mpLexer.GetNextToken();
        _expect(E_TOKEN_TYPE.IDENTIFIER, currToken.mType());

        String macroIdentifier = currToken.mRawView();

        currToken = _nextSignificantToken();
        _expect(E_TOKEN_TYPE.NEWLINE, currToken.mType());

        return macroIdentifier;
    }

    private TIfStackEntry _processIfdefConditional() {
        boolean skip = _findMacro(_readConditionalMacroName()) == null;
        return new TIfStackEntry(skip, _isParentBlockActive());
    }

    private TIfStackEntry _processIfndefConditional() {
        boolean skip = _findMacro(_readConditionalMacroName()) != null;
        return new TIfStackEntry(skip, _isParentBlockActive());
    }

    private void _processElseConditional(TIfStackEntry currStackEntry) {
        if (currStackEntry.mHasElseBeenFound) {
            _error(E_ERROR_TYPE.ANOTHER_ELSE_BLOCK_FOUND);
            return;
        }

        currStackEntry.mShouldBeSkipped = currStackEntry.mHasIfBlockBeenEntered || !currStackEntry.mShouldBeSkipped;
        currStackEntry.mHasElseBeenFound = true;
    }

    private void _processElifConditional(TIfStackEntry currStackEntry) {
        if (currStackEntry.mHasElseBeenFound) {
            _error(E_ERROR_TYPE.ELIF_BLOCK_AFTER_ELSE_FOUND);
            return;
        }

        TToken currToken = mpLexer.GetNextToken();
        _expect(E_TOKEN_TYPE.SPACE, currToken.mType());

        List<TToken> expressionTokens = new ArrayList<>();

        while ((currToken = mpLexer.GetNextToken()).mType() != E_TOKEN_TYPE.NEWLINE
                && currToken.mType() != E_TOKEN_TYPE.END)
            expressionTokens.add(currToken);

        _expect(E_TOKEN_TYPE.NEWLINE, currToken.mType());

        currStackEntry.mShouldBeSkipped =
                currStackEntry.mHasIfBlockBeenEntered || _evaluateExpression(expressionTokens) == 0;

        if (!currStackEntry.mShouldBeSkipped)
            currStackEntry.mHasIfBlockBeenEntered = true;
    }

    private int _evaluateExpression(Collection<TToken> exprTokens) {
        if (++_expressionDepth > MAX_EXPRESSION_DEPTH)
            throw new OeException("Preprocessor expression is nested too deeply");

        int result = new ExpressionEvaluator(exprTokens).evalOrExpr();
        _expressionDepth--;
        return result;
    }

    private boolean _shouldTokenBeSkipped() {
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
            tokens.addLast(new TToken(E_TOKEN_TYPE.END));
        }

        private E_TOKEN_TYPE frontType() {
            return front().mType();
        }

        private TToken front() {
            TToken token = tokens.peekFirst();
            return token != null ? token : new TToken(E_TOKEN_TYPE.END);
        }

        private void erase() {
            tokens.pollFirst();
        }

        private void skipSpaces() {
            while (frontType() == E_TOKEN_TYPE.SPACE)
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
                        _expect(E_TOKEN_TYPE.OPEN_BRACKET, frontType());

                        erase();
                        skipSpaces();
                        _expect(E_TOKEN_TYPE.IDENTIFIER, frontType());

                        TToken identifierToken = front();

                        erase();
                        skipSpaces();
                        _expect(E_TOKEN_TYPE.CLOSE_BRACKET, frontType());

                        return _findMacro(identifierToken.mRawView()) != null ? 1 : 0;
                    }

                    erase();

                    // Try to expand macro's value.
                    TMacroDesc macro = _findMacro(currToken.mRawView());
                    if (macro == null)
                        return atoi(currToken.mRawView());

                    if (macro.mArgsNames.isEmpty())
                        return _evaluateExpression(macro.mValue); // Simple macro replacement.

                    // Macro function call so we should firstly expand that one.
                    return _evaluateExpression(_expandMacroDefinition(macro, currToken, _tokensReader(tokens)));
                }
                case NUMBER -> {
                    erase();
                    return stoi(currToken.mRawView());
                }
                case OPEN_BRACKET -> {
                    erase();
                    return _evaluateExpression(tokens);
                }
                default -> {
                    return 0;
                }
            }
        }

        private int evalUnary() {
            skipSpaces();

            boolean resultApply = false;
            while (frontType() == E_TOKEN_TYPE.NOT || frontType() == E_TOKEN_TYPE.MINUS) {
                if (frontType() == E_TOKEN_TYPE.MINUS)
                    _error(E_ERROR_TYPE.INCORRECT_OPERATION_USAGE); // Unary minus is not supported.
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

            while (frontType() == E_TOKEN_TYPE.STAR || frontType() == E_TOKEN_TYPE.SLASH) {
                boolean isMultiplication = frontType() == E_TOKEN_TYPE.STAR;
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

            while (frontType() == E_TOKEN_TYPE.PLUS || frontType() == E_TOKEN_TYPE.MINUS) {
                boolean isAddition = frontType() == E_TOKEN_TYPE.PLUS;
                erase();
                result = isAddition ? result + evalMultiplication() : result - evalMultiplication();
            }

            return result;
        }

        private int evalComparison() {
            int result = evalAddition();

            while (true) {
                E_TOKEN_TYPE type = frontType();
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

            while (frontType() == E_TOKEN_TYPE.EQ || frontType() == E_TOKEN_TYPE.NE) {
                boolean isEquality = frontType() == E_TOKEN_TYPE.EQ;
                erase();
                result = (result == evalComparison()) == isEquality ? 1 : 0;
            }

            return result;
        }

        private int evalAndExpr() {
            int result = evalEquality();

            skipSpaces();

            while (frontType() == E_TOKEN_TYPE.AND) {
                erase();
                result = result != 0 && evalEquality() != 0 ? 1 : 0;
            }

            return result;
        }

        private int evalOrExpr() {
            int result = evalAndExpr();

            while (frontType() == E_TOKEN_TYPE.OR) {
                erase();
                result = result != 0 || evalAndExpr() != 0 ? 1 : 0;
            }

            return result;
        }
    }
}
