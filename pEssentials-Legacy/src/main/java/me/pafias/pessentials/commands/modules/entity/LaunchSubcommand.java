package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.LCC;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public class LaunchSubcommand extends EntitySubcommand {

    public LaunchSubcommand() {
        super("[power]", "Launch an entity where you are looking", "launch", "fling");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, false);
        if (entity == null) return;
        double power = 1.5;
        if (args.length >= 2) {
            try {
                power = Double.parseDouble(args[1]);
            } catch (NumberFormatException ex) {
                player.sendMessage(LCC.t("&cInvalid power."));
                return;
            }
        }
        final Vector velocity = player.getLocation().getDirection().multiply(power);
        entity.setVelocity(entity.getVelocity().add(velocity));
        Reflection.sendActionbar(player, LCC.t("&6Launched: &b" + entity.getName()));
    }

}
