package org.jenroth.library.config;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

public class AnyConfigEntry {
    private record Listener(Object ctx, Runnable listener) {}

    private final ConfigSection _section;
    private final String _name;
    private final String _description;
    private final AnyHandler _handler;
    private final Object _defaultValue;
    private Object _value;
    private final UnaryOperator<Object> _validator;
    private final List<Listener> _listeners = new ArrayList<>();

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

        _section = section;
        _name = name;
        _description = description;
        _handler = handler;
        _value = defaultValue;
        _defaultValue = defaultValue;
        _validator = validator;

        section.registerEntry(this);
    }

    public Class<?> type() {
        return _handler.type();
    }

    public Object defaultValue() {
        return _defaultValue;
    }

    public Object value() {
        return _value;
    }

    /**
     * Type-erased {@code setValue}.
     *
     * @param value                         New value, an instance of {@link #type}.
     */
    public void setAnyValue(Object value) {
        assert _handler.type().isInstance(value);

        if (_validator != null)
            value = _validator.apply(value);

        if (_handler.equals(value, _value))
            return;

        _value = value;

        for (Listener listener : _listeners)
            listener.listener.run();
    }

    public void reset() {
        _value = _defaultValue;
    }

    public String defaultString() {
        return _handler.serialize(_defaultValue);
    }

    public String string() {
        return _handler.serialize(_value);
    }

    public void setString(String value) {
        setAnyValue(_handler.deserialize(value));
    }

    public ConfigSection section() {
        return _section;
    }

    public String name() {
        return _name;
    }

    public String description() {
        return _description;
    }

    public void addListener(Object ctx, Runnable listener) {
        _listeners.add(new Listener(ctx, listener));
    }

    public void removeListeners(Object ctx) {
        _listeners.removeIf(listener -> listener.ctx == ctx);
    }

    protected UnaryOperator<Object> validator() {
        return _validator;
    }
}
