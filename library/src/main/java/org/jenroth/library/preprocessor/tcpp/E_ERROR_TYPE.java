package org.jenroth.library.preprocessor.tcpp;

import org.jenroth.utility.IntEnum;

public enum E_ERROR_TYPE implements IntEnum {
    UNEXPECTED_TOKEN(0),
    UNBALANCED_ENDIF(1),
    INVALID_MACRO_DEFINITION(2),
    MACRO_ALREADY_DEFINED(3),
    INCONSISTENT_MACRO_ARITY(4),
    UNDEFINED_MACRO(5),
    INVALID_INCLUDE_DIRECTIVE(6),
    UNEXPECTED_END_OF_INCLUDE_PATH(7),
    ANOTHER_ELSE_BLOCK_FOUND(8),
    ELIF_BLOCK_AFTER_ELSE_FOUND(9),
    UNDEFINED_DIRECTIVE(10),
    INCORRECT_OPERATION_USAGE(11),
    INCORRECT_STRINGIFY_OPERATOR_USAGE(12);

    private final int _value;

    E_ERROR_TYPE(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }

    public static E_ERROR_TYPE of(int value) {
        return IntEnum.of(E_ERROR_TYPE.class, value);
    }

    public static String ErrorTypeToString(E_ERROR_TYPE errorType) {
        return switch (errorType) {
            case UNEXPECTED_TOKEN -> "Unexpected token";
            case UNBALANCED_ENDIF -> "Unbalanced endif";
            case INVALID_MACRO_DEFINITION -> "Invalid macro definition";
            case MACRO_ALREADY_DEFINED -> "The macro is already defined";
            case INCONSISTENT_MACRO_ARITY ->
                "Inconsistent number of arguments between definition and invocation of the macro";
            case UNDEFINED_MACRO -> "Undefined macro";
            case INVALID_INCLUDE_DIRECTIVE -> "Invalid #include directive";
            case UNEXPECTED_END_OF_INCLUDE_PATH -> "Unexpected end of include path";
            case ANOTHER_ELSE_BLOCK_FOUND -> "#else directive should be last one";
            case ELIF_BLOCK_AFTER_ELSE_FOUND -> "#elif found after #else block";
            case UNDEFINED_DIRECTIVE -> "Undefined directive";
            case INCORRECT_OPERATION_USAGE -> "Incorrect operation usage";
            case INCORRECT_STRINGIFY_OPERATOR_USAGE -> "Incorrect usage of stringification operation";
        };
    }
}
