package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class MoveSubcommand extends ItemDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser();

    public MoveSubcommand() {
        super("<x> <y> <z> | here", "Move the display by some blocks, or to where you're standing", "move", "tp");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        requireArgs(parsed, 1, label);
        final boolean here = parsed.arg(1).equalsIgnoreCase("here");
        if (!here) {
            requireArgs(parsed, 3, label);
        }
        final ItemDisplay display = requireDisplay(player);
        if (display == null) return;
        final Location location = display.getLocation();
        if (here) {
            final Location standing = player.getLocation();
            location.setWorld(standing.getWorld());
            location.setX(standing.getX());
            location.setY(standing.getY());
            location.setZ(standing.getZ());
        } else {
            location.add(number(parsed.arg(1)), number(parsed.arg(2)), number(parsed.arg(3)));
        }
        display.teleport(location);
        player.sendActionBar(CC.t(String.format("&6Display moved to &b%.2f %.2f %.2f", location.getX(), location.getY(), location.getZ())));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? filter(List.of("here"), args[1]) : Collections.emptyList();
    }

}
