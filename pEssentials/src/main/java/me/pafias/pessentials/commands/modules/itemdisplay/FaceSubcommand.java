package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;

public class FaceSubcommand extends ItemDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser();

    public FaceSubcommand() {
        super("[yaw] [pitch]", "Turn the whole display to face you, or a direction", "face", "turn");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        final float yaw = parsed.size() >= 2 ? number(parsed.arg(1)) : player.getLocation().getYaw() + 180;
        final float pitch = parsed.size() >= 3 ? number(parsed.arg(2)) : 0;
        final ItemDisplay display = requireDisplay(player);
        if (display == null) return;
        display.setRotation(yaw, pitch);
        player.sendActionBar(CC.t("&6Display facing: &b" + format(display.getLocation().getYaw()) + " " + format(display.getLocation().getPitch())));
    }

}
