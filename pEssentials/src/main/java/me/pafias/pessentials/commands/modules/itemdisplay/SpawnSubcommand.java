package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.putils.CC;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class SpawnSubcommand extends ItemDisplaySubcommand {

    public SpawnSubcommand() {
        super("", "Spawns a display of the item in your hand in front of you, and selects it", "spawn", "s");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType().isAir()) {
            player.sendMessage(CC.t("&cHold the item you want to display."));
            return;
        }
        final ItemStack single = item.clone();
        single.setAmount(1);
        final ItemDisplay display = player.getWorld().spawn(inFront(player), ItemDisplay.class);
        display.setItemStack(single);
        select(player, display);
        player.sendActionBar(CC.t("&6Spawned and selected a display of &b" + itemName(display)));
    }

}
