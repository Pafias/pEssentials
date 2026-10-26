package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.Location;
import org.bukkit.entity.*;

import java.util.*;

public class InfoSubcommand extends EntitySubcommand {

    public InfoSubcommand() {
        super("", "Show information about an entity", "info", "i");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, false);
        if (entity == null) return;
        final Location location = entity.getLocation();
        player.sendMessage(CC.t("&6Entity: &b" + entity.getType().name().toLowerCase(Locale.ROOT)));
        player.sendMessage(CC.t("&6UUID: &7" + entity.getUniqueId()));
        player.sendMessage(CC.t(String.format("&6Location: &7%s %.1f %.1f %.1f", location.getWorld().getName(), location.getX(), location.getY(), location.getZ())));
        if (entity instanceof LivingEntity) {
            final LivingEntity livingEntity = (LivingEntity) entity;
            player.sendMessage(CC.t("&6Health: &b" + format(livingEntity.getHealth()) + "&7/&b" + format(livingEntity.getMaxHealth())
                    + " &6Leashed: " + bool(livingEntity.isLeashed())));
            if (livingEntity.getCustomName() != null)
                player.sendMessage(CC.t("&6Name: &r" + livingEntity.getCustomName()));
        }
        if (entity instanceof Ageable) {
            final Ageable ageable = (Ageable) entity;
            player.sendMessage(CC.t("&6Age: &b" + ageable.getAge() + " &7(" + (ageable.isAdult() ? "adult" : "baby") + ")"));
        }
        if (entity instanceof Tameable && ((Tameable) entity).getOwner() != null)
            player.sendMessage(CC.t("&6Owner: &b" + ((Tameable) entity).getOwner().getName()));
        if (entity instanceof Creature && ((Creature) entity).getTarget() != null)
            player.sendMessage(CC.t("&6Target: &b" + ((Creature) entity).getTarget().getType().name().toLowerCase(Locale.ROOT)));
        if (entity.getVehicle() != null)
            player.sendMessage(CC.t("&6Riding: &b" + entity.getVehicle().getType().name().toLowerCase(Locale.ROOT)));
        if (entity.getPassenger() != null)
            player.sendMessage(CC.t("&6Passenger: &b" + entity.getPassenger().getType().name().toLowerCase(Locale.ROOT)));
    }

}
