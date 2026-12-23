package org.jenroth.library.cli;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * A command line option, flag or positional argument of a {@link CliApp}, the counterpart of {@code CLI::Option}.
 */
public final class CliOption {
    final List<String> _names;
    final String _description;
    final boolean _isFlag;
    final boolean _isVector;
    private final Consumer<List<String>> assign;

    boolean _required = false;
    boolean _isHelp = false;
    boolean _isHelpAll = false;
    boolean _isConfig = false;
    String _version = null; // Set for the version flag only.
    String _optionText = null;
    String _group = "Options";
    String _envname = "";
    String _typeName = "TEXT";
    String _defaultValue = null;
    final List<CliValidator> _validators = new ArrayList<>();

    CliOption(String names, String description, boolean isFlag, boolean isVector, Consumer<List<String>> assign) {
        _names = Arrays.stream(names.split(",")).map(String::strip).toList();
        _description = description;
        _isFlag = isFlag;
        _isVector = isVector;
        this.assign = assign;
        assert !_names.isEmpty() && _names.stream().noneMatch(String::isEmpty);
        assert !isPositional() || (_names.size() == 1 && !isFlag);
    }

    public CliOption required() {
        return required(true);
    }

    public CliOption required(boolean value) {
        _required = value;
        return this;
    }

    /**
     * @param text                          Text shown in the help message in place of the value type.
     */
    public CliOption optionText(String text) {
        _optionText = text;
        return this;
    }

    /**
     * @param name                          Group of the option, an empty one hides the option from the help message.
     */
    public CliOption group(String name) {
        _group = name;
        return this;
    }

    /**
     * @param name                          Environment variable to take the value from if the command line and the
     *                                      config file don't have one. A value that fails validation is ignored.
     */
    public CliOption envname(String name) {
        _envname = name;
        return this;
    }

    public CliOption check(CliValidator validator) {
        _validators.add(validator);
        return this;
    }

    boolean isPositional() {
        return !_names.getFirst().startsWith("-");
    }

    String displayName() {
        return _names.getLast();
    }

    void assign(List<String> values) {
        assign.accept(values);
    }
}
