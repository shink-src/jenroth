package org.jenroth.utility.string;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * The subset of {@code fmt::format} and {@code fmt::sprintf} that the engine uses, with the same output.
 */
public final class Format {
    /** A type with its own {@code fmt::formatter}, which receives the format spec as written. */
    public interface Custom {
        /**
         * @param spec                      Text after the colon of the replacement field, empty if there is none.
         * @return                          Formatted value.
         * @throws IllegalArgumentException If the spec isn't supported.
         */
        String formatSpec(String spec);
    }

    /**
     * @param format                        {@code fmt} format string, e.g. {@code "{} of {:02}"}.
     * @param args                          Arguments.
     * @return                              Formatted string.
     * @throws IllegalArgumentException     If the format string is malformed or an argument is missing.
     */
    public static String format(String format, Object... args) {
        StringBuilder result = new StringBuilder(format.length() + 16);
        int nextIndex = 0;
        for (int i = 0; i < format.length(); i++) {
            char c = format.charAt(i);
            if (c == '{') {
                if (i + 1 < format.length() && format.charAt(i + 1) == '{') {
                    result.append('{');
                    i++;
                    continue;
                }
                int end = format.indexOf('}', i + 1);
                if (end < 0)
                    throw new IllegalArgumentException("Unterminated replacement field in '" + format + "'");
                String field = format.substring(i + 1, end);
                int colon = field.indexOf(':');
                String id = colon < 0 ? field : field.substring(0, colon);
                String spec = colon < 0 ? "" : field.substring(colon + 1);
                int index = id.isEmpty() ? nextIndex++ : Integer.parseInt(id);
                if (index < 0 || index >= args.length)
                    throw new IllegalArgumentException("Argument " + index + " is missing for '" + format + "'");
                if (args[index] instanceof Custom custom) {
                    result.append(custom.formatSpec(spec));
                } else {
                    appendValue(result, args[index], Spec.parse(spec, format));
                }
                i = end;
            } else if (c == '}') {
                if (i + 1 < format.length() && format.charAt(i + 1) == '}') {
                    result.append('}');
                    i++;
                    continue;
                }
                throw new IllegalArgumentException("Unmatched '}' in '" + format + "'");
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    /**
     * {@code fmt::sprintf}, used for the format strings that come from game data. Extra arguments are ignored.
     *
     * @param format                        {@code printf} format string.
     * @param args                          Arguments.
     * @return                              Formatted string.
     * @throws IllegalArgumentException     If the format string is malformed or an argument is missing.
     */
    public static String sprintf(String format, Object... args) {
        StringBuilder result = new StringBuilder(format.length() + 16);
        int nextIndex = 0;
        int i = 0;
        while (i < format.length()) {
            char c = format.charAt(i++);
            if (c != '%') {
                result.append(c);
                continue;
            }
            if (i < format.length() && format.charAt(i) == '%') {
                result.append('%');
                i++;
                continue;
            }

            Spec spec = new Spec();
            spec.align = '>';
            for (; i < format.length(); i++) {
                char flag = format.charAt(i);
                if (flag == '-') {
                    spec.align = '<';
                } else if (flag == '+' || flag == ' ') {
                    if (spec.sign != '+')
                        spec.sign = flag;
                } else if (flag == '0') {
                    spec.zero = true;
                } else if (flag == '#') {
                    spec.alternate = true;
                } else {
                    break;
                }
            }
            while (i < format.length() && Ascii.isDigit(format.charAt(i)))
                spec.width = spec.width * 10 + format.charAt(i++) - '0';
            if (i < format.length() && format.charAt(i) == '.') {
                i++;
                spec.precision = 0;
                while (i < format.length() && Ascii.isDigit(format.charAt(i)))
                    spec.precision = spec.precision * 10 + format.charAt(i++) - '0';
            }
            while (i < format.length() && "hljztL".indexOf(format.charAt(i)) >= 0)
                i++; // Length modifiers don't matter, arguments carry their type.
            if (i >= format.length())
                throw new IllegalArgumentException("Incomplete conversion in '" + format + "'");
            char conversion = format.charAt(i++);
            if (nextIndex >= args.length)
                throw new IllegalArgumentException("Not enough arguments for '" + format + "'");
            Object arg = args[nextIndex++];

            switch (conversion) {
                case 'd', 'i', 'u' -> spec.type = 'd';
                case 's' -> spec.type = 0;
                case 'c' -> {
                    spec.type = 0;
                    if (arg instanceof Number number)
                        arg = String.valueOf((char) number.intValue());
                }
                case 'x', 'X', 'o', 'f', 'F', 'e', 'E', 'g', 'G' -> spec.type = conversion;
                default -> throw new IllegalArgumentException("Unsupported conversion '%" + conversion + "'");
            }
            spec.unsigned = "uxXo".indexOf(conversion) >= 0;
            if ((arg instanceof Byte || arg instanceof Short || arg instanceof Integer || arg instanceof Long)
                    && ((Number) arg).longValue() == 0)
                spec.alternate = false;
            appendValue(result, arg, spec);
        }
        return result.toString();
    }

    private static final class Spec {
        char fill = ' ';
        char align = 0;
        char sign = '-';
        boolean alternate = false;
        boolean zero = false;
        boolean unsigned = false;
        int width = 0;
        int precision = -1;
        char type = 0;

        static Spec parse(String spec, String format) {
            Spec result = new Spec();
            if (spec.equals(":"))
                return result; // "{::}" is the color tag spec, such values print through toString.
            int i = 0;
            int n = spec.length();
            if (n >= 2 && isAlign(spec.charAt(1))) {
                result.fill = spec.charAt(0);
                result.align = spec.charAt(1);
                i = 2;
            } else if (n >= 1 && isAlign(spec.charAt(0))) {
                result.align = spec.charAt(0);
                i = 1;
            }
            if (i < n && (spec.charAt(i) == '+' || spec.charAt(i) == '-' || spec.charAt(i) == ' '))
                result.sign = spec.charAt(i++);
            if (i < n && spec.charAt(i) == '#') {
                result.alternate = true;
                i++;
            }
            if (i < n && spec.charAt(i) == '0') {
                result.zero = result.align == 0; // An explicit alignment wins over zero padding.
                i++;
            }
            while (i < n && Ascii.isDigit(spec.charAt(i)))
                result.width = result.width * 10 + spec.charAt(i++) - '0';
            if (i < n && spec.charAt(i) == '.') {
                i++;
                result.precision = 0;
                while (i < n && Ascii.isDigit(spec.charAt(i)))
                    result.precision = result.precision * 10 + spec.charAt(i++) - '0';
            }
            if (i < n)
                result.type = spec.charAt(i++);
            if (i != n || (result.type != 0 && "bcdeEfFgGosxX".indexOf(result.type) < 0))
                throw new IllegalArgumentException("Invalid format specifier '" + spec + "' in '" + format + "'");
            return result;
        }

        private static boolean isAlign(char c) {
            return c == '<' || c == '>' || c == '^';
        }
    }

    private static void appendValue(StringBuilder out, Object value, Spec spec) {
        if (value instanceof Boolean flag && spec.type != 0 && spec.type != 's')
            value = flag ? 1 : 0;

        boolean numeric = false;
        boolean finite = true;
        boolean zero = spec.zero;
        String prefix = ""; // Sign and base prefix, zero padding goes after it.
        String body;
        if (value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long
                || (value instanceof Character && "dxXob".indexOf(spec.type) >= 0)) {
            long number = value instanceof Character ch ? ch : ((Number) value).longValue();
            if (spec.type == 'c') {
                body = String.valueOf((char) number);
            } else {
                numeric = true;
                if (spec.unsigned && number < 0 && !(value instanceof Long))
                    number &= 0xFFFFFFFFL;
                boolean negative = number < 0 && !spec.unsigned;
                if (negative) {
                    prefix = "-";
                } else if (spec.sign != '-') {
                    prefix = String.valueOf(spec.sign);
                }
                long magnitude = negative ? -number : number;
                body = switch (spec.type) {
                    case 'x' -> Long.toUnsignedString(magnitude, 16);
                    case 'X' -> Long.toUnsignedString(magnitude, 16).toUpperCase(Locale.ROOT);
                    case 'o' -> Long.toUnsignedString(magnitude, 8);
                    case 'b' -> Long.toUnsignedString(magnitude, 2);
                    case 'f', 'F', 'e', 'E', 'g', 'G' -> formatFloating(magnitude, false, spec);
                    default -> Long.toUnsignedString(magnitude);
                };
                if (spec.precision >= 0 && "fFeEgG".indexOf(spec.type) < 0) {
                    body = "0".repeat(Math.max(0, spec.precision - body.length())) + body;
                    zero = false; // Precision is the minimal number of digits and overrides zero padding.
                }
                if (spec.alternate) {
                    prefix += switch (spec.type) {
                        case 'x' -> "0x";
                        case 'X' -> "0X";
                        case 'b' -> "0b";
                        case 'o' -> magnitude != 0 && !body.startsWith("0") ? "0" : "";
                        default -> "";
                    };
                }
            }
        } else if (value instanceof Float || value instanceof Double) {
            double number = ((Number) value).doubleValue();
            numeric = true;
            finite = Double.isFinite(number);
            if (Double.doubleToRawLongBits(number) < 0) {
                prefix = "-";
            } else if (spec.sign != '-') {
                prefix = String.valueOf(spec.sign);
            }
            body = formatFloating(Math.abs(number), value instanceof Float, spec);
        } else {
            body = String.valueOf(value);
            if (spec.precision >= 0 && spec.precision < body.codePointCount(0, body.length()))
                body = body.substring(0, body.offsetByCodePoints(0, spec.precision));
        }

        int length = prefix.length() + body.codePointCount(0, body.length());
        int padding = Math.max(0, spec.width - length);
        if (zero && numeric && finite && spec.align != '<') {
            out.append(prefix);
            out.repeat('0', padding);
            out.append(body);
            return;
        }

        // Non-finite values are left aligned by default, and zero padding them pads with spaces on the left.
        char align = spec.align != 0 ? spec.align : (zero || (numeric && finite) ? '>' : '<');
        int left = switch (align) {
            case '<' -> 0;
            case '^' -> padding / 2;
            default -> padding;
        };
        out.repeat(spec.fill, left);
        out.append(prefix).append(body);
        out.repeat(spec.fill, padding - left);
    }

    private static String formatFloating(double value, boolean isFloat, Spec spec) {
        int precision = spec.precision < 0 ? 6 : spec.precision;
        String result;
        if (Double.isNaN(value)) {
            result = "nan";
        } else if (Double.isInfinite(value)) {
            result = "inf";
        } else {
            result = switch (spec.type) {
                case 'f', 'F' -> new BigDecimal(value).setScale(precision, RoundingMode.HALF_EVEN).toPlainString();
                case 'e', 'E' -> formatExponential(value, precision);
                case 'g', 'G' -> formatGeneral(value, precision);
                default -> spec.precision >= 0 ? formatGeneral(value, spec.precision) : formatShortest(value, isFloat);
            };
        }
        return Ascii.isUpper(spec.type) ? Ascii.toUpper(result) : result;
    }

    /** The shortest round-trip representation as {@code fmt} prints it by default, e.g. {@code 1}, not {@code 1.0}. */
    private static String formatShortest(double value, boolean isFloat) {
        if (value == 0)
            return "0";
        BigDecimal decimal = new BigDecimal(isFloat ? Float.toString((float) value) : Double.toString(value))
                .stripTrailingZeros();
        int exponent = decimal.precision() - decimal.scale() - 1;
        if (exponent >= -4 && exponent < 16)
            return decimal.toPlainString();
        return formatScientific(decimal.unscaledValue().toString(), exponent);
    }

    /** {@code %e}. */
    private static String formatExponential(double value, int precision) {
        // BigDecimal rounds the exact binary value, as C++ does.
        BigDecimal rounded = new BigDecimal(value).round(new MathContext(precision + 1, RoundingMode.HALF_EVEN));
        int exponent = value == 0 ? 0 : rounded.precision() - rounded.scale() - 1;
        String digits = rounded.unscaledValue().toString();
        return formatScientific(digits + "0".repeat(precision + 1 - digits.length()), exponent);
    }

    /** {@code %g}. */
    private static String formatGeneral(double value, int precision) {
        precision = Math.max(1, precision);
        if (value == 0)
            return "0";
        BigDecimal rounded = new BigDecimal(value).round(new MathContext(precision, RoundingMode.HALF_EVEN))
                .stripTrailingZeros();
        int exponent = rounded.precision() - rounded.scale() - 1;
        if (exponent >= -4 && exponent < precision)
            return rounded.toPlainString();
        return formatScientific(rounded.unscaledValue().toString(), exponent);
    }

    private static String formatScientific(String digits, int exponent) {
        String mantissa = digits.length() == 1 ? digits : digits.charAt(0) + "." + digits.substring(1);
        int magnitude = Math.abs(exponent);
        return mantissa + (exponent < 0 ? "e-" : "e+") + (magnitude < 10 ? "0" : "") + magnitude;
    }

    private Format() {
    }
}
