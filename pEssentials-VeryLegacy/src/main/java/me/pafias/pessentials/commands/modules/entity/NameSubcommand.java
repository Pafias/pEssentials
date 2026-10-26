package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.entity.*;

import java.util.*;

public class NameSubcommand extends EntitySubcommand {

    public NameSubcommand() {
        super("[-h] [name]", "Change the name of an entity (-h hides it)", "name", "customname");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        // Only look for -h right before the name, so names can contain dashes
        final boolean hidden = args.length >= 2 && (args[1].equals("-h") || args[1].equals("--hidden"));
        final int start = hidden ? 2 : 1;
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        if (!(entity instanceof LivingEntity)) {
            player.sendMessage(CC.t("&cThis entity cannot have a name."));
            return;
        }
        final LivingEntity livingEntity = (LivingEntity) entity;
        if (args.length <= start) {
            livingEntity.setCustomNameVisible(!hidden && !livingEntity.isCustomNameVisible());
            Reflection.sendActionbar(player, CC.t("&6Entity name visibility: " + (livingEntity.isCustomNameVisible() ? "&aVISIBLE" : "&cINVISIBLE")));
            return;
        }
        final StringBuilder sb = new StringBuilder();
        for (int i = start; i < args.length; i++)
            sb.append(args[i]).append(i == args.length - 1 ? "" : " ");
        livingEntity.setCustomNameVisible(!hidden);
        livingEntity.setCustomName(CC.t(sb.toString()));
        Reflection.sendActionbar(player, CC.t("&6Entity name: &r" + livingEntity.getCustomName() + (hidden ? " &7(hidden)" : "")));
    }

}
