package org.jenroth.library.json;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.NullNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Json values are Jackson {@link JsonNode}s. This class converts them from and to Java objects with the serializers
 * that are registered per class, and parses and writes json text the way nlohmann does.
 *
 * <p>Booleans, numbers and strings are registered out of the box. Lists and string-keyed maps can be converted to json
 * but have to be read with {@link JsonSerializers#list} and {@link JsonSerializers#map}, as their element types aren't
 * known at run time. Other types register their serializers in a static initializer. The class is initialized before
 * the serializer is looked up.
 */
public final class Json {
    private static final Map<Class<?>, JsonSerializer<?>> _serializers = new ConcurrentHashMap<>();
    private static final ObjectMapper _mapper =
            new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    static {
        put(Boolean.class, boolean.class, JsonSerializers.BOOL);
        put(Integer.class, int.class, JsonSerializers.INT);
        put(Long.class, long.class, JsonSerializers.LONG);
        put(Float.class, float.class, JsonSerializers.FLOAT);
        put(Double.class, double.class, JsonSerializers.DOUBLE);
        _serializers.put(BigInteger.class, JsonSerializers.UNSIGNED_LONG);
        _serializers.put(String.class, JsonSerializers.STRING);
    }

    private Json() {}

    private static <T> void put(Class<T> boxed, Class<T> primitive, JsonSerializer<T> serializer) {
        _serializers.put(boxed, serializer);
        _serializers.put(primitive, serializer);
    }

    /**
     * @param type                          Type to register the serializer for.
     * @param serializer                    Serializer, which must be the only one registered for {@code type}.
     */
    public static <T> void register(Class<T> type, JsonSerializer<T> serializer) {
        JsonSerializer<?> previous = _serializers.putIfAbsent(type, serializer);
        assert previous == null : "Json serializer for " + type.getName() + " is already registered";
    }

    /**
     * @return                              Serializer registered for {@code type}.
     * @throws OeException                  If there is none.
     */
    @SuppressWarnings("unchecked")
    public static <T> JsonSerializer<T> serializer(Class<T> type) {
        JsonSerializer<?> result = _serializers.get(type);
        if (result == null) {
            try {
                Class.forName(type.getName(), true, type.getClassLoader());
            } catch (ClassNotFoundException e) {
                throw new OeException(e, "Cannot initialize class {}", type.getName());
            }
            result = _serializers.get(type);
        }
        if (result == null)
            throw new OeException("No json serialization is registered for type {}", type.getName());
        return (JsonSerializer<T>) result;
    }

    /**
     * The port of {@code nlohmann::to_json}.
     *
     * @param value                         Value of a registered type, a list, a string-keyed map, a {@link JsonNode}
     *                                      or {@code null}.
     * @return                              Json value.
     */
    @SuppressWarnings("unchecked")
    public static <T> JsonNode toJson(T value) {
        if (value == null)
            return NullNode.getInstance();
        if (value instanceof JsonNode node)
            return node.deepCopy();
        if (value instanceof List<?> list) {
            ArrayNode result = JsonNodeFactory.instance.arrayNode(list.size());
            for (Object element : list)
                result.add(toJson(element));
            return result;
        }
        if (value instanceof Map<?, ?> map) {
            ObjectNode result = JsonNodeFactory.instance.objectNode();
            map.forEach((key, element) -> result.set((String) key, toJson(element)));
            return result;
        }
        Class<?> type = value instanceof Enum<?> constant ? constant.getDeclaringClass() : value.getClass();
        return ((JsonSerializer<T>) serializer(type)).toJson(value);
    }

    /**
     * The port of {@code nlohmann::from_json}.
     *
     * @throws OeException                  If {@code json} doesn't represent a value of {@code type}.
     */
    public static <T> T fromJson(JsonNode json, Class<T> type) {
        return serializer(type).fromJson(json);
    }

    /**
     * @throws OeException                  If {@code text} isn't a single valid json value.
     */
    public static JsonNode parse(String text) {
        JsonNode result;
        try {
            result = _mapper.readTree(text.startsWith("\uFEFF") ? text.substring(1) : text);
        } catch (IOException e) {
            throw new OeException(e, "Cannot parse json: {}", e.getMessage());
        }
        if (result == null || result.isMissingNode())
            throw new OeException("Cannot parse json: unexpected end of input");
        return result;
    }

    /**
     * @throws OeException                  If {@code blob} isn't a single valid UTF-8 json value.
     */
    public static JsonNode parse(Blob blob) {
        try {
            return parse(StandardCharsets.UTF_8.newDecoder().decode(blob.asByteBuffer()).toString());
        } catch (CharacterCodingException e) {
            throw new OeException(e, "Cannot parse json '{}': it isn't valid UTF-8", blob.displayPath());
        }
    }

    /** Writes compact json, like nlohmann {@code dump()} and {@code to_string}. */
    public static String dump(JsonNode json) {
        return dump(json, -1);
    }

    /**
     * Writes json like nlohmann {@code dump}, with object keys sorted by their UTF-8 bytes.
     *
     * @param json                          Value to write.
     * @param indent                        Spaces per nesting level, or a negative number for compact output.
     * @return                              Json text.
     */
    public static String dump(JsonNode json, int indent) {
        StringBuilder result = new StringBuilder();
        write(result, json, indent, 0);
        return result.toString();
    }

    private static void write(StringBuilder out, JsonNode json, int indent, int depth) {
        switch (json.getNodeType()) {
            case NULL, MISSING -> out.append("null");
            case BOOLEAN -> out.append(json.booleanValue());
            case STRING -> writeString(out, json.textValue());
            case NUMBER -> {
                if (json.isIntegralNumber()) {
                    out.append(json.bigIntegerValue());
                } else {
                    writeDouble(out, json.doubleValue());
                }
            }
            case ARRAY -> {
                out.append('[');
                for (int i = 0; i < json.size(); i++) {
                    if (i > 0)
                        out.append(',');
                    newLine(out, indent, depth + 1);
                    write(out, json.get(i), indent, depth + 1);
                }
                if (!json.isEmpty())
                    newLine(out, indent, depth);
                out.append(']');
            }
            case OBJECT -> {
                out.append('{');
                List<Map.Entry<String, JsonNode>> entries = json.properties().stream()
                        .sorted((a, b) -> Arrays.compareUnsigned(a.getKey().getBytes(StandardCharsets.UTF_8),
                                b.getKey().getBytes(StandardCharsets.UTF_8)))
                        .toList();
                for (int i = 0; i < entries.size(); i++) {
                    if (i > 0)
                        out.append(',');
                    newLine(out, indent, depth + 1);
                    writeString(out, entries.get(i).getKey());
                    out.append(indent >= 0 ? ": " : ":");
                    write(out, entries.get(i).getValue(), indent, depth + 1);
                }
                if (!entries.isEmpty())
                    newLine(out, indent, depth);
                out.append('}');
            }
            case BINARY, POJO -> throw new OeException("Cannot write a {} json node", json.getNodeType().name());
        }
    }

    private static void newLine(StringBuilder out, int indent, int depth) {
        if (indent >= 0)
            out.append('\n').append(" ".repeat(indent * depth));
    }

    private static void writeString(StringBuilder out, String string) {
        if (!StandardCharsets.UTF_8.newEncoder().canEncode(string))
            throw new OeException("Cannot write json: invalid UTF-8 string");
        out.append('"');
        for (int i = 0; i < string.length(); i++) {
            char c = string.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append("\\u00").append(Character.forDigit(c >> 4, 16))
                                .append(Character.forDigit(c & 15, 16));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        out.append('"');
    }

    /** Writes a number in the format of nlohmann, which uses the shortest round-trip digits. */
    private static void writeDouble(StringBuilder out, double value) {
        if (!Double.isFinite(value)) {
            out.append("null");
            return;
        }
        if (Math.copySign(1.0, value) < 0)
            out.append('-');
        if (value == 0) {
            out.append("0.0");
            return;
        }

        BigDecimal decimal = shortestDecimal(Math.abs(value));
        String digits = decimal.unscaledValue().toString();
        int k = digits.length();
        int n = k - decimal.scale(); // value = 0.[digits] * 10^n

        if (k <= n && n <= 15) {
            out.append(digits).append("0".repeat(n - k)).append(".0");
        } else if (0 < n && n <= 15) {
            out.append(digits, 0, n).append('.').append(digits, n, k);
        } else if (-4 < n && n <= 0) {
            out.append("0.").append("0".repeat(-n)).append(digits);
        } else {
            out.append(digits.charAt(0));
            if (k > 1)
                out.append('.').append(digits, 1, k);
            int exponent = n - 1;
            out.append('e').append(exponent < 0 ? '-' : '+');
            if (Math.abs(exponent) < 10)
                out.append('0');
            out.append(Math.abs(exponent));
        }
    }

    private static BigDecimal shortestDecimal(double value) {
        BigDecimal result = new BigDecimal(Double.toString(value)).stripTrailingZeros();
        if (result.precision() == 2) { // Double.toString writes at least two digits, one may be enough.
            BigDecimal shorter = result.round(new MathContext(1, RoundingMode.HALF_EVEN));
            if (shorter.doubleValue() == value)
                return shorter.stripTrailingZeros();
        }
        return result;
    }
}
