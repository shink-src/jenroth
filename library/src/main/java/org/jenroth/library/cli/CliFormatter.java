package org.jenroth.library.cli;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Formatter of help messages, the counterpart of {@code CLI::Formatter}.
 */
final class CliFormatter {
    private static final int COLUMN_WIDTH = 30;

    /**
     * @param app                           Command to describe.
     * @param name                          Command line that leads to the command.
     * @param all                           Whether to describe the subcommands in full.
     * @return                              Help message.
     */
    static String help(CliApp app, String name, boolean all) {
        StringBuilder out = new StringBuilder();
        out.append(description(app));
        out.append(usage(app, name));
        out.append(positionals(app));
        out.append(groups(app, false));
        out.append(subcommands(app, all));
        return out.toString();
    }

    private static String description(CliApp app) {
        return app._description.isEmpty() ? "" : app._description + "\n";
    }

    private static String usage(CliApp app, String name) {
        StringBuilder out = new StringBuilder("Usage:");
        if (!name.isEmpty())
            out.append(' ').append(name);
        if (app._options.stream().anyMatch(option -> !option.isPositional()))
            out.append(" [OPTIONS]");

        for (CliOption option : app._options) {
            if (!option.isPositional())
                continue;
            String usage = (option._group.isEmpty() ? "" : option._names.getFirst())
                    + (option._isVector ? "..." : "");
            out.append(' ').append(option._required ? usage : "[" + usage + "]");
        }

        if (!app._subcommands.isEmpty())
            out.append(app._requireSubcommand ? " SUBCOMMAND" : " [SUBCOMMAND]");
        return out.append('\n').toString();
    }

    private static String positionals(CliApp app) {
        StringBuilder out = new StringBuilder();
        for (CliOption option : app._options)
            if (option.isPositional() && !option._group.isEmpty())
                out.append(option(option));
        return out.isEmpty() ? "" : "\nPositionals:\n" + out;
    }

    private static String groups(CliApp app, boolean expanded) {
        List<String> names = app._options.stream().map(option -> option._group).distinct().toList();

        StringBuilder out = new StringBuilder();
        for (String group : names) {
            StringBuilder options = new StringBuilder();
            for (CliOption option : app._options)
                if (option._group.equals(group) && !option.isPositional()
                        && !(expanded && (option._isHelp || option._isHelpAll)))
                    options.append(option(option));

            if (group.isEmpty() || options.isEmpty())
                continue;
            out.append('\n').append(group).append(":\n").append(options);
            if (!group.equals(names.getLast()))
                out.append('\n');
        }
        return out.toString();
    }

    private static String subcommands(CliApp app, boolean all) {
        StringBuilder out = new StringBuilder();
        for (CliApp optionGroup : app._optionGroups)
            if (!optionGroup._group.isEmpty())
                out.append(expanded(optionGroup));

        Map<String, String> groups = new LinkedHashMap<>(); // Group names are compared ignoring case.
        for (CliApp subcommand : app._subcommands)
            if (!subcommand._group.isEmpty())
                groups.putIfAbsent(subcommand._group.toLowerCase(Locale.ROOT), subcommand._group);

        for (String group : groups.values()) {
            out.append('\n').append(group).append(":\n");
            for (CliApp subcommand : app._subcommands) {
                if (!subcommand._group.equalsIgnoreCase(group))
                    continue;
                if (all) {
                    out.append(expanded(subcommand)).append('\n');
                } else {
                    out.append(entry(subcommand._name, subcommand._description));
                }
            }
        }
        return out.toString();
    }

    private static String expanded(CliApp app) {
        StringBuilder out = new StringBuilder();
        out.append(app._name.isEmpty() ? "[Option Group: " + app._group + "]" : app._name).append('\n');
        out.append(description(app));
        out.append(positionals(app));
        out.append(groups(app, true));
        out.append(subcommands(app, false));

        String result = out.toString().replace("\n\n", "\n");
        result = result.substring(0, result.length() - 1);
        return result.replace("\n", "\n  ") + "\n";
    }

    private static String option(CliOption option) {
        StringBuilder name = new StringBuilder();
        if (option.isPositional()) {
            name.append(option._names.getFirst());
        } else {
            // Short names go first.
            name.append(String.join(",", option._names.stream()
                    .sorted((l, r) -> Boolean.compare(l.startsWith("--"), r.startsWith("--")))
                    .toList()));
        }

        if (option._optionText != null) {
            name.append(' ').append(option._optionText);
        } else {
            if (!option._isFlag) {
                name.append(' ').append(option._typeName);
                for (CliValidator validator : option._validators)
                    if (!validator.description().isEmpty())
                        name.append(':').append(validator.description());
                if (option._defaultValue != null)
                    name.append(" [").append(option._defaultValue).append("] ");
                if (option._isVector)
                    name.append(" ...");
                if (option._required)
                    name.append(" REQUIRED");
            }
            if (!option._envname.isEmpty())
                name.append(" (Env:").append(option._envname).append(')');
        }

        return entry(name.toString(), option._description);
    }

    private static String entry(String name, String description) {
        String padded = "  " + name;
        StringBuilder out = new StringBuilder(padded);
        out.repeat(' ', Math.max(0, COLUMN_WIDTH - padded.length()));
        if (!description.isEmpty()) {
            if (padded.length() >= COLUMN_WIDTH)
                out.append('\n').repeat(' ', COLUMN_WIDTH);
            out.append(description.replace("\n", "\n" + " ".repeat(COLUMN_WIDTH)));
        }
        return out.append('\n').toString();
    }

    private CliFormatter() {}
}
