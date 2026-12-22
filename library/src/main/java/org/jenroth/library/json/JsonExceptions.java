package org.jenroth.library.json;

import org.jenroth.utility.OeException;

import com.fasterxml.jackson.databind.JsonNode;

public final class JsonExceptions {
    private JsonExceptions() {}

    /**
     * @param json                          Json value that couldn't be deserialized.
     * @param typeName                      C++ name of the type.
     * @return                              Exception to throw.
     */
    public static OeException jsonDeserializationError(JsonNode json, String typeName) {
        return new OeException("Cannot deserialize json value '{}' as type {}", Json.dump(json), typeName);
    }

    /** Error for a json value of the wrong type, with nlohmann's wording. */
    static OeException typeError(String expected, JsonNode json) {
        String actual = switch (json.getNodeType()) {
            case NULL, MISSING -> "null";
            case OBJECT, POJO -> "object";
            case ARRAY -> "array";
            case STRING -> "string";
            case BOOLEAN -> "boolean";
            case BINARY -> "binary";
            case NUMBER -> "number";
        };
        return new OeException("type must be {}, but is {}", expected, actual);
    }
}
