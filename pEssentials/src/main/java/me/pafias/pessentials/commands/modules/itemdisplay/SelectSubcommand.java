package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.pessentials.objects.User;
import me.pafias.putils.CC;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class SelectSubcommand extends ItemDisplaySubcommand {

    public SelectSubcommand() {
        super("[clear]", "Select the display you're looking at, so you don't have to keep looking at it", "select", "sel");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final User user = plugin.getSM().getUserManager().getUser(player);
        if (args.length >= 2 && args[1].equalsIgnoreCase("clear")) {
            user.selectedEntity = null;
            player.sendActionBar(CC.t("&6Selection cleared."));
            return;
        }
        final ItemDisplay display = lookupDisplay(player);
        if (display == null) {
            player.sendMessage(CC.t("&cNo item display found where you're looking."));
            return;
        }
        user.selectedEntity = display.getUniqueId();
        player.sendActionBar(CC.t("&6Selected the display of &b" + itemName(display)));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? filter(List.of("clear"), args[1]) : Collections.emptyList();
    }

}
