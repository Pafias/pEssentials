package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.Reflection;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.LCC;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Creature;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class TargetSubcommand extends EntitySubcommand {

    public TargetSubcommand() {
        super("[player]", "Set the target of an entity", "target");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        if (!(entity instanceof Creature) && !isMob(entity)) {
            player.sendMessage(LCC.t("&cThis (type of) entity cannot have a target."));
            return;
        }
        final Player target;
        if (args.length >= 2) {
            target = plugin.getServer().getPlayer(args[1]);
            if (target == null) {
                player.sendMessage(LCC.t("&cPlayer not found!"));
                return;
            }
        } else {
            target = null;
        }
        if (entity instanceof Creature)
            // Creature has had setTarget since forever, Mob only since 1.13
            ((Creature) entity).setTarget(target);
        else
            ((Mob) entity).setTarget(target);
        if (target == null) {
            Reflection.sendActionbar(player, LCC.t("&6Entity target removed."));
        } else {
            Reflection.sendActionbar(player, LCC.t("&6Entity target set to " + target.getName() + "."));
        }
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? RandomUtils.tabCompletePlayers(player, args[1]) : Collections.emptyList();
    }

}
