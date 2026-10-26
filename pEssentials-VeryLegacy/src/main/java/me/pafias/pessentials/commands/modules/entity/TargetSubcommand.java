package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.entity.*;

import java.util.*;

public class TargetSubcommand extends EntitySubcommand {

    public TargetSubcommand() {
        super("[player]", "Make an entity target someone (or no one)", "target");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        if (!(entity instanceof Creature)) {
            player.sendMessage(CC.t("&cThis (type of) entity cannot have a target."));
            return;
        }
        Player target = null;
        if (args.length >= 2) {
            target = plugin.getServer().getPlayer(args[1]);
            if (target == null) {
                player.sendMessage(CC.t("&cPlayer not found!"));
                return;
            }
        }
        ((Creature) entity).setTarget(target);
        Reflection.sendActionbar(player, CC.t(target == null ? "&6Entity target removed." : "&6Entity target set to " + target.getName() + "."));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? players(player, args[1]) : Collections.<String>emptyList();
    }

}
