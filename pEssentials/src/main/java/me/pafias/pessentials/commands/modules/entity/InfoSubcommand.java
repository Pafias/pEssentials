package me.pafias.pessentials.commands.modules.entity;

import me.pafias.putils.CC;
import org.bukkit.Location;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;

public class InfoSubcommand extends EntitySubcommand {

    public InfoSubcommand() {
        super("", "Show information about an entity", "info", "i");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, false);
        if (entity == null) return;
        final Location location = entity.getLocation();
        player.sendMessage(CC.t("&6Entity: &b" + entity.getName() + " &7(" + entity.getType().name().toLowerCase() + ")"));
        player.sendMessage(CC.t("&6UUID: &7" + entity.getUniqueId()));
        player.sendMessage(CC.t(String.format("&6Location: &7%s %.1f %.1f %.1f", location.getWorld().getName(), location.getX(), location.getY(), location.getZ())));
        if (entity instanceof LivingEntity livingEntity) {
            final AttributeInstance maxHealth = EntityResolver.getAttribute(livingEntity, "max_health");
            final AttributeInstance scale = EntityResolver.getAttribute(livingEntity, "scale");
            final AttributeInstance speed = EntityResolver.getAttribute(livingEntity, "movement_speed");
            player.sendMessage(CC.t("&6Health: &b" + format(livingEntity.getHealth()) + (maxHealth != null ? "&7/&b" + format(maxHealth.getValue()) : "")
                    + (scale != null ? " &6Scale: &b" + format(scale.getValue()) : "")
                    + (speed != null ? " &6Speed: &b" + format(speed.getValue()) : "")));
            player.sendMessage(CC.t("&6AI: " + bool(livingEntity.hasAI())
                    + (entity instanceof Mob mob ? " &6Aware: " + bool(mob.isAware()) : "")
                    + " &6Invisible: " + bool(livingEntity.isInvisible())
                    + " &6Leashed: " + bool(livingEntity.isLeashed())));
        }
        player.sendMessage(CC.t("&6Gravity: " + bool(entity.hasGravity())
                + " &6God: " + bool(entity.isInvulnerable())
                + " &6Glowing: " + bool(entity.isGlowing())
                + " &6Silent: " + bool(entity.isSilent())
                + " &6Persistent: " + bool(entity.isPersistent())));
        if (entity instanceof Ageable ageable) {
            player.sendMessage(CC.t("&6Age: &b" + ageable.getAge() + " &7(" + (ageable.isAdult() ? "adult" : "baby") + ")"));
        }
        if (entity instanceof Tameable tameable && tameable.getOwner() != null) {
            player.sendMessage(CC.t("&6Owner: &b" + tameable.getOwner().getName()));
        }
        if (entity instanceof Mob mob && mob.getTarget() != null) {
            player.sendMessage(CC.t("&6Target: &b" + mob.getTarget().getName()));
        }
        if (entity.getVehicle() != null) {
            player.sendMessage(CC.t("&6Riding: &b" + entity.getVehicle().getName()));
        }
        if (!entity.getPassengers().isEmpty()) {
            player.sendMessage(CC.t("&6Passengers: &b" + String.join("&7, &b", entity.getPassengers().stream().map(Entity::getName).toList())));
        }
    }

}
