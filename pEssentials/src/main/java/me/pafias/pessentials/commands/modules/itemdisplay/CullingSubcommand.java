package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;

public class CullingSubcommand extends ItemDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser();

    public CullingSubcommand() {
        super("<width> <height>", "The box that has to be on screen for the display to render, 0 0 always renders it", "culling", "bounds");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        requireArgs(parsed, 2, label);
        final float width = number(parsed.arg(1));
        final float height = number(parsed.arg(2));
        final ItemDisplay display = requireDisplay(player);
        if (display == null) return;
        display.setDisplayWidth(width);
        display.setDisplayHeight(height);
        player.sendActionBar(CC.t("&6Display culling box: &b" + format(width) + " &6wide, &b" + format(height) + " &6high"));
    }

}
