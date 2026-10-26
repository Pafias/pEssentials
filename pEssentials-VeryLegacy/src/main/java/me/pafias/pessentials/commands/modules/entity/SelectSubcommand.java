package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.entity.*;

import java.util.*;

public class SelectSubcommand extends EntitySubcommand {

    public SelectSubcommand() {
        super("[clear]", "Select an entity, so other subcommands use it", "select", "sel");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        if (args.length >= 2 && args[1].equalsIgnoreCase("clear")) {
            user(player).selectedEntity = null;
            Reflection.sendActionbar(player, CC.t("&6Selection cleared."));
            return;
        }
        // Select what you're riding or looking at, not the previous selection
        final Entity entity = player.isInsideVehicle() ? player.getVehicle() : closest(player, false, getSelected(player));
        if (entity == null) {
            player.sendMessage(CC.t("&cNo entity found."));
            return;
        }
        user(player).selectedEntity = entity.getUniqueId();
        Reflection.sendActionbar(player, CC.t("&6Selected: &b" + entity.getType().name().toLowerCase(Locale.ROOT)));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? filter(Collections.singletonList("clear"), args[1]) : Collections.<String>emptyList();
    }

}
