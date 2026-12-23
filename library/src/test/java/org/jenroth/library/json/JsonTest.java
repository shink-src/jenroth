package org.jenroth.library.json;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.jenroth.library.serialization.CaseSensitivity.CASE_INSENSITIVE;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.Test;
import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;
import org.jenroth.utility.OeException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.NullNode;

class JsonTest {
    private static <T> void testRoundTrip(T value, JsonSerializer<T> serializer) {
        assertEquals(value, serializer.fromJson(Json.toJson(value)));

        JsonNode json = serializer.toJson(value);
        String jsonString = Json.dump(json);
        json = Json.parse(jsonString);
        assertEquals(value, serializer.fromJson(json));
    }

    @SuppressWarnings("unchecked")
    private static <T> void testRoundTrip(T value) {
        Class<T> type = (Class<T>) (value instanceof Enum<?> constant ? constant.getDeclaringClass()
                : value.getClass());
        testRoundTrip(value, Json.serializer(type));
    }

    private static final class TestPair {
        int a = 0;
        int b = 0;

        static final JsonStructSerializer<TestPair> JSON = JsonStructSerializer.builder(TestPair.class, TestPair::new)
                .member("a", p -> p.a, (p, v) -> p.a = v, JsonSerializers.INT)
                .member("b", p -> p.b, (p, v) -> p.b = v, JsonSerializers.INT)
                .register();

        TestPair() {}

        TestPair(int a, int b) {
            this.a = a;
            this.b = b;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof TestPair pair && a == pair.a && b == pair.b;
        }

        @Override
        public int hashCode() {
            return Objects.hash(a, b);
        }
    }

    private static final class TestStruct {
        int i = 0;
        List<TestPair> v = new ArrayList<>();
        double d = 0;
        String s = "";

        static final JsonStructSerializer<TestStruct> JSON =
                JsonStructSerializer.builder(TestStruct.class, TestStruct::new)
                        .member("i", t -> t.i, (t, x) -> t.i = x, JsonSerializers.INT)
                        .member("v", t -> t.v, (t, x) -> t.v = x, JsonSerializers.list(TestPair.JSON))
                        .member("d", t -> t.d, (t, x) -> t.d = x, JsonSerializers.DOUBLE)
                        .member("s", t -> t.s, (t, x) -> t.s = x, JsonSerializers.STRING)
                        .register();

        @Override
        public boolean equals(Object other) {
            return other instanceof TestStruct struct && i == struct.i && v.equals(struct.v) && d == struct.d
                    && s.equals(struct.s);
        }

        @Override
        public int hashCode() {
            return Objects.hash(i, v, d, s);
        }
    }

    private enum TotallyBrokenEnum implements IntEnum {
        VALUE_0, VALUE_1, VALUE_2;

        static {
            EnumSerializer.builder(TotallyBrokenEnum.class, CASE_INSENSITIVE)
                    .add(VALUE_0, "000000000000000000")
                    .register();
            Json.register(TotallyBrokenEnum.class, JsonSerializers.lexical(TotallyBrokenEnum.class));
        }

        @Override
        public int value() {
            return switch (this) {
                case VALUE_0 -> 0;
                case VALUE_1 -> 1;
                case VALUE_2 -> 2;
            };
        }
    }

    @Test
    void standard() {
        testRoundTrip(5);
        testRoundTrip(new BigInteger("18446744073709551615"));
        testRoundTrip(Long.MIN_VALUE);
        testRoundTrip(0.0);
        testRoundTrip(false);
        testRoundTrip("");
        testRoundTrip("asdf");
        testRoundTrip(List.<Integer>of(), JsonSerializers.list(JsonSerializers.INT));
        testRoundTrip(List.of(1, 2, 3), JsonSerializers.list(JsonSerializers.INT));
    }

    @Test
    void standardExceptions() {
        assertThrows(OeException.class, () -> Json.fromJson(Json.toJson(5), String.class));
        assertThrows(OeException.class, () -> Json.fromJson(Json.toJson(1.0), String.class));
        assertThrows(OeException.class, () -> Json.fromJson(NullNode.getInstance(), String.class));

        assertThrows(OeException.class, () -> Json.fromJson(Json.toJson("5"), int.class));
        assertThrows(OeException.class, () -> Json.fromJson(NullNode.getInstance(), int.class));
        assertThrows(OeException.class, () -> Json.fromJson(Json.toJson("5"), double.class));
        assertThrows(OeException.class, () -> Json.fromJson(NullNode.getInstance(), double.class));

        assertEquals(1, Json.fromJson(Json.toJson(1.1), int.class));
        assertEquals(10.0, Json.fromJson(Json.toJson(10), double.class));
    }

    @Test
    void struct() {
        TestStruct t1 = new TestStruct();
        t1.s = "asdf";
        t1.d = 1.0;
        t1.i = 10;
        t1.v.add(new TestPair(1, 1));

        JsonNode json = Json.toJson(t1);
        TestStruct t2 = TestStruct.JSON.fromJson(json);

        assertEquals(t1, t2);

        assertThrows(OeException.class, () -> TestStruct.JSON.fromJson(NullNode.getInstance(), t2));

        // All fields are optional.
        assertDoesNotThrow(() -> TestStruct.JSON.fromJson(JsonNodeFactory.instance.objectNode(), t2));
        assertEquals(t1, t2);

        ArrayNode array = JsonNodeFactory.instance.arrayNode();
        array.add(JsonNodeFactory.instance.objectNode());
        array.add(NullNode.getInstance());
        assertThrows(OeException.class, () -> JsonSerializers.list(TestStruct.JSON).fromJson(array));
    }

    @Test
    void enumMethod() {
        testRoundTrip(TotallyBrokenEnum.VALUE_0);

        assertDoesNotThrow(() -> Json.toJson(TotallyBrokenEnum.VALUE_0));
        assertThrows(OeException.class, () -> Json.toJson(TotallyBrokenEnum.VALUE_1));

        assertThrows(OeException.class, () -> Json.fromJson(Json.toJson("0"), TotallyBrokenEnum.class));
    }

    @Test
    void dump() {
        // Keys are sorted, and output matches nlohmann.
        JsonNode json = Json.parse("{\"b\": [1, 2.5, 1e20, 1e-7, \"\\u001f\\n\\\"/\"], \"a\": {}, \"c\": []}");

        assertEquals("{\"a\":{},\"b\":[1,2.5,1e+20,1e-07,\"\\u001f\\n\\\"/\"],\"c\":[]}", Json.dump(json));
        assertEquals("""
                {
                    "a": {},
                    "b": [
                        1,
                        2.5,
                        1e+20,
                        1e-07,
                        "\\u001f\\n\\"/"
                    ],
                    "c": []
                }""", Json.dump(json, 4));
        assertThrows(OeException.class, () -> Json.parse("{} {}"));
        assertThrows(OeException.class, () -> Json.parse(""));
    }
}
