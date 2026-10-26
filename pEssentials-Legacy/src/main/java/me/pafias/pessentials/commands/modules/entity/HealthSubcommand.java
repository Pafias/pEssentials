package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.LCC;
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
        if (!(entity instanceof LivingEntity)) {
            player.sendMessage(LCC.t("&cThis (type of) entity has no health."));
            return;
        }
        final LivingEntity livingEntity = (LivingEntity) entity;
        final AttributeInstance maxHealth = EntityResolver.getAttribute(livingEntity, "max_health");
        double health = maxHealth != null ? maxHealth.getValue() : livingEntity.getHealth();
        if (args.length >= 2) {
            try {
                health = Double.parseDouble(args[1]);
            } catch (NumberFormatException ex) {
                player.sendMessage(LCC.t("&cInvalid health."));
                return;
            }
            if (health <= 0) {
                player.sendMessage(LCC.t("&cHealth must be above 0. Use delete to remove an entity."));
                return;
            }
            if (maxHealth != null && health > maxHealth.getValue()) {
                maxHealth.setBaseValue(maxHealth.getBaseValue() + (health - maxHealth.getValue()));
            } else if (maxHealth == null && health > livingEntity.getMaxHealth()) {
                // No attributes before 1.9
                livingEntity.setMaxHealth(health);
            }
        }
        health = Math.min(health, maxHealth != null ? maxHealth.getValue() : livingEntity.getMaxHealth());
        livingEntity.setHealth(health);
        Reflection.sendActionbar(player, LCC.t("&6Entity health: &b" + format(livingEntity.getHealth())
                + "&7/&b" + format(maxHealth != null ? maxHealth.getValue() : livingEntity.getMaxHealth())));
    }

}
