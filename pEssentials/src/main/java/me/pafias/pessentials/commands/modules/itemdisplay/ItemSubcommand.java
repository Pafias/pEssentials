package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.putils.CC;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class ItemSubcommand extends ItemDisplaySubcommand {

    public ItemSubcommand() {
        super("", "Show the item in your hand, or nothing if your hand is empty", "item", "setitem");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ItemDisplay display = requireDisplay(player);
        if (display == null) return;
        final ItemStack item = player.getInventory().getItemInMainHand().clone();
        if (!item.getType().isAir()) {
            item.setAmount(1);
        }
        display.setItemStack(item);
        player.sendActionBar(CC.t("&6Display item: &b" + itemName(display)));
    }

}
