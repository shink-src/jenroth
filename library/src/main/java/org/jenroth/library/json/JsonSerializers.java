package org.jenroth.library.json;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.jenroth.library.serialization.Serialization;
import org.jenroth.library.serialization.StringSerializer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.BigIntegerNode;
import com.fasterxml.jackson.databind.node.BooleanNode;
import com.fasterxml.jackson.databind.node.DoubleNode;
import com.fasterxml.jackson.databind.node.IntNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.LongNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;

/**
 * Serializers for the types that nlohmann handles out of the box, with the same conversion rules, and for types with
 * lexical serialization.
 */
public final class JsonSerializers {
    /** C++ {@code bool}, reads booleans only. */
    public static final JsonSerializer<Boolean> BOOL = of(BooleanNode::valueOf, json -> {
        if (!json.isBoolean())
            throw JsonExceptions.typeError("boolean", json);
        return json.booleanValue();
    });

    /** C++ {@code int}, reads numbers and booleans. Floating point numbers are truncated. */
    public static final JsonSerializer<Integer> INT = of(IntNode::valueOf, json -> {
        if (json.isBoolean())
            return json.booleanValue() ? 1 : 0;
        if (json.isFloatingPointNumber())
            return (int) json.doubleValue();
        if (json.isIntegralNumber())
            return json.bigIntegerValue().intValue();
        throw JsonExceptions.typeError("number", json);
    });

    /** C++ {@code int64_t}, reads numbers only. Floating point numbers are truncated. */
    public static final JsonSerializer<Long> LONG = of(LongNode::valueOf, json -> {
        if (json.isFloatingPointNumber())
            return (long) json.doubleValue();
        if (json.isIntegralNumber())
            return json.bigIntegerValue().longValue();
        throw JsonExceptions.typeError("number", json);
    });

    /** C++ {@code uint64_t}, reads numbers only. */
    public static final JsonSerializer<BigInteger> UNSIGNED_LONG = of(BigIntegerNode::valueOf, json -> {
        BigInteger result;
        if (json.isFloatingPointNumber()) {
            result = json.decimalValue().toBigInteger();
        } else if (json.isIntegralNumber()) {
            result = json.bigIntegerValue();
        } else {
            throw JsonExceptions.typeError("number", json);
        }
        return result.mod(BigInteger.ONE.shiftLeft(64));
    });

    /** C++ {@code float}, reads numbers and booleans. */
    public static final JsonSerializer<Float> FLOAT = of(value -> DoubleNode.valueOf(value), json -> {
        if (json.isBoolean())
            return json.booleanValue() ? 1.0f : 0.0f;
        if (json.isNumber())
            return json.floatValue();
        throw JsonExceptions.typeError("number", json);
    });

    /** C++ {@code double}, reads numbers only. */
    public static final JsonSerializer<Double> DOUBLE = of(DoubleNode::valueOf, json -> {
        if (!json.isNumber())
            throw JsonExceptions.typeError("number", json);
        return json.doubleValue();
    });

    public static final JsonSerializer<String> STRING = of(TextNode::valueOf, json -> {
        if (!json.isTextual())
            throw JsonExceptions.typeError("string", json);
        return json.textValue();
    });

    private JsonSerializers() {}

    /** C++ {@code std::vector}, read into an {@link ArrayList}. */
    public static <E> JsonSerializer<List<E>> list(JsonSerializer<E> elementSerializer) {
        return of(value -> {
            ArrayNode result = JsonNodeFactory.instance.arrayNode(value.size());
            for (E element : value)
                result.add(elementSerializer.toJson(element));
            return result;
        }, json -> {
            if (!json.isArray())
                throw JsonExceptions.typeError("array", json);
            List<E> result = new ArrayList<>(json.size());
            for (JsonNode element : json)
                result.add(elementSerializer.fromJson(element));
            return result;
        });
    }

    /** C++ {@code std::map} and {@code std::unordered_map} with string keys, read into a {@link LinkedHashMap}. */
    public static <V> JsonSerializer<Map<String, V>> map(JsonSerializer<V> valueSerializer) {
        return of(value -> {
            ObjectNode result = JsonNodeFactory.instance.objectNode();
            value.forEach((key, element) -> result.set(key, valueSerializer.toJson(element)));
            return result;
        }, json -> {
            if (!json.isObject())
                throw JsonExceptions.typeError("object", json);
            Map<String, V> result = new LinkedHashMap<>();
            json.properties().forEach(
                    entry -> result.put(entry.getKey(), valueSerializer.fromJson(entry.getValue())));
            return result;
        });
    }

    /**
     * The port of {@code MM_DEFINE_JSON_LEXICAL_SERIALIZATION_FUNCTIONS}.
     *
     * @param type                          Type with a serializer registered in {@link Serialization}.
     * @return                              Serializer that reads and writes values as their string form.
     */
    public static <T> JsonSerializer<T> lexical(Class<T> type) {
        return of(value -> TextNode.valueOf(Serialization.toString(value)), json -> {
            if (!json.isTextual())
                throw JsonExceptions.jsonDeserializationError(json, type.getSimpleName());
            return Serialization.fromString(type, json.textValue());
        });
    }

    /**
     * {@link #lexical(Class)} for types that aren't registered in {@link Serialization}, like flags.
     *
     * @param stringSerializer              String serializer for the type.
     * @return                              Serializer that reads and writes values as their string form.
     */
    public static <T> JsonSerializer<T> lexical(StringSerializer<T> stringSerializer) {
        return of(value -> TextNode.valueOf(stringSerializer.serialize(value)), json -> {
            if (!json.isTextual())
                throw JsonExceptions.jsonDeserializationError(json, stringSerializer.typeName());
            return stringSerializer.deserialize(json.textValue());
        });
    }

    private static <T> JsonSerializer<T> of(Function<T, JsonNode> toJson, Function<JsonNode, T> fromJson) {
        return new JsonSerializer<>() {
            @Override
            public JsonNode toJson(T value) {
                return toJson.apply(value);
            }

            @Override
            public T fromJson(JsonNode json) {
                return fromJson.apply(json);
            }
        };
    }
}
