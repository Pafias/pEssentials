package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.entity.*;

import java.util.*;

public class OwnerSubcommand extends EntitySubcommand {

    public OwnerSubcommand() {
        super("[player]", "Change the owner of a tameable entity", "owner", "tame");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        if (!(entity instanceof Tameable)) {
            player.sendMessage(CC.t("&cThis (type of) entity cannot have an owner."));
            return;
        }
        final Tameable tameable = (Tameable) entity;
        final Player owner = args.length >= 2 ? plugin.getServer().getPlayer(args[1]) : player;
        if (owner == null) {
            player.sendMessage(CC.t("&cPlayer not found!"));
            return;
        }
        tameable.setTamed(true);
        tameable.setOwner(owner);
        Reflection.sendActionbar(player, CC.t("&6Entity owner set to " + owner.getName() + "."));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? players(player, args[1]) : Collections.<String>emptyList();
    }

}
