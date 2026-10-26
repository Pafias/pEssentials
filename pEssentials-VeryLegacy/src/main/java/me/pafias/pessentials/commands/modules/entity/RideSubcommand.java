package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.entity.*;

import java.util.*;

public class RideSubcommand extends EntitySubcommand {

    public RideSubcommand() {
        super("[-d] [-p]", "Ride on (or dismount -d) an entity (-p excludes players)", "ride", "r");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Flags flags = Flags.parse(args);
        if (flags.has("d", "dismount")) {
            if (!player.isInsideVehicle()) {
                player.sendMessage(CC.t("&cYou are not riding anything."));
                return;
            }
            player.leaveVehicle();
            return;
        }
        final Entity selected = getSelected(player);
        final Entity entity = selected != null && !isInStack(player, selected) ? selected : closest(player, flags.has("p", "no-players"), null);
        if (entity == null) {
            player.sendMessage(CC.t("&cNo entity found."));
            return;
        }
        entity.setPassenger(player);
        Reflection.sendActionbar(player, CC.t("&6Now riding: &b" + entity));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? filter(Arrays.asList("-d", "-p"), args[1]) : Collections.<String>emptyList();
    }

}
