package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.Reflection;
import me.pafias.pessentials.objects.User;
import me.pafias.putils.LCC;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class SelectSubcommand extends EntitySubcommand {

    public SelectSubcommand() {
        super("[clear]", "Select an entity for the other subcommands", "select", "sel");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final User user = plugin.getSM().getUserManager().getUser(player);
        if (args.length >= 2 && args[1].equalsIgnoreCase("clear")) {
            user.selectedEntity = null;
            Reflection.sendActionbar(player, LCC.t("&6Entity selection cleared."));
            return;
        }
        Entity entity = EntityResolver.lookupEntity(player, false, e -> true);
        if (entity == null) {
            entity = player.getVehicle();
        }
        if (entity == null) {
            player.sendMessage(LCC.t("&cNo entity found."));
            return;
        }
        user.selectedEntity = entity.getUniqueId();
        Reflection.sendActionbar(player, LCC.t("&6Selected: &b" + entity.getName() + " &7(" + entity.getType().name().toLowerCase() + ")"));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? Collections.singletonList("clear") : Collections.emptyList();
    }

}
