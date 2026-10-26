package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class InvisibilitySubcommand extends EntitySubcommand {

    public InvisibilitySubcommand() {
        super("[--on] [--off]", "Toggle invisibility for an entity", "invis", "invisible", "invisibility");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Flags flags = Flags.parse(args);
        final Entity entity = requireEntity(player, false);
        if (entity == null) return;
        if (!(entity instanceof LivingEntity)) {
            player.sendMessage(CC.t("&cThis (type of) entity cannot become invisible."));
            return;
        }
        final LivingEntity livingEntity = (LivingEntity) entity;
        // No invisibility flag on entities yet, so it's an endless potion effect
        final boolean invisible = flags.toggle(livingEntity.hasPotionEffect(PotionEffectType.INVISIBILITY));
        if (invisible)
            livingEntity.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, Integer.MAX_VALUE, 0, false), true);
        else
            livingEntity.removePotionEffect(PotionEffectType.INVISIBILITY);
        Reflection.sendActionbar(player, CC.t("&6Entity invisibility: " + (invisible ? "&7INVISIBLE" : "&bVISIBLE")));
    }

}
