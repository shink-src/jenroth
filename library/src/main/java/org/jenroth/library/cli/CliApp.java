package org.jenroth.library.cli;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import org.jenroth.library.serialization.Serialization;
import org.jenroth.utility.OeException;
import org.jenroth.utility.system.OePath;
import picocli.CommandLine;
import picocli.CommandLine.Model.ArgSpec;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Model.OptionSpec;
import picocli.CommandLine.Model.PositionalParamSpec;
import picocli.CommandLine.ParseResult;

/**
 * A thin wrapper around picocli that offers the {@code CLI::App} interface of CLI11. picocli splits the command line,
 * while the meaning of the options and the help message follow CLI11.
 *
 * <p>C++ binds options to variables, here they are bound to setters. Targets are assigned only after the whole command
 * line has been parsed, in the order the options were added, and nothing is assigned if help or version is printed.
 * Values are converted through {@link Serialization}, or into {@link OePath} for paths.
 */
public final class CliApp {
    private final CliApp _parent;
    String _name;
    final String _description;
    final List<CliOption> _options = new ArrayList<>();
    final List<CliApp> _subcommands = new ArrayList<>();
    final List<CliApp> _optionGroups = new ArrayList<>();
    String _group = "Subcommands";
    private boolean _fallthrough = false;
    boolean _requireSubcommand = false;
    private Runnable _callback = null;
    Function<String, String> _environment = System::getenv; // Of the root command.

    public CliApp() {
        this("");
    }

    public CliApp(String description) {
        this(null, "", description);
        set_help_flag("-h,--help", "Print this help message and exit");
    }

    private CliApp(CliApp parent, String name, String description) {
        _parent = parent;
        _name = name;
        _description = description;
    }

    /**
     * @param name                          Program name to show in the usage line.
     */
    public CliApp name(String name) {
        assert _parent == null;

        _name = name;
        return this;
    }

    public CliOption add_option(String name, Consumer<? super String> target, String description) {
        return add_option(name, Function.<String>identity(), target, description);
    }

    public <T> CliOption add_option(String name, Class<T> type, Consumer<? super T> target, String description) {
        CliOption result = add_option(name, converter(type), target, description);
        result._typeName = typeName(type);
        return result;
    }

    public <T> CliOption add_option(String name, Function<String, ? extends T> converter, Consumer<? super T> target,
            String description) {
        return add(new CliOption(name, description, false, false,
                values -> target.accept(convert(name, values.getLast(), converter))));
    }

    /**
     * Adds an option that takes any number of values, like CLI11 does for {@code std::vector} targets.
     *
     * @param name                          Comma-separated names, or the name of a positional argument.
     * @param type                          Type of a single value.
     * @param target                        Collection to replace the contents of with the values.
     * @param description                   Help message.
     * @return                              The new option.
     */
    public <T> CliOption add_option(String name, Class<T> type, Collection<? super T> target, String description) {
        Function<String, T> converter = converter(type);
        CliOption result = add(new CliOption(name, description, false, true, values -> {
            List<T> converted = values.stream().map(value -> CliApp.<T>convert(name, value, converter)).toList();
            target.clear();
            target.addAll(converted);
        }));
        result._typeName = typeName(type);
        return result;
    }

    public CliOption add_flag(String name, Consumer<Boolean> target, String description) {
        return add(new CliOption(name, description, true, false,
                values -> target.accept(parseFlag(name, values.getLast()))));
    }

    public CliOption add_flag_callback(String name, Runnable callback, String description) {
        return add(new CliOption(name, description, true, false, values -> {
            if (parseFlag(name, values.getLast()))
                callback.run();
        }));
    }

    /**
     * @param name                          Comma-separated names of the flag, an empty string removes the help flag.
     * @param description                   Help message.
     * @return                              The new help flag, or {@code null}.
     */
    public CliOption set_help_flag(String name, String description) {
        _options.removeIf(option -> option._isHelp);
        if (name.isEmpty())
            return null;

        CliOption result = add_flag(name, value -> {}, description);
        result._isHelp = true;
        return result;
    }

    /**
     * @param name                          Comma-separated names of the flag, an empty string removes it.
     * @param description                   Help message.
     * @return                              The new flag that prints the help of all subcommands, or {@code null}.
     */
    public CliOption set_help_all_flag(String name, String description) {
        _options.removeIf(option -> option._isHelpAll);
        if (name.isEmpty())
            return null;

        CliOption result = add_flag(name, value -> {}, description);
        result._isHelpAll = true;
        return result;
    }

    public CliOption set_version_flag(String name, String version) {
        _options.removeIf(option -> option._version != null);
        CliOption result = add_flag(name, value -> {}, "Display program version information and exit");
        result._version = version;
        return result;
    }

    /**
     * Adds an option that takes the path of a TOML or INI config file. Values in the file are used for the options
     * that are missing from the command line. Sections and dotted names address subcommands.
     *
     * @param name                          Comma-separated names of the option, an empty string removes it.
     * @param defaultFilename               File to read if the option isn't given, may be empty. It's fine for this
     *                                      file to be missing unless the config is required.
     * @param description                   Help message.
     * @param required                      Whether a config file must be read.
     * @return                              The new option, or {@code null}.
     */
    public CliOption set_config(String name, String defaultFilename, String description, boolean required) {
        assert _parent == null;

        _options.removeIf(option -> option._isConfig);
        if (name.isEmpty())
            return null;

        CliOption result = add(new CliOption(name, description, false, false, values -> {}));
        result._isConfig = true;
        result._defaultValue = defaultFilename.isEmpty() ? null : defaultFilename;
        return result.required(required);
    }

    /**
     * @return                              The new subcommand, with the same help flags as this command.
     */
    public CliApp add_subcommand(String name, String description) {
        assert !name.isEmpty() && findSubcommand(name) == null;

        CliApp result = new CliApp(this, name, description);
        for (CliOption option : _options) {
            if (option._isHelp)
                result.set_help_flag(String.join(",", option._names), option._description);
            if (option._isHelpAll)
                result.set_help_all_flag(String.join(",", option._names), option._description);
        }
        _subcommands.add(result);
        return result;
    }

    public <E> CliApp add_subcommand(String name, String description, Consumer<? super E> target, E targetValue) {
        return add_subcommand(name, description).callback(() -> target.accept(targetValue));
    }

    /**
     * @param name                          Name of the group, shown in the help message.
     * @param description                   Description of the group.
     * @return                              Group whose options belong to this command, but are listed in their own
     *                                      section of the help message.
     */
    public CliApp add_option_group(String name, String description) {
        CliApp result = new CliApp(this, "", description);
        result._group = name;
        _optionGroups.add(result);
        return result;
    }

    /**
     * @param name                          Heading of this subcommand in the help message of its parent, an empty one
     *                                      hides it.
     */
    public CliApp group(String name) {
        _group = name;
        return this;
    }

    /**
     * Lets options of the parent commands be given after the name of this subcommand.
     */
    public CliApp fallthrough() {
        _fallthrough = true;
        return this;
    }

    public CliApp callback(Runnable callback) {
        _callback = callback;
        return this;
    }

    public CliApp require_subcommand() {
        _requireSubcommand = true;
        return this;
    }

    public String help() {
        return CliFormatter.help(this, _name, false);
    }

    /**
     * Parses the command line, assigns option targets and runs callbacks. Help and version messages are printed to
     * {@code System.out}.
     *
     * @param args                          Command line arguments, without the program name.
     * @return                              Whether a help or version message was printed instead.
     * @throws OeException                  If the command line or the config file is invalid.
     */
    public boolean parse(String[] args) {
        assert _parent == null;

        Map<ArgSpec, CliOption> bindings = new IdentityHashMap<>();
        Map<CommandSpec, CliApp> apps = new IdentityHashMap<>();
        CommandLine commandLine = new CommandLine(buildSpec(List.of(), bindings, apps));
        commandLine.setExpandAtFiles(false);
        commandLine.setOverwrittenOptionsAllowed(true); // Checked in assignOptions, repeating flags is fine.

        List<DottedArgument> dotted = new ArrayList<>();
        ParseResult result;
        try {
            result = commandLine.parseArgs(normalizeArguments(args, dotted));
        } catch (CommandLine.ParameterException e) {
            throw new OeException(e, "{}", e.getMessage());
        }

        List<ParseResult> parsed = new ArrayList<>(List.of(result));
        for (int i = 0; i < parsed.size(); i++)
            parsed.addAll(parsed.get(i).subcommands());

        Map<CliOption, List<String>> values = new IdentityHashMap<>();
        Set<CliApp> parsedApps = new LinkedHashSet<>(); // Subcommands named on the command line.
        for (ParseResult command : parsed) {
            parsedApps.add(apps.get(command.commandSpec()));
            for (ArgSpec arg : new HashSet<>(command.matchedArgs()))
                values.computeIfAbsent(bindings.get(arg), option -> new ArrayList<>())
                        .addAll(arg.originalStringValues());
        }

        // Like in CLI11, "--sub.option" runs the callback of "sub" but doesn't check its required options.
        Set<CliApp> usedApps = new LinkedHashSet<>(parsedApps);
        for (DottedArgument argument : dotted) {
            usedApps.addAll(argument.path());
            values.computeIfAbsent(argument.option(), option -> new ArrayList<>()).addAll(argument.values());
        }

        OeException configError = readConfig(values);
        readEnvironment(values, usedApps, _environment);

        boolean helpAll = values.keySet().stream().anyMatch(option -> option._isHelpAll);
        if (helpAll || values.keySet().stream().anyMatch(option -> option._isHelp)) {
            printHelp(usedApps, helpAll);
            return true;
        }
        for (CliOption option : values.keySet()) {
            if (option._version != null) {
                System.out.println(option._version);
                return true;
            }
        }
        if (configError != null)
            throw configError;

        assignOptions(values);
        checkRequirements(values, parsedApps, usedApps);
        runCallbacks(usedApps, args.length > 0);
        return false;
    }

    private void printHelp(Set<CliApp> usedApps, boolean all) {
        CliApp app = this;
        String name = _name;
        for (CliApp used : usedApps) {
            if (used._parent == app) {
                app = used;
                name = name.isEmpty() ? used._name : name + " " + used._name;
            }
        }
        System.out.print(CliFormatter.help(app, name, all));
    }

    private CliOption add(CliOption option) {
        CliApp owner = _name.isEmpty() && _parent != null ? _parent : this; // An option group adds to its parent.
        assert owner.allOptions().stream().noneMatch(other -> other._names.stream().anyMatch(option._names::contains));
        _options.add(option);
        return option;
    }

    private List<CliOption> allOptions() {
        List<CliOption> result = new ArrayList<>(_options);
        for (CliApp optionGroup : _optionGroups)
            result.addAll(optionGroup.allOptions());
        return result;
    }

    private CliOption findOption(String name) {
        return allOptions().stream().filter(option -> option._names.contains(name)).findFirst().orElse(null);
    }

    private CliApp findSubcommand(String name) {
        return _subcommands.stream().filter(subcommand -> subcommand._name.equals(name)).findFirst().orElse(null);
    }

    private CommandSpec buildSpec(List<CliOption> inherited, Map<ArgSpec, CliOption> bindings,
            Map<CommandSpec, CliApp> apps) {
        CommandSpec spec = CommandSpec.create();
        if (!_name.isEmpty())
            spec.name(_name);
        apps.put(spec, this);

        List<CliOption> options = allOptions();
        for (CliOption option : inherited)
            if (findOption(option._names.getFirst()) == null)
                options.add(option);

        int positionalIndex = 0;
        for (CliOption option : options) {
            if (option.isPositional()) {
                PositionalParamSpec positional = buildPositional(option, positionalIndex++);
                spec.addPositional(positional);
                bindings.put(positional, option);
            } else {
                OptionSpec optionSpec = buildOption(option);
                spec.addOption(optionSpec);
                bindings.put(optionSpec, option);
            }
        }

        List<CliOption> passedDown = options.stream().filter(option -> !option.isPositional()).toList();
        for (CliApp subcommand : _subcommands)
            spec.addSubcommand(subcommand._name,
                    subcommand.buildSpec(subcommand._fallthrough ? passedDown : List.of(), bindings, apps));
        if (!_subcommands.isEmpty())
            spec.subcommandsRepeatable(true);

        return spec;
    }

    private static OptionSpec buildOption(CliOption option) {
        OptionSpec.Builder builder = OptionSpec.builder(option._names.toArray(String[]::new))
                .usageHelp(option._isHelp)
                .versionHelp(option._version != null);
        if (option._isFlag) {
            builder.type(boolean.class).arity("0..1"); // Allows "--flag=false".
        } else {
            builder.type(option._isVector ? List.class : String.class)
                    .auxiliaryTypes(String.class)
                    .arity(option._isVector ? "1..*" : "1");
        }
        return builder.build();
    }

    private static PositionalParamSpec buildPositional(CliOption option, int index) {
        return PositionalParamSpec.builder()
                .index(option._isVector ? index + "..*" : Integer.toString(index))
                .paramLabel(option._names.getFirst())
                .type(option._isVector ? List.class : String.class)
                .auxiliaryTypes(String.class)
                .arity(option._isVector ? "0..*" : "0..1") // Required arguments are checked in checkRequirements.
                .build();
    }

    private record DottedArgument(List<CliApp> path, CliOption option, List<String> values) {}

    // Resolves "sub.option" against this command and the commands it falls through to.
    private DottedArgument findDotted(String name) {
        for (CliApp app = this; app != null; app = app._fallthrough ? app._parent : null) {
            if (app.findOption("--" + name) != null)
                return null;
            DottedArgument result = app.findDottedInSubcommands(name);
            if (result != null)
                return result;
        }
        return null;
    }

    private DottedArgument findDottedInSubcommands(String name) {
        int dot = name.indexOf('.', 1);
        CliApp subcommand = dot < 0 ? null : findSubcommand(name.substring(0, dot));
        if (subcommand == null || dot + 1 == name.length())
            return null;

        String rest = name.substring(dot + 1);
        CliOption option = subcommand.findOption(rest.length() > 1 ? "--" + rest : "-" + rest);
        if (option != null)
            return new DottedArgument(new ArrayList<>(List.of(subcommand)), option, new ArrayList<>());

        DottedArgument result = subcommand.findDottedInSubcommands(rest);
        if (result != null)
            result.path().addFirst(subcommand);
        return result;
    }

    private CliApp findVisibleSubcommand(String name) {
        for (CliApp app = this; app != null; app = app._parent)
            if (app.findSubcommand(name) != null)
                return app.findSubcommand(name);
        return null;
    }

    // Translates what CLI11 accepts into what picocli understands the same way. "--sub.option" arguments are moved
    // into "dotted", as picocli can't handle them.
    private String[] normalizeArguments(String[] args, List<DottedArgument> dotted) {
        Set<String> names = new HashSet<>();
        Set<String> valueNames = new HashSet<>();
        collectNames(names, valueNames);

        List<String> result = new ArrayList<>(args.length);
        CliApp current = this;
        boolean expectsValue = false;
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (!expectsValue && arg.equals("--")) {
                result.addAll(Arrays.asList(args).subList(i, args.length));
                break;
            }

            if (OePath.IS_WINDOWS && !expectsValue && arg.length() > 1 && arg.startsWith("/")) { // "/name:value".
                int colon = arg.indexOf(':');
                String bare = arg.substring(1, colon < 0 ? arg.length() : colon);
                String name = names.contains("--" + bare) ? "--" + bare
                        : bare.length() == 1 && names.contains("-" + bare) ? "-" + bare : null;
                if (name != null)
                    arg = colon < 0 ? name : name + "=" + arg.substring(colon + 1);
            }

            if (!expectsValue && arg.startsWith("--")) {
                int equals = arg.indexOf('=');
                DottedArgument argument = current.findDotted(arg.substring(2, equals < 0 ? arg.length() : equals));
                if (argument != null) {
                    CliOption option = argument.option();
                    if (equals >= 0) {
                        argument.values().add(arg.substring(equals + 1));
                    } else if (option._isFlag) {
                        argument.values().add("true");
                    } else if (i + 1 < args.length) {
                        argument.values().add(args[++i]);
                    } else {
                        throw new OeException("{}: 1 required {} missing", arg, option._typeName);
                    }
                    while (option._isVector && i + 1 < args.length && !args[i + 1].startsWith("-")
                            && current.findVisibleSubcommand(args[i + 1]) == null)
                        argument.values().add(args[++i]);
                    dotted.add(argument);
                    continue;
                }
            }

            if (!expectsValue && current.findVisibleSubcommand(arg) != null)
                current = current.findVisibleSubcommand(arg);

            boolean isFlag = !expectsValue && names.contains(arg) && !valueNames.contains(arg);
            expectsValue = !expectsValue && valueNames.contains(arg);
            result.add(isFlag ? arg + "=true" : arg); // picocli would take a following "false" as the flag value.
        }
        return result.toArray(String[]::new);
    }

    private void collectNames(Set<String> names, Set<String> valueNames) {
        for (CliOption option : allOptions()) {
            if (option.isPositional())
                continue;
            names.addAll(option._names);
            if (!option._isFlag)
                valueNames.addAll(option._names);
        }
        for (CliApp subcommand : _subcommands)
            subcommand.collectNames(names, valueNames);
    }

    // A broken config file is reported only if the command line doesn't ask for help or the version.
    private OeException readConfig(Map<CliOption, List<String>> values) {
        CliOption config = _options.stream().filter(option -> option._isConfig).findFirst().orElse(null);
        if (config == null)
            return null;

        boolean given = values.containsKey(config);
        String variable = config._envname.isEmpty() ? null : _environment.apply(config._envname);
        List<String> files = given ? values.get(config)
                : variable != null && !variable.isEmpty() ? List.of(variable)
                : config._defaultValue != null ? List.of(config._defaultValue) : List.of();
        if (files.isEmpty() || files.getFirst().isEmpty())
            return config._required ? new OeException("A config file is required but none was given") : null;

        for (String file : files.reversed()) { // Later files take precedence.
            try {
                applyConfig(values, CliConfig.parse(Files.readAllLines(OePath.of(file).toNio())));
            } catch (IOException | InvalidPathException e) {
                if (config._required || given)
                    return new OeException(e, "Could not read config file: {}", file);
            }
        }
        return null;
    }

    private void applyConfig(Map<CliOption, List<String>> values, List<CliConfig.Item> items) {
        for (CliConfig.Item item : items) {
            CliApp app = this;
            for (int i = 0; app != null && i < item.parents().size(); i++)
                app = app.findSubcommand(item.parents().get(i));
            if (app == null)
                continue; // Unknown entries are ignored, as in CLI11 by default.

            CliOption option = app.findOption("--" + item.name());
            if (option == null && item.name().length() == 1)
                option = app.findOption("-" + item.name());
            if (option == null)
                option = app.findOption(item.name());
            if (option == null)
                continue;

            if (option._isHelp || option._isHelpAll || option._isConfig || option._version != null)
                throw new OeException("{}: This option is not allowed in a config file", item.name());
            if (option._isFlag && item.inputs().size() > 1)
                throw new OeException("{}: Too many inputs for a flag", item.name());
            values.putIfAbsent(option, new ArrayList<>(item.inputs()));
        }
    }

    private void readEnvironment(Map<CliOption, List<String>> values, Set<CliApp> usedApps,
            Function<String, String> environment) {
        for (CliOption option : allOptions()) {
            if (option._envname.isEmpty() || values.containsKey(option))
                continue;
            String value = environment.apply(option._envname);
            if (value != null && !value.isEmpty()
                    && option._validators.stream().allMatch(validator -> validator.validate(value).isEmpty()))
                values.put(option, new ArrayList<>(List.of(value)));
        }

        for (CliApp subcommand : _subcommands)
            if (usedApps.contains(subcommand) || subcommand.allOptions().stream().anyMatch(values::containsKey))
                subcommand.readEnvironment(values, usedApps, environment);
    }

    private void assignOptions(Map<CliOption, List<String>> values) {
        for (CliOption option : allOptions()) {
            List<String> optionValues = values.get(option);
            if (optionValues == null)
                continue;

            if (!option._isFlag && !option._isVector && !option._isConfig && optionValues.size() > 1)
                throw new OeException("{}: At most 1 value is allowed, got {}", option.displayName(),
                        optionValues.size());
            for (String value : optionValues) {
                for (CliValidator validator : option._validators) {
                    String error = validator.validate(value);
                    if (!error.isEmpty())
                        throw new OeException("{}: {}", option.displayName(), error);
                }
            }
            option.assign(optionValues);
        }

        for (CliApp subcommand : _subcommands)
            subcommand.assignOptions(values);
    }

    private void checkRequirements(Map<CliOption, List<String>> values, Set<CliApp> parsedApps,
            Set<CliApp> usedApps) {
        for (CliOption option : allOptions())
            if (option._required && !values.containsKey(option))
                throw new OeException("{} is required", option.displayName());
        if (_requireSubcommand && _subcommands.stream().noneMatch(usedApps::contains))
            throw new OeException("A subcommand is required");

        for (CliApp subcommand : _subcommands)
            if (parsedApps.contains(subcommand))
                subcommand.checkRequirements(values, parsedApps, usedApps);
    }

    private void runCallbacks(Set<CliApp> usedApps, boolean hasArguments) {
        for (CliApp used : usedApps)
            if (used._parent == this)
                used.runCallbacks(usedApps, hasArguments);

        if (_callback != null && (_parent != null || hasArguments))
            _callback.run();
    }

    private static String typeName(Class<?> type) {
        if (type == int.class || type == Integer.class || type == long.class || type == Long.class)
            return "INT";
        if (type == float.class || type == Float.class || type == double.class || type == Double.class)
            return "FLOAT";
        if (type == boolean.class || type == Boolean.class)
            return "BOOLEAN";
        return type.isEnum() ? "ENUM" : "TEXT";
    }

    private static <T> Function<String, T> converter(Class<T> type) {
        if (type == OePath.class)
            return value -> type.cast(OePath.of(value));
        return value -> Serialization.fromString(type, value);
    }

    private static <T> T convert(String name, String value, Function<String, ? extends T> converter) {
        try {
            return converter.apply(value);
        } catch (RuntimeException e) {
            throw new OeException(e, "Could not convert: {} = {}", name, value);
        }
    }

    private static boolean parseFlag(String name, String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "", "true", "on", "yes", "1", "t", "y", "+", "enable" -> true;
            case "false", "off", "no", "0", "f", "n", "-", "disable" -> false;
            default -> throw new OeException("Could not convert: {} = {}", name, value);
        };
    }
}
