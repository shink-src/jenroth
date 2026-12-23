package org.jenroth.testing.game;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

import org.jenroth.engine.EngineCall;
import org.jenroth.engine.EngineCallObserver;

final class TestCallObserver implements EngineCallObserver {
    private boolean enabled = false;
    private final Map<EngineCall, AccessibleVector<Object>> records = new EnumMap<>(EngineCall.class);

    void reset() {
        enabled = false;
        records.clear();
    }

    boolean isEnabled() {
        return enabled;
    }

    void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * Starts accumulating the data of the calls of one kind.
     *
     * @param call                          Kind of the calls to record.
     * @return                              Returns what was accumulated since it was last called.
     */
    @SuppressWarnings("unchecked")
    <T> Supplier<AccessibleVector<T>> record(EngineCall call) {
        assert !records.containsKey(call) : "Are you creating the same tape twice?";

        records.put(call, new AccessibleVector<>());

        return () -> {
            AccessibleVector<T> result = (AccessibleVector<T>) records.get(call);
            records.put(call, new AccessibleVector<>());
            return result;
        };
    }

    @Override
    public void notify(EngineCall call, Object data) {
        AccessibleVector<Object> record = records.get(call);
        if (enabled && record != null)
            record.add(data);
    }
}
