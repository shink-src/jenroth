package org.jenroth.library.serialization;

import java.math.BigInteger;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jenroth.utility.string.Format;

/**
 * Lexical serialization of the built-in types. {@code unsigned short} and {@code unsigned int} values are widened to
 * {@code int} and {@code long}, and {@code unsigned long long} values are kept as bits in a {@code long}.
 */
public final class CommonSerialization {
    private static final Pattern SIGNED_PATTERN = Pattern.compile("-?[0-9]+");
    private static final Pattern UNSIGNED_PATTERN = Pattern.compile("[0-9]+");
    private static final Pattern NUMBER_PATTERN =
            Pattern.compile("-?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]+)?");
    private static final Pattern INF_NAN_PATTERN = Pattern.compile("(-?)(?:(inf(?:inity)?)|nan(?:\\([0-9a-z_]*\\))?)");

    public static final StringSerializer<Boolean> BOOL = StringSerializer.of("bool",
            value -> value ? "true" : "false",
            string -> switch (string) {
                case "true", "1" -> Optional.of(true);
                case "false", "0" -> Optional.of(false);
                default -> Optional.empty();
            });

    public static final StringSerializer<String> STRING =
            StringSerializer.of("std::string", value -> value, Optional::of);

    public static final StringSerializer<Short> SHORT = integral("short", Short.MIN_VALUE, Short.MAX_VALUE, true,
            value -> Short.toString(value), BigInteger::shortValue);

    public static final StringSerializer<Integer> UNSIGNED_SHORT = integral("unsigned short", 0, 0xFFFF, false,
            value -> Integer.toString(value), BigInteger::intValue);

    public static final StringSerializer<Integer> INT = integral("int", Integer.MIN_VALUE, Integer.MAX_VALUE, true,
            value -> Integer.toString(value), BigInteger::intValue);

    public static final StringSerializer<Long> UNSIGNED_INT = integral("unsigned int", 0, 0xFFFFFFFFL, false,
            value -> Long.toString(value), BigInteger::longValue);

    public static final StringSerializer<Long> LONG_LONG = integral("long long", Long.MIN_VALUE, Long.MAX_VALUE, true,
            value -> Long.toString(value), BigInteger::longValue);

    public static final StringSerializer<Long> UNSIGNED_LONG_LONG = integral("unsigned long long",
            BigInteger.ZERO, BigInteger.ONE.shiftLeft(64).subtract(BigInteger.ONE), false,
            Long::toUnsignedString, BigInteger::longValue);

    public static final StringSerializer<Float> FLOAT = floating("float",
            value -> formatFloating(value, Float.floatToRawIntBits(value) < 0),
            Float::parseFloat, Float.NaN, Float.POSITIVE_INFINITY, value -> -value);

    public static final StringSerializer<Double> DOUBLE = floating("double",
            value -> formatFloating(value, Double.doubleToRawLongBits(value) < 0),
            Double::parseDouble, Double.NaN, Double.POSITIVE_INFINITY, value -> -value);

    private CommonSerialization() {}

    private static String formatFloating(Object value, boolean negative) {
        String result = Format.format("{}", value);
        return negative && result.equals("nan") ? "-nan" : result;
    }

    private static <T> StringSerializer<T> integral(String typeName, long min, long max, boolean isSigned,
                                                    Function<T, String> serialize,
                                                    Function<BigInteger, T> convert) {
        return integral(typeName, BigInteger.valueOf(min), BigInteger.valueOf(max), isSigned, serialize, convert);
    }

    private static <T> StringSerializer<T> integral(String typeName, BigInteger min, BigInteger max, boolean isSigned,
                                                    Function<T, String> serialize,
                                                    Function<BigInteger, T> convert) {
        Pattern pattern = isSigned ? SIGNED_PATTERN : UNSIGNED_PATTERN;

        return new StringSerializer<>() {
            @Override
            public Optional<String> trySerialize(T value) {
                return Optional.of(serialize.apply(value));
            }

            @Override
            public String serialize(T value) {
                return serialize.apply(value);
            }

            @Override
            public Optional<T> tryDeserialize(String string) {
                if (!pattern.matcher(string).matches())
                    return Optional.empty();
                BigInteger result = new BigInteger(string);
                if (result.compareTo(min) < 0 || result.compareTo(max) > 0)
                    return Optional.empty();
                return Optional.of(convert.apply(result));
            }

            @Override
            public T deserialize(String string) {
                Matcher matcher = pattern.matcher(string);
                if (!matcher.lookingAt())
                    throw SerializationExceptions.notANumberError(string);
                BigInteger result = new BigInteger(matcher.group());
                if (result.compareTo(min) < 0 || result.compareTo(max) > 0)
                    throw SerializationExceptions.outOfRangeError(string, typeName);
                if (matcher.end() != string.length())
                    throw SerializationExceptions.notANumberError(string);
                return convert.apply(result);
            }

            @Override
            public String typeName() {
                return typeName;
            }
        };
    }

    private static <T> StringSerializer<T> floating(String typeName, Function<T, String> serialize,
                                                    Function<String, T> parse, T nan, T infinity,
                                                    Function<T, T> negate) {
        return new StringSerializer<>() {
            @Override
            public Optional<String> trySerialize(T value) {
                return Optional.of(serialize.apply(value));
            }

            @Override
            public String serialize(T value) {
                return serialize.apply(value);
            }

            @Override
            public Optional<T> tryDeserialize(String string) {
                if (NUMBER_PATTERN.matcher(string).matches())
                    return Optional.of(parse.apply(string));

                Matcher special = INF_NAN_PATTERN.matcher(string.toLowerCase(Locale.ROOT));
                if (!special.matches())
                    return Optional.empty();
                T result = special.group(2) != null ? infinity : nan;
                return Optional.of(special.group(1).isEmpty() ? result : negate.apply(result));
            }

            @Override
            public T deserialize(String string) {
                return tryDeserialize(string).orElseThrow(() -> SerializationExceptions.notANumberError(string));
            }

            @Override
            public String typeName() {
                return typeName;
            }
        };
    }
}
