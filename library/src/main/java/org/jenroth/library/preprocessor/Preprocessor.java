package org.jenroth.library.preprocessor;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.UTF_8;

import java.util.List;
import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.preprocessor.tcpp.E_ERROR_TYPE;
import org.jenroth.library.preprocessor.tcpp.E_TOKEN_TYPE;
import org.jenroth.library.preprocessor.tcpp.IInputStream;
import org.jenroth.library.preprocessor.tcpp.Lexer;
import org.jenroth.library.preprocessor.tcpp.StringInputStream;
import org.jenroth.library.preprocessor.tcpp.TErrorInfo;
import org.jenroth.library.preprocessor.tcpp.TToken;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Format;

/**
 * GLSL preprocessor on top of tcpp.
 */
public final class Preprocessor {
    private Preprocessor() {}

    public static Blob preprocess(Blob source, FileSystem pwd) {
        return preprocess(source, pwd, "");
    }

    public static Blob preprocess(Blob source, FileSystem pwd, String preamble) {
        return preprocess(source, pwd, preamble, List.of());
    }

    /**
     * Preprocesses source code, handling {@code #include} and {@code #define} directives.
     *
     * @param source                        The source code to preprocess.
     * @param pwd                           {@code FileSystem} for resolving includes (relative to its root).
     * @param preamble                      Preamble prepended before preprocessing (e.g., {@code #define GL_ES\n}).
     * @param passthroughDirectives         Directives that should pass through unchanged (e.g.,
     *                                      {@code ["version", "extension"]}).
     * @return                              Preprocessed source code as a {@code Blob}.
     * @throws OeException                  On preprocessing errors.
     */
    public static Blob preprocess(Blob source, FileSystem pwd, String preamble, List<String> passthroughDirectives) {
        // tcpp works on bytes, so everything is carried through as ISO-8859-1.
        String sourceStr = toLatin1(preamble.getBytes(UTF_8)) + toLatin1(source.toByteArray());

        Lexer lexer = new Lexer(new StringInputStream(sourceStr));

        String[] errorMessage = {""};

        var config = new org.jenroth.library.preprocessor.tcpp.Preprocessor.TPreprocessorConfigInfo(
                (TErrorInfo errorInfo) -> errorMessage[0] = Format.format("{}:{}: {}", source.displayPath(),
                        errorInfo.mLine(), E_ERROR_TYPE.ErrorTypeToString(errorInfo.mType())),
                (rawPath, isSystemInclude) -> {
                    String path = new String(rawPath.getBytes(ISO_8859_1), UTF_8);
                    if (!pwd.exists(path)) {
                        errorMessage[0] = Format.format("{}: include file '{}' not found", source.displayPath(), path);
                        return (IInputStream) new StringInputStream(""); // Return empty stream.
                    }
                    return new StringInputStream(toLatin1(pwd.read(path).toByteArray()));
                },
                false);

        var preprocessor = new org.jenroth.library.preprocessor.tcpp.Preprocessor(lexer, config);

        // Register handlers for directives that should pass through unchanged.
        for (String directive : passthroughDirectives) {
            String directiveStr = toLatin1(directive.getBytes(UTF_8));
            preprocessor.AddCustomDirectiveHandler(directiveStr, (pp, lex) -> {
                StringBuilder result = new StringBuilder("#").append(directiveStr);
                TToken token;
                while ((token = lex.GetNextToken()).mType() != E_TOKEN_TYPE.NEWLINE
                        && token.mType() != E_TOKEN_TYPE.END)
                    result.append(token.mRawView());
                result.append('\n');
                return new TToken(E_TOKEN_TYPE.BLOB, result.toString(), lex.GetCurrLineIndex(), 0);
            });
        }

        List<TToken> tokens = preprocessor.Process();
        if (!errorMessage[0].isEmpty())
            throw new OeException("{}", errorMessage[0]);

        String result = org.jenroth.library.preprocessor.tcpp.Preprocessor.ToString(tokens);
        return Blob.copy(result.getBytes(ISO_8859_1)).withDisplayPath(source.displayPath());
    }

    private static String toLatin1(byte[] bytes) {
        return new String(bytes, ISO_8859_1);
    }
}
