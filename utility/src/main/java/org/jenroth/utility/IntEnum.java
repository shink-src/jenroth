package org.jenroth.utility;

/**
 * Implemented by every ported C++ enum, so that the C++ value survives the port.
 */
public interface IntEnum {
    int value();

    /**
     * @param type                          Enum to search.
     * @param value                         C++ value to look for.
     * @return                              First constant with the given value.
     * @throws OeException                  If no constant has this value.
     */
    static <E extends Enum<E> & IntEnum> E of(Class<E> type, int value) {
        E result = IntEnumCache.find(type, value);
        if (result == null)
            throw new OeException("Invalid {} value {}", type.getSimpleName(), value);
        return result;
    }

    /**
     * @param type                          Enum to search.
     * @param value                         C++ value to look for.
     * @return                              First constant with the given value, or {@code null} if there is none.
     */
    static <E extends Enum<E> & IntEnum> E ofOrNull(Class<E> type, int value) {
        return IntEnumCache.find(type, value);
    }
}
