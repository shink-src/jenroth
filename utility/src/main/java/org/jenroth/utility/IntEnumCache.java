package org.jenroth.utility;

import java.util.HashMap;
import java.util.Map;

final class IntEnumCache {
    private static final ClassValue<Map<Integer, Object>> MAPS = new ClassValue<>() {
        @Override
        protected Map<Integer, Object> computeValue(Class<?> type) {
            Map<Integer, Object> result = new HashMap<>();
            for (Object constant : type.getEnumConstants())
                result.putIfAbsent(((IntEnum) constant).value(), constant);
            return result;
        }
    };

    static <E extends Enum<E>> E find(Class<E> type, int value) {
        return type.cast(MAPS.get(type).get(value));
    }

    private IntEnumCache() {
    }
}
