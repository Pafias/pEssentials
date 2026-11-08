package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.putils.CC;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;

public class DeleteSubcommand extends ItemDisplaySubcommand {

    public DeleteSubcommand() {
        super("", "Delete a display", "delete", "remove");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ItemDisplay display = requireDisplay(player);
        if (display == null) return;
        display.remove();
        player.sendActionBar(CC.t("&6Deleted the display of &b" + itemName(display)));
    }

}
