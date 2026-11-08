package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;

public class TeleportDurationSubcommand extends ItemDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser();

    public TeleportDurationSubcommand() {
        super("<ticks>", "Glide to new positions over this many ticks (0 to 59) instead of jumping", "teleportduration", "glide");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        requireArgs(parsed, 1, label);
        final int ticks = wholeNumber(parsed.arg(1), 0, 59);
        final ItemDisplay display = requireDisplay(player);
        if (display == null) return;
        try {
            display.setTeleportDuration(ticks);
        } catch (NoSuchMethodError ex) {
            player.sendMessage(CC.t("&cThis needs Minecraft 1.20.2 or newer."));
            return;
        }
        player.sendActionBar(CC.t("&6Display moves now take &b" + ticks + " &6ticks"));
    }

}
