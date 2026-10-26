package me.pafias.pessentials.commands.modules.entity;

import me.pafias.putils.CC;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class CloneSubcommand extends EntitySubcommand {

    public CloneSubcommand() {
        super("", "Clone an entity", "clone", "copy");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        Entity clone;
        try {
            clone = entity.copy(player.getLocation());
        } catch (Throwable ex) {
            // Entity#copy isn't available on older servers, so copy the basics by hand
            clone = player.getWorld().spawnEntity(player.getLocation(), entity.getType());
            clone.setCustomName(entity.getCustomName());
            clone.setCustomNameVisible(entity.isCustomNameVisible());
            clone.setGlowing(entity.isGlowing());
            clone.setGravity(entity.hasGravity());
            clone.setInvulnerable(entity.isInvulnerable());
            clone.setSilent(entity.isSilent());
            if (entity instanceof Ageable ageable && clone instanceof Ageable cloneAgeable) {
                cloneAgeable.setAge(ageable.getAge());
            }
        }
        if (clone == null) {
            player.sendMessage(CC.t("&cFailed to clone entity."));
            return;
        }
        player.sendActionBar(CC.t("&6Cloned: &b" + clone.getName()));
    }

}
