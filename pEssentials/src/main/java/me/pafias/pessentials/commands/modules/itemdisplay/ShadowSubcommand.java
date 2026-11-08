package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class ShadowSubcommand extends ItemDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser();

    public ShadowSubcommand() {
        super("<radius> [strength]", "Cast a shadow on the ground below, 0 removes it", "shadow");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        requireArgs(parsed, 1, label);
        final float radius = number(parsed.arg(1));
        final ItemDisplay display = requireDisplay(player);
        if (display == null) return;
        display.setShadowRadius(radius);
        if (parsed.size() >= 3) {
            display.setShadowStrength(number(parsed.arg(2)));
        }
        player.sendActionBar(CC.t("&6Display shadow: &b" + format(display.getShadowRadius()) + " &6radius, &b" + format(display.getShadowStrength()) + " &6strength"));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        final ItemDisplay display = args.length == 2 || args.length == 3 ? resolveDisplay(player) : null;
        if (display == null) return Collections.emptyList();
        return current(format(args.length == 2 ? display.getShadowRadius() : display.getShadowStrength()), args[args.length - 1]);
    }

}
