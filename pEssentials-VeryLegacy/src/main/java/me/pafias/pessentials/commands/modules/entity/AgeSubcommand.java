package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.entity.*;

import java.util.*;

public class AgeSubcommand extends EntitySubcommand {

    public AgeSubcommand() {
        super("[age]", "Change the age of an entity", "age");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        if (!(entity instanceof Ageable)) {
            player.sendMessage(CC.t("&cThat's not possible with this entity."));
            return;
        }
        final Ageable ageable = (Ageable) entity;
        if (args.length >= 2) {
            try {
                ageable.setAge(Integer.parseInt(args[1]));
            } catch (NumberFormatException ex) {
                player.sendMessage(CC.t("&cInvalid age."));
                return;
            }
        } else if (ageable.isAdult()) {
            ageable.setBaby();
        } else {
            ageable.setAdult();
        }
        Reflection.sendActionbar(player, CC.t("&6Entity age: &b" + ageable.getAge() + " &7(" + (ageable.isAdult() ? "adult" : "baby") + ")"));
    }

}
