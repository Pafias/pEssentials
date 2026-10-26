package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.entity.*;

import java.util.*;

public class CloneSubcommand extends EntitySubcommand {

    public CloneSubcommand() {
        super("", "Clone an entity", "clone", "copy");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        if (!entity.getType().isSpawnable()) {
            player.sendMessage(CC.t("&cThis (type of) entity can't be cloned."));
            return;
        }
        // No Entity#copy on this version, so copy the basics by hand
        final Entity clone = player.getWorld().spawnEntity(player.getLocation(), entity.getType());
        if (clone == null) {
            player.sendMessage(CC.t("&cFailed to clone entity."));
            return;
        }
        if (entity instanceof LivingEntity && clone instanceof LivingEntity) {
            ((LivingEntity) clone).setCustomName(((LivingEntity) entity).getCustomName());
            ((LivingEntity) clone).setCustomNameVisible(((LivingEntity) entity).isCustomNameVisible());
        }
        if (entity instanceof Ageable && clone instanceof Ageable)
            ((Ageable) clone).setAge(((Ageable) entity).getAge());
        Reflection.sendActionbar(player, CC.t("&6Cloned: &b" + clone.getType().name().toLowerCase(Locale.ROOT)));
    }

}
