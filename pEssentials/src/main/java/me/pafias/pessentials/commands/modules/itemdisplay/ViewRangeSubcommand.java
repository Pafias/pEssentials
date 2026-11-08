package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class ViewRangeSubcommand extends ItemDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser();

    public ViewRangeSubcommand() {
        super("<multiplier>", "How far away the display can be seen from, 1 is 64 blocks", "viewrange", "range");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        requireArgs(parsed, 1, label);
        final float range = number(parsed.arg(1));
        final ItemDisplay display = requireDisplay(player);
        if (display == null) return;
        display.setViewRange(range);
        player.sendActionBar(CC.t("&6Display view range: &b" + format(range) + " &7(" + Math.round(range * 64) + " blocks)"));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        final ItemDisplay display = args.length == 2 ? resolveDisplay(player) : null;
        return display == null ? Collections.emptyList() : current(format(display.getViewRange()), args[1]);
    }

}
