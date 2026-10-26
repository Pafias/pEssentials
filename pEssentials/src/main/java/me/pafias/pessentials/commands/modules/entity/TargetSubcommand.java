package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.CC;
import org.bukkit.entity.Entity;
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
        if (!(entity instanceof Mob mob)) {
            player.sendMessage(CC.t("&cThis (type of) entity cannot have a target."));
            return;
        }
        final Player target;
        if (args.length >= 2) {
            target = plugin.getServer().getPlayer(args[1]);
            if (target == null) {
                player.sendMessage(CC.t("&cPlayer not found!"));
                return;
            }
        } else {
            target = null;
        }
        mob.setTarget(target);
        if (target == null) {
            player.sendActionBar(CC.t("&6Entity target removed."));
        } else {
            player.sendActionBar(CC.t("&6Entity target set to " + target.getName() + "."));
        }
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? RandomUtils.tabCompletePlayers(player, args[1]) : Collections.emptyList();
    }

}
