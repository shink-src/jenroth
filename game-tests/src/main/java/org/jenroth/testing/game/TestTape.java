package org.jenroth.testing.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * A read-only view of the values that a tape has recorded so far. Consecutive equal values are recorded once.
 */
public final class TestTape<T> extends AccessibleVector<T> {
    static final class State<T> {
        private final Supplier<? extends T> callback;
        private final List<T> values = new ArrayList<>();

        State(Supplier<? extends T> callback) {
            this.callback = Objects.requireNonNull(callback);
        }

        void tick() {
            T value = callback.get();
            if (values.isEmpty() || !Objects.equals(values.getLast(), value))
                values.add(value);
        }
    }

    TestTape(State<T> state) {
        super(Collections.unmodifiableList(state.values));
    }

    /**
     * Makes a list that can be compared with a tape, e.g. {@code assertEquals(tape(2, 4, 6), strengthTape)}. A tape
     * with a value per character is compared with {@code tape(tape(100, 100), tape(254, 250))}.
     */
    @SafeVarargs
    @SuppressWarnings("varargs")
    public static <T> AccessibleVector<T> tape(T... values) {
        return AccessibleVector.copyOf(Arrays.asList(values));
    }
}
