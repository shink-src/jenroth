package org.jenroth.library.cli;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import org.jenroth.utility.string.Format;
import org.jenroth.utility.system.OePath;

/**
 * Check of a command line value, the counterpart of {@code CLI::Validator}.
 */
@FunctionalInterface
public interface CliValidator {
    CliValidator ExistingFile = described("FILE", value -> {
        if (!exists(value))
            return Format.format("File does not exist: {}", value);
        return isDirectory(value) ? Format.format("File is actually a directory: {}", value) : "";
    });

    CliValidator ExistingDirectory = described("DIR", value -> {
        if (!exists(value))
            return Format.format("Directory does not exist: {}", value);
        return isDirectory(value) ? "" : Format.format("Directory is actually a file: {}", value);
    });

    CliValidator ExistingPath = described("PATH(existing)",
            value -> exists(value) ? "" : Format.format("Path does not exist: {}", value));

    CliValidator NonexistentPath = described("PATH(non-existing)",
            value -> exists(value) ? Format.format("Path already exists: {}", value) : "");

    /**
     * @return                              Error message, or an empty string if the value is fine.
     */
    String validate(String value);

    /**
     * @return                              Text appended to the value type in the help message.
     */
    default String description() {
        return "";
    }

    private static CliValidator described(String description, CliValidator validator) {
        return new CliValidator() {
            @Override
            public String validate(String value) {
                return validator.validate(value);
            }

            @Override
            public String description() {
                return description;
            }
        };
    }

    private static boolean exists(String value) {
        if (value.isEmpty())
            return false;
        try {
            return Files.exists(OePath.of(value).toNio());
        } catch (InvalidPathException e) {
            return false;
        }
    }

    private static boolean isDirectory(String value) {
        return Files.isDirectory(OePath.of(value).toNio());
    }
}
