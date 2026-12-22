package org.jenroth.testing.game;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

import org.jenroth.engine.EngineCall;
import org.jenroth.engine.EngineCallObserver;

final class TestCallObserver implements EngineCallObserver {
    private boolean _enabled = false;
    private final Map<EngineCall, AccessibleVector<Object>> _records = new EnumMap<>(EngineCall.class);

    void reset() {
        _enabled = false;
        _records.clear();
    }

    boolean isEnabled() {
        return _enabled;
    }

    void setEnabled(boolean enabled) {
        _enabled = enabled;
    }

    /**
     * Starts accumulating the data of the calls of one kind.
     *
     * @param call                          Kind of the calls to record.
     * @return                              Returns what was accumulated since it was last called.
     */
    @SuppressWarnings("unchecked")
    <T> Supplier<AccessibleVector<T>> record(EngineCall call) {
        assert !_records.containsKey(call) : "Are you creating the same tape twice?";

        _records.put(call, new AccessibleVector<>());

        return () -> {
            AccessibleVector<T> result = (AccessibleVector<T>) _records.get(call);
            _records.put(call, new AccessibleVector<>());
            return result;
        };
    }

    @Override
    public void notify(EngineCall call, Object data) {
        AccessibleVector<Object> record = _records.get(call);
        if (_enabled && record != null)
            record.add(data);
    }
}
