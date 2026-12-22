package org.jenroth.library.config;

import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * Typed config entry. The value type is the class of the default value, and it must have a serializer registered in
 * {@link org.jenroth.library.serialization.Serialization}.
 */
public class ConfigEntry<T> extends AnyConfigEntry {
    private final Class<T> _type;

    public ConfigEntry(ConfigSection section, String name, T defaultValue, UnaryOperator<T> validator,
                       String description) {
        this(section, name, typeOf(defaultValue), defaultValue, validator, description);
    }

    public ConfigEntry(ConfigSection section, String name, T defaultValue, String description) {
        this(section, name, typeOf(defaultValue), defaultValue, null, description);
    }

    private ConfigEntry(ConfigSection section, String name, Class<T> type, T defaultValue,
                        UnaryOperator<T> validator, String description) {
        super(section, name, description, AnyHandler.forType(type), defaultValue, wrapValidator(type, validator));
        _type = type;
    }

    @Override
    public T defaultValue() {
        return _type.cast(super.defaultValue());
    }

    @Override
    public T value() {
        return _type.cast(super.value());
    }

    public void setValue(T value) {
        setAnyValue(value);
    }

    /** Only for {@code Boolean} entries. */
    public void toggle() {
        assert _type == Boolean.class;
        setValue(_type.cast(!(Boolean) super.value()));
    }

    /** Only for {@code Integer} entries. */
    public void increment() {
        assert _type == Integer.class;
        setValue(_type.cast(intValue() + 1));
    }

    /** Only for {@code Integer} entries. */
    public void decrement() {
        assert _type == Integer.class;
        setValue(_type.cast(intValue() - 1));
    }

    /** Only for {@code Integer} entries. */
    public void cycleIncrement() {
        assert validator() != null; // We rely on validator with std::clamp-like behaviour.

        int oldValue = intValue();
        increment();
        if (intValue() == oldValue)
            setValue(_type.cast(Integer.MIN_VALUE));
    }

    /** Only for {@code Integer} entries. */
    public void cycleDecrement() {
        assert validator() != null; // We rely on validator with std::clamp-like behaviour.

        int oldValue = intValue();
        decrement();
        if (intValue() == oldValue)
            setValue(_type.cast(Integer.MAX_VALUE));
    }

    public void addListener(Object ctx, Consumer<? super T> listener) {
        addListener(ctx, () -> listener.accept(value()));
    }

    private int intValue() {
        return (Integer) super.value();
    }

    @SuppressWarnings("unchecked")
    private static <T> Class<T> typeOf(T value) {
        if (value instanceof Enum<?> constant)
            return (Class<T>) constant.getDeclaringClass();
        return (Class<T>) value.getClass();
    }

    private static <T> UnaryOperator<Object> wrapValidator(Class<T> type, UnaryOperator<T> validator) {
        if (validator == null)
            return null;
        return value -> validator.apply(type.cast(value));
    }
}
