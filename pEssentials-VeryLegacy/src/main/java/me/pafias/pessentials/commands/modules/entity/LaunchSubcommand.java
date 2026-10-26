package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.entity.*;
import org.bukkit.util.Vector;

import java.util.*;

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
                player.sendMessage(CC.t("&cInvalid power."));
                return;
            }
        }
        final Vector velocity = player.getLocation().getDirection().normalize().multiply(power);
        entity.setVelocity(velocity);
        Reflection.sendActionbar(player, CC.t("&6Launched: &b" + entity.getType().name().toLowerCase(Locale.ROOT)));
    }

}
