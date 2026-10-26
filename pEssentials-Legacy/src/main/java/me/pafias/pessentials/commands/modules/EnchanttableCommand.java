package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.putils.LCC;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryView;

import java.util.Collections;
import java.util.List;

public class EnchanttableCommand extends ICommand {

    public EnchanttableCommand() {
        super("enchanttable", "essentials.enchanttable", "Open an enchanting table anywhere", "/enchanttable", "enchantingtable", "et");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(LCC.t("&cOnly players!"));
            return;
        }
        // No location means no bookshelves, so enchantments are capped at the lowest tier.
        // From 1.14 until Paper's menu API, Spigot only opens one where an enchanting table actually stands
        // It then just hands back whatever the player already had open
        final InventoryView view = ((Player) sender).openEnchanting(null, true);
        if (view == null || view.getType() != InventoryType.ENCHANTING)
            sender.sendMessage(LCC.t("&cThis server version doesn't support that."));
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return Collections.emptyList();
    }

}
