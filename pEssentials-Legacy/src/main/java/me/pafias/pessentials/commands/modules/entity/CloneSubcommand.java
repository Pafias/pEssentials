package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.LCC;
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
        // Entity#copy is newer than anything this version runs on, so copy the basics by hand
        final Entity clone = player.getWorld().spawnEntity(player.getLocation(), entity.getType());
        if (clone == null) {
            player.sendMessage(LCC.t("&cFailed to clone entity."));
            return;
        }
        clone.setCustomName(entity.getCustomName());
        clone.setCustomNameVisible(entity.isCustomNameVisible());
        if (entity instanceof Ageable && clone instanceof Ageable) {
            ((Ageable) clone).setAge(((Ageable) entity).getAge());
        }
        try {
            clone.setGlowing(entity.isGlowing());
            clone.setInvulnerable(entity.isInvulnerable());
            clone.setSilent(entity.isSilent());
            clone.setGravity(entity.hasGravity());
        } catch (LinkageError ignored) {
            // These are 1.9 and 1.10+
        }
        Reflection.sendActionbar(player, LCC.t("&6Cloned: &b" + clone.getName()));
    }

}
