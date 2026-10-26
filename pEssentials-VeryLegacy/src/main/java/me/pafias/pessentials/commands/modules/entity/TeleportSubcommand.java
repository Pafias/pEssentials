package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.entity.*;

import java.util.*;

public class TeleportSubcommand extends EntitySubcommand {

    public TeleportSubcommand() {
        super("<player>", "Teleport together with your entity to someone", "tp", "teleport");
    }

    @Override
    public void execute(final Player player, String label, String[] args) {
        if (args.length < 2) {
            player.sendMessage(CC.t("&c/" + label + " " + args[0] + " <player>"));
            return;
        }
        final Player target = plugin.getServer().getPlayer(args[1]);
        if (target == null) {
            player.sendMessage(CC.t("&cPlayer not found!"));
            return;
        }
        final Entity entity = player.getVehicle();
        player.teleport(target);
        if (entity != null) {
            entity.teleport(target);
            plugin.getServer().getScheduler().runTaskLater(plugin, new Runnable() {
                @Override
                public void run() {
                    entity.setPassenger(player);
                }
            }, 40);
        }
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? players(player, args[1]) : Collections.<String>emptyList();
    }

}
