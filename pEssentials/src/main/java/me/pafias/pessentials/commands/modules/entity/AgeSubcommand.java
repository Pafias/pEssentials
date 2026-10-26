package me.pafias.pessentials.commands.modules.entity;

import me.pafias.putils.CC;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class AgeSubcommand extends EntitySubcommand {

    public AgeSubcommand() {
        super("[age]", "Change the age of an entity", "age");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        if (!(entity instanceof Ageable ageable)) {
            player.sendMessage(CC.t("&cThat's not possible with this (type of) entity."));
            return;
        }
        if (args.length >= 2) {
            try {
                ageable.setAge(Integer.parseInt(args[1]));
            } catch (NumberFormatException ex) {
                player.sendMessage(CC.t("&cInvalid age."));
            }
        } else if (ageable.isAdult()) {
            ageable.setBaby();
        } else {
            ageable.setAdult();
        }
    }

}
