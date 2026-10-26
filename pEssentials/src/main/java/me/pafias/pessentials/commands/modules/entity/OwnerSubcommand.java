package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.CC;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;

import java.util.Collections;
import java.util.List;

public class OwnerSubcommand extends EntitySubcommand {

    public OwnerSubcommand() {
        super("[player]", "Set the owner of an entity", "owner");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        if (!(entity instanceof Tameable tameable)) {
            player.sendMessage(CC.t("&cThis (type of) entity cannot have an owner."));
            return;
        }
        final Player owner;
        if (args.length >= 2) {
            owner = plugin.getServer().getPlayer(args[1]);
            if (owner == null) {
                player.sendMessage(CC.t("&cPlayer not found!"));
                return;
            }
        } else {
            owner = null;
        }
        tameable.setOwner(owner);
        if (owner == null) {
            player.sendActionBar(CC.t("&6Entity owner removed."));
        } else {
            player.sendActionBar(CC.t("&6Entity owner set to " + owner.getName() + "."));
        }
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? RandomUtils.tabCompletePlayers(player, args[1]) : Collections.emptyList();
    }

}
