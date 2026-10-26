package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.Material;
import org.bukkit.entity.*;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class SpawnSubcommand extends EntitySubcommand {

    public SpawnSubcommand() {
        super("[type] [-d]", "Spawns an entity with you on it, or not (-d)", "spawn", "s", "sv");
    }

    @Override
    public void execute(Player player, String label, String[] rawArgs) {
        final Flags flags = Flags.parse(rawArgs);
        final String[] args = flags.args();
        final EntityType type = args.length > 1 ? parseType(args[1]) : EntityType.HORSE;
        if (type == null || !type.isSpawnable()) {
            player.sendMessage(CC.t("&cInvalid entity!"));
            return;
        }
        final Entity entity = player.getWorld().spawnEntity(player.getLocation(), type);
        if (entity == null) {
            player.sendMessage(CC.t("&cFailed to spawn entity!"));
            return;
        }
        if (entity instanceof Tameable) {
            ((Tameable) entity).setTamed(true);
            ((Tameable) entity).setOwner(player);
        }
        if (entity instanceof Ageable)
            ((Ageable) entity).setAdult();
        if (entity instanceof Pig)
            ((Pig) entity).setSaddle(true);
        else if (entity instanceof InventoryHolder)
            ((InventoryHolder) entity).getInventory().setItem(0, new ItemStack(Material.SADDLE, 1));
        if (!flags.has("d", "detached"))
            entity.setPassenger(player);
        Reflection.sendActionbar(player, CC.t("&6Spawned: &b" + entity.getType().name().toLowerCase(Locale.ROOT)));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? entityTypes(args[1]) : Collections.<String>emptyList();
    }

}
