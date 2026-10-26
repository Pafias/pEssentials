package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.Reflection;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.LCC;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class LeashSubcommand extends EntitySubcommand {

    public LeashSubcommand() {
        super("[player]", "Leash an entity to you or someone (again to unleash)", "leash", "lead");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        if (!(entity instanceof LivingEntity)) {
            player.sendMessage(LCC.t("&cThis (type of) entity cannot be leashed."));
            return;
        }
        final LivingEntity livingEntity = (LivingEntity) entity;
        final Player holder;
        if (args.length >= 2) {
            holder = plugin.getServer().getPlayer(args[1]);
            if (holder == null) {
                player.sendMessage(LCC.t("&cPlayer not found!"));
                return;
            }
        } else if (livingEntity.isLeashed()) {
            livingEntity.setLeashHolder(null);
            Reflection.sendActionbar(player, LCC.t("&6Entity unleashed."));
            return;
        } else {
            holder = player;
        }
        if (!livingEntity.setLeashHolder(holder)) {
            player.sendMessage(LCC.t("&cThis (type of) entity cannot be leashed."));
            return;
        }
        Reflection.sendActionbar(player, LCC.t("&6Entity leashed to " + holder.getName() + "."));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? RandomUtils.tabCompletePlayers(player, args[1]) : Collections.emptyList();
    }

}
