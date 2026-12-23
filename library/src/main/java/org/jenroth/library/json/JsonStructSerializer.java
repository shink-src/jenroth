package org.jenroth.library.json;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Json serialization of a struct as an object, the port of {@code MM_DEFINE_JSON_STRUCT_SERIALIZATION_FUNCTIONS}.
 * All members are optional when reading, members that are absent from the json keep their value.
 *
 * <p>A struct registers its members in a static field:
 * <pre>{@code
 * public static final JsonStructSerializer<Entry> JSON = JsonStructSerializer.builder(Entry.class, Entry::new)
 *         .member("key", e -> e.key, (e, v) -> e.key = v, JsonSerializers.STRING)
 *         .register();
 * }</pre>
 *
 * @param <T>                               Serialized struct.
 */
public final class JsonStructSerializer<T> implements JsonSerializer<T> {
    private final String typeName;
    private final Supplier<T> constructor;
    private final List<Member<T, ?>> members;

    private record Member<T, V>(String name, Function<T, V> getter, BiFunction<T, V, T> setter,
                                JsonSerializer<V> serializer) {
        JsonNode toJson(T object) {
            return serializer.toJson(getter.apply(object));
        }

        T fromJson(T object, JsonNode json) {
            // Nested structs are read into the existing value, so that absent members keep their values.
            if (serializer instanceof JsonStructSerializer<V> struct) {
                V current = getter.apply(object);
                if (current != null)
                    return setter.apply(object, struct.fromJson(json, current));
            }
            return setter.apply(object, serializer.fromJson(json));
        }
    }

    private JsonStructSerializer(String typeName, Supplier<T> constructor, List<Member<T, ?>> members) {
        this.typeName = typeName;
        this.constructor = constructor;
        this.members = members;
    }

    /**
     * @param type                          Struct class.
     * @param constructor                   Function that creates a struct with default values.
     */
    public static <T> Builder<T> builder(Class<T> type, Supplier<T> constructor) {
        return new Builder<>(type, constructor);
    }

    @Override
    public JsonNode toJson(T value) {
        ObjectNode result = JsonNodeFactory.instance.objectNode();
        for (Member<T, ?> member : members)
            result.set(member.name(), member.toJson(value));
        return result;
    }

    @Override
    public T fromJson(JsonNode json) {
        return fromJson(json, constructor.get());
    }

    /**
     * @param json                          Json object to read.
     * @param target                        Struct to read into.
     * @return                              Struct that was read into, which is {@code target} unless the struct is
     *                                      immutable.
     * @throws org.jenroth.utility.OeException   If {@code json} isn't an object or a member can't be read.
     */
    public T fromJson(JsonNode json, T target) {
        if (!json.isObject())
            throw JsonExceptions.jsonDeserializationError(json, typeName);
        T result = target;
        for (Member<T, ?> member : members)
            if (json.has(member.name()))
                result = member.fromJson(result, json.get(member.name()));
        return result;
    }

    public static final class Builder<T> {
        private final Class<T> type;
        private final Supplier<T> constructor;
        private final List<Member<T, ?>> members = new ArrayList<>();

        private Builder(Class<T> type, Supplier<T> constructor) {
            this.type = type;
            this.constructor = constructor;
        }

        /** Adds a member of a mutable struct. */
        public <V> Builder<T> member(String name, Function<T, V> getter, BiConsumer<T, V> setter,
                                     JsonSerializer<V> serializer) {
            return wither(name, getter, (object, value) -> {
                setter.accept(object, value);
                return object;
            }, serializer);
        }

        /** Adds a member of an immutable struct, like a record. */
        public <V> Builder<T> wither(String name, Function<T, V> getter, BiFunction<T, V, T> wither,
                                     JsonSerializer<V> serializer) {
            members.add(new Member<>(name, getter, wither, serializer));
            return this;
        }

        /**
         * @return                          Serializer that isn't known to {@link Json}.
         */
        public JsonStructSerializer<T> build() {
            return new JsonStructSerializer<>(type.getSimpleName(), constructor, List.copyOf(members));
        }

        /**
         * @return                          Serializer that is registered in {@link Json} for the struct class.
         */
        public JsonStructSerializer<T> register() {
            JsonStructSerializer<T> result = build();
            Json.register(type, result);
            return result;
        }
    }
}
