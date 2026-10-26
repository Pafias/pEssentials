package me.pafias.pessentials.commands.modules.entity;

import me.pafias.putils.CC;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public class HealthSubcommand extends EntitySubcommand {

    public HealthSubcommand() {
        super("[amount]", "Heal an entity, or set its health", "health", "hp");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, false);
        if (entity == null) return;
        if (!(entity instanceof LivingEntity livingEntity)) {
            player.sendMessage(CC.t("&cThis (type of) entity has no health."));
            return;
        }
        final AttributeInstance maxHealth = EntityResolver.getAttribute(livingEntity, "max_health");
        double health = maxHealth != null ? maxHealth.getValue() : livingEntity.getHealth();
        if (args.length >= 2) {
            try {
                health = Double.parseDouble(args[1]);
            } catch (NumberFormatException ex) {
                player.sendMessage(CC.t("&cInvalid health."));
                return;
            }
            if (health <= 0) {
                player.sendMessage(CC.t("&cHealth must be above 0. Use delete to remove an entity."));
                return;
            }
            if (maxHealth != null && health > maxHealth.getValue()) {
                maxHealth.setBaseValue(maxHealth.getBaseValue() + (health - maxHealth.getValue()));
            }
        }
        if (maxHealth != null) {
            health = Math.min(health, maxHealth.getValue());
        }
        livingEntity.setHealth(health);
        player.sendActionBar(CC.t("&6Entity health: &b" + format(livingEntity.getHealth())
                + (maxHealth != null ? "&7/&b" + format(maxHealth.getValue()) : "")));
    }

}
