package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.pessentials.commands.CommonOptions;
import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ArgumentException;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class GlowSubcommand extends ItemDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser(CommonOptions.on(), CommonOptions.off());

    public GlowSubcommand() {
        super("[color|#rrggbb] " + PARSER.usage(), "Toggle the glowing outline, or turn it on in a color", "glow", "glowing");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        final Color color = parsed.size() >= 2 ? parseColor(parsed.arg(1)) : null;
        final ItemDisplay display = requireDisplay(player);
        if (display == null) return;
        if (color != null) {
            display.setGlowColorOverride(color);
            display.setGlowing(true);
        } else {
            display.setGlowing(CommonOptions.toggle(parsed, display.isGlowing()));
        }
        player.sendActionBar(CC.t("&6Display glowing: &r" + (display.isGlowing() ? "&aON" : "&cOFF")
                + (display.isGlowing() && display.getGlowColorOverride() != null ? " &7(" + hex(display.getGlowColorOverride()) + ")" : "")));
    }

    private static Color parseColor(String arg) {
        if (arg.startsWith("#")) {
            try {
                return Color.fromRGB(Integer.parseInt(arg.substring(1), 16));
            } catch (IllegalArgumentException ex) {
                throw new ArgumentException("Invalid color: " + arg + " (use #rrggbb)");
            }
        }
        return parseEnum(DyeColor.class, arg).getColor();
    }

    static String hex(Color color) {
        return String.format("#%06x", color.asRGB());
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return PARSER.complete(player, args, (index, current) -> index == 1 ? filter(enumNames(DyeColor.class), current) : Collections.emptyList());
    }

}
