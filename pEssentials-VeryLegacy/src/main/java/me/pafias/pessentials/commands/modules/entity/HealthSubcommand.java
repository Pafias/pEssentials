package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.entity.*;

import java.util.*;

public class HealthSubcommand extends EntitySubcommand {

    public HealthSubcommand() {
        super("[amount]", "Heal an entity, or set its health", "health", "hp", "heal");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, false);
        if (entity == null) return;
        if (!(entity instanceof LivingEntity)) {
            player.sendMessage(CC.t("&cThis (type of) entity has no health."));
            return;
        }
        final LivingEntity livingEntity = (LivingEntity) entity;
        double health = livingEntity.getMaxHealth();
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
            if (health > livingEntity.getMaxHealth())
                livingEntity.setMaxHealth(health);
        }
        livingEntity.setHealth(Math.min(health, livingEntity.getMaxHealth()));
        Reflection.sendActionbar(player, CC.t("&6Entity health: &b" + format(livingEntity.getHealth()) + "&7/&b" + format(livingEntity.getMaxHealth())));
    }

}
