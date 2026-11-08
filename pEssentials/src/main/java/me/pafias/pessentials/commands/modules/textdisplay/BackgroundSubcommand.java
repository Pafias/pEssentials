package me.pafias.pessentials.commands.modules.textdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ArgumentException;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BackgroundSubcommand extends TextDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser();

    public BackgroundSubcommand() {
        super("<color|#rrggbb|#aarrggbb> | none | default", "The box behind the text", "background", "bg");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        requireArgs(parsed, 1, label);
        final String arg = parsed.arg(1);
        final boolean useDefault = arg.equalsIgnoreCase("default");
        final Color color = useDefault ? null : arg.equalsIgnoreCase("none") ? argb(0) : parseColor(arg);
        final TextDisplay display = requireDisplay(player);
        if (display == null) return;
        // The default background overrides any color, so it can't stay on when setting one
        display.setDefaultBackground(useDefault);
        display.setBackgroundColor(color);
        player.sendActionBar(CC.t("&6Display background: &b" + describe(display)));
    }

    private static Color parseColor(String arg) {
        if (!arg.startsWith("#")) {
            return parseEnum(DyeColor.class, arg).getColor();
        }
        final String hex = arg.substring(1);
        try {
            if (hex.length() == 6) return Color.fromRGB(Integer.parseInt(hex, 16));
            if (hex.length() == 8) return argb(Integer.parseUnsignedInt(hex, 16));
        } catch (NumberFormatException ignored) {
        }
        throw new ArgumentException("Invalid color: " + arg + " (use #rrggbb or #aarrggbb)");
    }

    private static Color argb(int value) {
        try {
            return Color.fromARGB(value);
        } catch (NoSuchMethodError ex) {
            throw new ArgumentException("Transparent backgrounds aren't supported on this server version.");
        }
    }

    static String describe(TextDisplay display) {
        if (display.isDefaultBackground()) return "default";
        final Color color = display.getBackgroundColor();
        if (color == null) return "default";
        return color.getAlpha() == 0 ? "none" : String.format("#%02x%06x", color.getAlpha(), color.asRGB());
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        if (args.length != 2) return Collections.emptyList();
        final List<String> options = new ArrayList<>(List.of("none", "default"));
        options.addAll(enumNames(DyeColor.class));
        return filter(options, args[1]);
    }

}
