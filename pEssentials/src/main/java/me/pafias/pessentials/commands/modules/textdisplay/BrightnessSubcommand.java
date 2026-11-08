package me.pafias.pessentials.commands.modules.textdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class BrightnessSubcommand extends TextDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser();

    public BrightnessSubcommand() {
        super("<block light> [sky light] | reset", "Light the display up regardless of its surroundings, 0 to 15", "brightness", "light");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        requireArgs(parsed, 1, label);
        final Display.Brightness brightness;
        if (parsed.arg(1).equalsIgnoreCase("reset")) {
            brightness = null;
        } else {
            final int block = wholeNumber(parsed.arg(1), 0, 15);
            brightness = new Display.Brightness(block, parsed.size() >= 3 ? wholeNumber(parsed.arg(2), 0, 15) : block);
        }
        final TextDisplay display = requireDisplay(player);
        if (display == null) return;
        display.setBrightness(brightness);
        player.sendActionBar(CC.t("&6Display brightness: &b" + (brightness == null
                ? "from its surroundings"
                : brightness.getBlockLight() + " block, " + brightness.getSkyLight() + " sky")));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? filter(List.of("reset", "15"), args[1]) : Collections.emptyList();
    }

}
