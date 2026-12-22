package org.jenroth.tools.lodtool;

import org.jenroth.library.cli.CliApp;
import org.jenroth.library.cli.CliValidator;
import org.jenroth.utility.system.OePath;

public final class LodToolOptions {
    public enum Subcommand {
        SUBCOMMAND_LS,
        SUBCOMMAND_CAT,
        SUBCOMMAND_EXTRACT,
        SUBCOMMAND_CONVERT,
        SUBCOMMAND_MAGIC,
    }

    public Subcommand subcommand = Subcommand.SUBCOMMAND_LS;
    public OePath path = OePath.EMPTY; // Input path, can point into an archive, as in "games.lod/d.odm".
    public OePath output = OePath.EMPTY; // Output path for extract & convert.
    public boolean helpPrinted = false; // True means that help message was already printed.
    public boolean raw = false; // Raw flag, shared by cat & extract.
    public OePath palettesLodPath = OePath.EMPTY; // Path to bitmaps.lod for sprite palettes.

    public static LodToolOptions parse(String[] args) {
        LodToolOptions result = new LodToolOptions();
        CliApp app = new CliApp(
                "Might & Magic lod/vid/snd archive manipulation tool.\n"
                + "\n"
                + "Paths can point into archives, as in 'data/games.lod/d.odm'.\n");

        app.set_help_flag("-h,--help", "Print help and exit.");
        app.require_subcommand();

        CliApp ls = result.addSubcommand(app, "ls", "List an archive.", Subcommand.SUBCOMMAND_LS);
        ls.add_option("ARCHIVE", OePath.class, value -> result.path = value, "Path to an archive.")
                .required().option_text(" ");

        CliApp cat = result.addSubcommand(app, "cat", "Write a file to stdout, decompressing it.",
                Subcommand.SUBCOMMAND_CAT);
        cat.add_flag("--raw", value -> result.raw = value, "Don't decompress.");
        cat.add_option("PATH", OePath.class, value -> result.path = value, "Path to a file.")
                .required().option_text(" ");

        CliApp extract = result.addSubcommand(app, "extract", "Extract an archive, decompressing its entries.",
                Subcommand.SUBCOMMAND_EXTRACT);
        extract.add_flag("--raw", value -> result.raw = value, "Don't decompress.");
        extract.add_option("ARCHIVE", OePath.class, value -> result.path = value,
                "Path to a LOD, VID or SND archive.").required().option_text(" ");
        extract.add_option("OUTPUT", OePath.class, value -> result.output = value,
                "Directory to extract to, created if needed.").required().option_text(" ");

        CliApp convert = result.addSubcommand(app, "convert",
                "Convert a file into a format given by the output extension, only png is supported.",
                Subcommand.SUBCOMMAND_CONVERT);
        convert.add_option("--palettes-lod-path", OePath.class, value -> result.palettesLodPath = value,
                "Path to bitmaps.lod to use for sprite palettes.")
                .check(CliValidator.ExistingFile).option_text("PATH");
        convert.add_option("PATH", OePath.class, value -> result.path = value,
                "Path to an image, a sprite, a palette or a font.").required().option_text(" ");
        convert.add_option("OUTPUT", OePath.class, value -> result.output = value, "Path to the output file.")
                .required().option_text(" ");

        CliApp magic = result.addSubcommand(app, "magic", "Print the format of a file.", Subcommand.SUBCOMMAND_MAGIC);
        magic.add_option("PATH", OePath.class, value -> result.path = value, "Path to a file.")
                .required().option_text(" ");

        result.helpPrinted = app.parse(args);
        return result;
    }

    private CliApp addSubcommand(CliApp app, String name, String description, Subcommand value) {
        return app.<Subcommand>add_subcommand(name, description, target -> subcommand = target, value).fallthrough();
    }
}
