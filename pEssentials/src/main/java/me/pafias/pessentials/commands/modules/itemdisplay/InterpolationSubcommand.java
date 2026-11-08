package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;

public class InterpolationSubcommand extends ItemDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser();

    public InterpolationSubcommand() {
        super("<ticks>", "Animate scaling, rotating and offsetting over this many ticks, 0 is instant", "interpolation", "animate");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        requireArgs(parsed, 1, label);
        final int ticks = wholeNumber(parsed.arg(1), 0, Integer.MAX_VALUE);
        final ItemDisplay display = requireDisplay(player);
        if (display == null) return;
        display.setInterpolationDuration(ticks);
        player.sendActionBar(CC.t("&6Display transformation changes now take &b" + ticks + " &6ticks"));
    }

}
