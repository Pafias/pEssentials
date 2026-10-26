package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.entity.*;

import java.util.*;

public class LeashSubcommand extends EntitySubcommand {

    public LeashSubcommand() {
        super("[player]", "Leash an entity to you or someone (again to unleash)", "leash", "lead");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        if (!(entity instanceof LivingEntity)) {
            player.sendMessage(CC.t("&cThis (type of) entity cannot be leashed."));
            return;
        }
        final LivingEntity livingEntity = (LivingEntity) entity;
        final Player holder;
        if (args.length >= 2) {
            holder = plugin.getServer().getPlayer(args[1]);
            if (holder == null) {
                player.sendMessage(CC.t("&cPlayer not found!"));
                return;
            }
        } else if (livingEntity.isLeashed()) {
            livingEntity.setLeashHolder(null);
            Reflection.sendActionbar(player, CC.t("&6Entity unleashed."));
            return;
        } else {
            holder = player;
        }
        if (!livingEntity.setLeashHolder(holder)) {
            player.sendMessage(CC.t("&cThis (type of) entity cannot be leashed."));
            return;
        }
        Reflection.sendActionbar(player, CC.t("&6Entity leashed to " + holder.getName() + "."));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? players(player, args[1]) : Collections.<String>emptyList();
    }

}
