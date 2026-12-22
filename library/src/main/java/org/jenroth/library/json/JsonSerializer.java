package org.jenroth.library.json;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Json serialization of one type, the port of the C++ nlohmann {@code to_json} / {@code from_json} function pair.
 *
 * @param <T>                               Serialized type.
 */
public interface JsonSerializer<T> {
    /**
     * @throws org.jenroth.utility.OeException   If {@code value} can't be serialized.
     */
    JsonNode toJson(T value);

    /**
     * @throws org.jenroth.utility.OeException   If {@code json} doesn't represent a value.
     */
    T fromJson(JsonNode json);
}
