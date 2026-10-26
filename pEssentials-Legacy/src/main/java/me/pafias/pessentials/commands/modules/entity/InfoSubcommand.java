package me.pafias.pessentials.commands.modules.entity;

import me.pafias.putils.LCC;
import org.bukkit.Location;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;

import java.util.function.Supplier;
import java.util.stream.Collectors;

public class InfoSubcommand extends EntitySubcommand {

    public InfoSubcommand() {
        super("", "Show information about an entity", "info", "i");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, false);
        if (entity == null) return;
        final Location location = entity.getLocation();
        player.sendMessage(LCC.t("&6Entity: &b" + entity.getName() + " &7(" + entity.getType().name().toLowerCase() + ")"));
        player.sendMessage(LCC.t("&6UUID: &7" + entity.getUniqueId()));
        player.sendMessage(LCC.t(String.format("&6Location: &7%s %.1f %.1f %.1f", location.getWorld().getName(), location.getX(), location.getY(), location.getZ())));
        if (entity instanceof LivingEntity) {
            final LivingEntity livingEntity = (LivingEntity) entity;
            final AttributeInstance maxHealth = EntityResolver.getAttribute(livingEntity, "max_health");
            final AttributeInstance speed = EntityResolver.getAttribute(livingEntity, "movement_speed");
            player.sendMessage(LCC.t("&6Health: &b" + format(livingEntity.getHealth()) + "&7/&b" + format(maxHealth != null ? maxHealth.getValue() : livingEntity.getMaxHealth())
                    + (speed != null ? " &6Speed: &b" + format(speed.getValue()) : "")));
            // Most of these are 1.9+ or Paper only, so show whatever this server has
            player.sendMessage(LCC.t("&6Leashed: " + bool(livingEntity.isLeashed())
                    + safe(() -> " &6AI: " + bool(livingEntity.hasAI()))
                    + safe(() -> entity instanceof Mob ? " &6Aware: " + bool(((Mob) entity).isAware()) : "")
                    + safe(() -> " &6Invisible: " + bool(livingEntity.isInvisible()))));
        }
        final String flags = (safe(() -> " &6Gravity: " + bool(entity.hasGravity()))
                + safe(() -> " &6God: " + bool(entity.isInvulnerable()))
                + safe(() -> " &6Glowing: " + bool(entity.isGlowing()))
                + safe(() -> " &6Silent: " + bool(entity.isSilent()))
                + safe(() -> " &6Persistent: " + bool(entity.isPersistent()))).trim();
        if (!flags.isEmpty())
            player.sendMessage(LCC.t(flags));
        if (entity instanceof Ageable) {
            final Ageable ageable = (Ageable) entity;
            player.sendMessage(LCC.t("&6Age: &b" + ageable.getAge() + " &7(" + (ageable.isAdult() ? "adult" : "baby") + ")"));
        }
        if (entity instanceof Tameable && ((Tameable) entity).getOwner() != null) {
            player.sendMessage(LCC.t("&6Owner: &b" + ((Tameable) entity).getOwner().getName()));
        }
        if (entity instanceof Creature && ((Creature) entity).getTarget() != null) {
            player.sendMessage(LCC.t("&6Target: &b" + ((Creature) entity).getTarget().getName()));
        }
        if (entity.getVehicle() != null) {
            player.sendMessage(LCC.t("&6Riding: &b" + entity.getVehicle().getName()));
        }
        if (!passengers(entity).isEmpty()) {
            player.sendMessage(LCC.t("&6Passengers: &b" + String.join("&7, &b", passengers(entity).stream().map(Entity::getName).collect(Collectors.toList()))));
        }
    }

    private static String safe(Supplier<String> part) {
        try {
            return part.get();
        } catch (LinkageError ex) {
            return "";
        }
    }

}
