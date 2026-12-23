package org.jenroth.library.config;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

public class AnyConfigEntry {
    private record Listener(Object ctx, Runnable listener) {}

    private final ConfigSection section;
    private final String name;
    private final String description;
    private final AnyHandler handler;
    private final Object defaultValue;
    private Object value;
    private final UnaryOperator<Object> validator;
    private final List<Listener> listeners = new ArrayList<>();

    /**
     * @param section                       Section to register the entry in.
     * @param name                          Entry name, unique within the section.
     * @param description                   Description, written out as a comment when saving.
     * @param handler                       Handler for the value type.
     * @param defaultValue                  Default value, which is not passed through the validator.
     * @param validator                     Transforms every value that's set, can be null.
     */
    @SuppressWarnings("this-escape")
    public AnyConfigEntry(ConfigSection section, String name, String description, AnyHandler handler,
                          Object defaultValue, UnaryOperator<Object> validator) {
        assert section != null;
        assert handler != null;
        assert !name.isEmpty();
        assert handler.type().isInstance(defaultValue);

        this.section = section;
        this.name = name;
        this.description = description;
        this.handler = handler;
        value = defaultValue;
        this.defaultValue = defaultValue;
        this.validator = validator;

        section.registerEntry(this);
    }

    public Class<?> type() {
        return handler.type();
    }

    public Object defaultValue() {
        return defaultValue;
    }

    public Object value() {
        return value;
    }

    /**
     * Type-erased {@code setValue}.
     *
     * @param value                         New value, an instance of {@link #type}.
     */
    public void setAnyValue(Object value) {
        assert handler.type().isInstance(value);

        if (validator != null)
            value = validator.apply(value);

        if (handler.equals(value, this.value))
            return;

        this.value = value;

        for (Listener listener : listeners)
            listener.listener.run();
    }

    public void reset() {
        value = defaultValue;
    }

    public String defaultString() {
        return handler.serialize(defaultValue);
    }

    public String string() {
        return handler.serialize(value);
    }

    public void setString(String value) {
        setAnyValue(handler.deserialize(value));
    }

    public ConfigSection section() {
        return section;
    }

    public String name() {
        return name;
    }

    public String description() {
        return description;
    }

    public void addListener(Object ctx, Runnable listener) {
        listeners.add(new Listener(ctx, listener));
    }

    public void removeListeners(Object ctx) {
        listeners.removeIf(listener -> listener.ctx == ctx);
    }

    protected UnaryOperator<Object> validator() {
        return validator;
    }
}
